const { app, BrowserWindow, ipcMain, Notification } = require('electron')
const path = require('path')
const fs = require('fs')
const os = require('os')
const net = require('net')
const dgram = require('dgram')
const crypto = require('crypto')

const DISCOVERY_PORT = 42871
const TCP_SYNC_PORT = 42872
const BEACON_TYPE = 'TODOERY_PEER_BEACON'
const MAX_BUFFER_BYTES = 10 * 1024 * 1024
const MAX_UDP_BYTES = 8192
const MAX_TASKS = 5000
const MAX_NOTES = 2000
const MAX_NODES = 1000
const MAX_AUTH_FAILURES = 5
const AUTH_LOCKOUT_MS = 15000
const ALLOWED_PRIORITIES = new Set(['LOW', 'MEDIUM', 'HIGH'])
const ALLOWED_SUBJECTS = new Set(['PHYSICS', 'CHEMISTRY', 'MATHEMATICS'])
const ISO_DATE_RE = /^\d{4}-\d{2}-\d{2}$/

let mainWindow = null
let tcpServer = null
let udpSocket = null
let udpTimer = null
let keepAliveTimer = null
let activePeerSocket = null
let activePeerDeviceId = ''
let activePeerConnectedAt = 0
let pendingPeerPushTimer = null
let actualUdpPort = DISCOVERY_PORT
let authFailureCount = 0
let authLockoutUntil = 0
let lastSentSnapshotJson = ''

function generatePairingCode() {
  return String(crypto.randomInt(100000, 1000000))
}

function codesMatchConstantTime(incoming, expected) {
  const a = Buffer.from(String(incoming || '').replace(/\s+/g, ''), 'utf8')
  const b = Buffer.from(String(expected || ''), 'utf8')
  if (a.length !== b.length || a.length === 0) return false
  return crypto.timingSafeEqual(a, b)
}

function isAuthLockedOut() {
  if (authLockoutUntil > Date.now()) return true
  if (authLockoutUntil !== 0 && authLockoutUntil <= Date.now()) {
    authLockoutUntil = 0
    authFailureCount = 0
  }
  return false
}

function recordAuthFailure() {
  authFailureCount += 1
  if (authFailureCount >= MAX_AUTH_FAILURES) {
    authLockoutUntil = Date.now() + AUTH_LOCKOUT_MS
    authFailureCount = 0
    return true
  }
  return false
}

function isPrivateIpv4(ip) {
  if (typeof ip !== 'string') return false
  const parts = ip.split('.').map(Number)
  if (parts.length !== 4 || parts.some((n) => !Number.isInteger(n) || n < 0 || n > 255)) return false
  if (parts[0] === 10) return true
  if (parts[0] === 172 && parts[1] >= 16 && parts[1] <= 31) return true
  if (parts[0] === 192 && parts[1] === 168) return true
  if (parts[0] === 127) return true
  return false
}

let pairingCode = generatePairingCode()
let peerStatus = {
  localIps: [],
  port: TCP_SYNC_PORT,
  pairingCode,
  connected: false,
  peerDeviceName: '',
  peerDisplayName: '',
  peerIp: '',
  listenError: ''
}

function getStorePath() {
  return path.join(app.getPath('userData'), 'todoery-store.json')
}

function createDefaultStore(defaultMasteryNodes = []) {
  return {
    profile: {
      displayName: '',
      deviceId: 'win-' + crypto.randomBytes(4).toString('hex'),
      deviceName: os.hostname() || 'Windows PC'
    },
    theme: 'dark',
    geminiApiKey: '',
    tasks: [],
    deletedTasks: [],
    dailyNotes: [],
    masteryNodes: defaultMasteryNodes
  }
}

let store = createDefaultStore()

function loadStore(defaultMasteryNodes = []) {
  const filePath = getStorePath()
  try {
    if (fs.existsSync(filePath)) {
      const parsed = JSON.parse(fs.readFileSync(filePath, 'utf8'))
      const base = createDefaultStore(defaultMasteryNodes)
      store = {
        ...base,
        theme: parsed.theme === 'light' ? 'light' : 'dark',
        geminiApiKey: typeof parsed.geminiApiKey === 'string' ? parsed.geminiApiKey.slice(0, 256) : '',
        profile: {
          displayName: sanitizeStr(parsed.profile?.displayName, 40),
          deviceId: sanitizeStr(parsed.profile?.deviceId, 40) || base.profile.deviceId,
          deviceName: sanitizeStr(parsed.profile?.deviceName, 80) || base.profile.deviceName
        },
        tasks: dedupeTasks(Array.isArray(parsed.tasks) ? parsed.tasks : []),
        deletedTasks: dedupeDeletedTasks(Array.isArray(parsed.deletedTasks) ? parsed.deletedTasks : []),
        dailyNotes: dedupeDailyNotes(Array.isArray(parsed.dailyNotes) ? parsed.dailyNotes : []),
        masteryNodes:
          Array.isArray(parsed.masteryNodes) && parsed.masteryNodes.length > 0
            ? dedupeMasteryNodes(parsed.masteryNodes)
            : dedupeMasteryNodes(defaultMasteryNodes)
      }
      return
    }
  } catch (e) {
    console.error('Failed loading store:', e)
  }
  store = createDefaultStore(dedupeMasteryNodes(defaultMasteryNodes))
  saveStoreToDisk()
}

function saveStoreToDisk() {
  try {
    const filePath = getStorePath()
    fs.mkdirSync(path.dirname(filePath), { recursive: true })
    const tmpPath = filePath + '.tmp'
    fs.writeFileSync(tmpPath, JSON.stringify(store, null, 2), 'utf8')
    fs.renameSync(tmpPath, filePath)
  } catch (e) {
    console.error('Failed saving store:', e)
  }
}

function getLocalWifiAddresses() {
  const ifaces = os.networkInterfaces()
  const candidates = []
  for (const [name, addrs] of Object.entries(ifaces)) {
    if (!addrs) continue
    const lower = name.toLowerCase()
    const isVirtual =
      lower.includes('vethernet') ||
      lower.includes('virtual') ||
      lower.includes('vmware') ||
      lower.includes('vbox') ||
      lower.includes('wsl') ||
      lower.includes('docker') ||
      lower.includes('hyper-v') ||
      lower.includes('loopback') ||
      lower.includes('tailscale') ||
      lower.includes('zerotier') ||
      lower.includes('wireguard') ||
      lower.includes('nordlynx') ||
      lower.includes('proton') ||
      lower.includes('cloudflare') ||
      lower.includes('warp') ||
      lower.includes('openvpn') ||
      lower.includes('tap-') ||
      lower.includes('tun') ||
      lower.includes('radmin') ||
      lower.includes('hamachi') ||
      lower.includes('bluetooth') ||
      lower.includes('npcap') ||
      lower.includes('teredo') ||
      lower.includes('isatap')
    const isWifi = lower.includes('wi-fi') || lower.includes('wifi') || lower.includes('wlan')
    const isEth = !isVirtual && lower.includes('ethernet')
    for (const info of addrs) {
      if (info.family === 'IPv4' && !info.internal && !info.address.startsWith('169.254.')) {
        let broadcast = '255.255.255.255'
        if (info.netmask) {
          const ipParts = info.address.split('.').map(Number)
          const maskParts = info.netmask.split('.').map(Number)
          if (ipParts.length === 4 && maskParts.length === 4) {
            broadcast = ipParts.map((p, idx) => (p | (~maskParts[idx] & 255))).join('.')
          }
        }
        const isVboxSubnet = info.address.startsWith('192.168.56.')
        const isPrivate192 = info.address.startsWith('192.168.') && !isVboxSubnet
        const isDockerSubnet = /^172\.(1[7-9]|2\d|3[01])\./.test(info.address)
        const score =
          (isWifi ? 20 : 0) +
          (isEth ? 10 : 0) +
          (isPrivate192 ? 6 : 0) -
          (isVirtual || isVboxSubnet || isDockerSubnet ? 50 : 0)
        candidates.push({
          address: info.address,
          broadcast,
          score
        })
      }
    }
  }
  candidates.sort((a, b) => b.score - a.score)
  return candidates
}

function refreshPeerIps() {
  const addrs = getLocalWifiAddresses()
  peerStatus = {
    ...peerStatus,
    localIps: addrs.map((a) => a.address),
    pairingCode
  }
  return addrs
}

function emitPeerStatus() {
  refreshPeerIps()
  if (mainWindow && !mainWindow.isDestroyed()) {
    mainWindow.webContents.send('peer:status', peerStatus)
  }
}

function emitStoreUpdated() {
  if (mainWindow && !mainWindow.isDestroyed()) {
    mainWindow.webContents.send('store:updated', store)
  }
}

function sanitizeStr(value, maxLen = 2000) {
  return typeof value === 'string' ? value.slice(0, maxLen) : ''
}

function sanitizeFiniteInt(value, fallback = 0, min = 0, max = Number.MAX_SAFE_INTEGER) {
  const n = Number(value)
  if (!Number.isFinite(n)) return fallback
  return Math.max(min, Math.min(max, Math.trunc(n)))
}

function sanitizeDate(value, fallback = '2026-01-01') {
  const s = sanitizeStr(value, 20).trim()
  return ISO_DATE_RE.test(s) ? s : fallback
}

function taskSyncKey(title, targetDate) {
  const cleanTitle = String(title || '').trim().replace(/\s+/g, ' ').toLowerCase()
  const cleanDate = String(targetDate || '').trim()
  return `${cleanTitle}|${cleanDate}`
}

function nodeSyncKey(subject, title) {
  const cleanSubject = ALLOWED_SUBJECTS.has(String(subject || '').toUpperCase())
    ? String(subject).toUpperCase()
    : 'PHYSICS'
  const cleanTitle = String(title || '').trim().replace(/\s+/g, ' ').toLowerCase()
  return `${cleanSubject}|${cleanTitle}`
}

function sanitizeTask(r, fallbackId) {
  if (!r || typeof r !== 'object') return null
  const title = sanitizeStr(r.title, 300).trim().replace(/\s+/g, ' ')
  if (!title) return null
  const targetDate = sanitizeDate(r.targetDate, '2026-01-01')
  const key = taskSyncKey(title, targetDate)
  const createdAt = sanitizeFiniteInt(r.createdAt, Date.now(), 0)
  const completedAtRaw = r.completedAt != null ? sanitizeFiniteInt(r.completedAt, -1, 0) : -1
  const completedAt = completedAtRaw >= 0 ? completedAtRaw : null
  const updatedAt = Math.max(sanitizeFiniteInt(r.updatedAt, createdAt, 0), createdAt, completedAt || 0)
  const focusTot = sanitizeFiniteInt(r.focusTotalSeconds, 1500, 60, 86400 * 7)
  const focusRem = sanitizeFiniteInt(r.focusRemainingSeconds, focusTot, 0, focusTot)
  const priorityRaw = sanitizeStr(r.priority, 16).toUpperCase()
  const estRaw = r.estimatedMinutes != null ? sanitizeFiniteInt(r.estimatedMinutes, -1, 0, 14400) : -1
  return {
    id: sanitizeFiniteInt(r.id, fallbackId, 1),
    syncKey: key,
    title,
    description: sanitizeStr(r.description, 4000),
    isCompleted: Boolean(r.isCompleted),
    createdAt,
    updatedAt,
    targetDate,
    category: sanitizeStr(r.category, 40).toUpperCase() || 'GENERAL',
    priority: ALLOWED_PRIORITIES.has(priorityRaw) ? priorityRaw : 'MEDIUM',
    estimatedMinutes: estRaw >= 0 ? estRaw : null,
    isStarred: Boolean(r.isStarred),
    completedAt,
    subtasksRaw: sanitizeStr(r.subtasksRaw, 16000),
    focusTotalSeconds: focusTot,
    focusRemainingSeconds: focusRem
  }
}

function dedupeTasks(list) {
  const byKey = new Map()
  const limit = Math.min(list.length, MAX_TASKS)
  let seq = 1
  for (let i = 0; i < limit; i++) {
    const clean = sanitizeTask(list[i], seq++)
    if (!clean) continue
    const prev = byKey.get(clean.syncKey)
    if (
      !prev ||
      clean.updatedAt > prev.updatedAt ||
      (clean.updatedAt === prev.updatedAt && (clean.isCompleted || !prev.isCompleted))
    ) {
      byKey.set(clean.syncKey, clean)
    }
  }
  const usedIds = new Set()
  let nextId = 1
  const out = []
  for (const t of byKey.values()) {
    let id = t.id
    if (!Number.isInteger(id) || id <= 0 || usedIds.has(id)) {
      while (usedIds.has(nextId)) nextId += 1
      id = nextId
    }
    usedIds.add(id)
    if (id >= nextId) nextId = id + 1
    out.push({ ...t, id })
  }
  return out
}

function dedupeDeletedTasks(list) {
  const byKey = new Map()
  const limit = Math.min(list.length, MAX_TASKS * 2)
  for (let i = 0; i < limit; i++) {
    const d = list[i]
    if (!d || typeof d !== 'object') continue
    const rawKey = sanitizeStr(d.syncKey, 360)
    const sep = rawKey.lastIndexOf('|')
    if (sep <= 0 || sep >= rawKey.length - 1) continue
    const titlePart = rawKey.slice(0, sep).trim().replace(/\s+/g, ' ').toLowerCase()
    const datePart = rawKey.slice(sep + 1).trim()
    if (!titlePart || !ISO_DATE_RE.test(datePart)) continue
    const key = `${titlePart}|${datePart}`
    const ts = sanitizeFiniteInt(d.deletedAt, 0, 0)
    const prev = byKey.get(key) || 0
    if (ts >= prev) byKey.set(key, ts)
  }
  return Array.from(byKey.entries()).map(([syncKey, deletedAt]) => ({ syncKey, deletedAt }))
}

function dedupeDailyNotes(list) {
  const byDate = new Map()
  const limit = Math.min(list.length, MAX_NOTES)
  for (let i = 0; i < limit; i++) {
    const n = list[i]
    if (!n || typeof n !== 'object') continue
    const date = sanitizeStr(n.date, 20).trim()
    if (!ISO_DATE_RE.test(date)) continue
    const note = sanitizeStr(n.note, 20000)
    const updatedAt = sanitizeFiniteInt(n.updatedAt, 0, 0)
    const prev = byDate.get(date)
    if (!prev || updatedAt >= prev.updatedAt) {
      byDate.set(date, { date, note, updatedAt })
    }
  }
  return Array.from(byDate.values())
}

function sanitizeMasteryNode(rn, fallbackId, fallbackOrder) {
  if (!rn || typeof rn !== 'object') return null
  const subjRaw = sanitizeStr(rn.subject, 24).toUpperCase()
  const subject = ALLOWED_SUBJECTS.has(subjRaw) ? subjRaw : 'PHYSICS'
  const title = sanitizeStr(rn.title, 240).trim().replace(/\s+/g, ' ')
  if (!title) return null
  return {
    id: sanitizeFiniteInt(rn.id, fallbackId, 1),
    subject,
    title,
    gradeLevel: sanitizeFiniteInt(rn.gradeLevel, 11, 1, 12),
    displayOrder: sanitizeFiniteInt(rn.displayOrder, fallbackOrder, 0, 10000),
    lecturesDone: Boolean(rn.lecturesDone),
    notesDone: Boolean(rn.notesDone),
    dppDone: Boolean(rn.dppDone),
    extraQuestionsDone: Boolean(rn.extraQuestionsDone),
    notesText: sanitizeStr(rn.notesText, 20000),
    isPriority: Boolean(rn.isPriority),
    questionsSolved: sanitizeFiniteInt(rn.questionsSolved, 0, 0, 1000000),
    mediumCount: sanitizeFiniteInt(rn.mediumCount, 0, 0, 1000000),
    hardCount: sanitizeFiniteInt(rn.hardCount, 0, 0, 1000000),
    isOngoing: Boolean(rn.isOngoing),
    lastPracticedTimestamp: sanitizeFiniteInt(rn.lastPracticedTimestamp, 0, 0),
    bugTle: sanitizeFiniteInt(rn.bugTle, 0, 0, 100000),
    bugEdgeCase: sanitizeFiniteInt(rn.bugEdgeCase, 0, 0, 100000),
    bugPointer: sanitizeFiniteInt(rn.bugPointer, 0, 0, 100000),
    bugLogic: sanitizeFiniteInt(rn.bugLogic, 0, 0, 100000)
  }
}

function dedupeMasteryNodes(list) {
  const byKey = new Map()
  const limit = Math.min(list.length, MAX_NODES)
  for (let i = 0; i < limit; i++) {
    const clean = sanitizeMasteryNode(list[i], i + 1, i)
    if (!clean) continue
    const key = nodeSyncKey(clean.subject, clean.title)
    const prev = byKey.get(key)
    if (!prev || clean.lastPracticedTimestamp >= prev.lastPracticedTimestamp) {
      byKey.set(key, clean)
    }
  }
  const usedIds = new Set()
  let nextId = 1
  const out = []
  for (const n of byKey.values()) {
    let id = n.id
    if (!Number.isInteger(id) || id <= 0 || usedIds.has(id)) {
      while (usedIds.has(nextId)) nextId += 1
      id = nextId
    }
    usedIds.add(id)
    if (id >= nextId) nextId = id + 1
    out.push({ ...n, id })
  }
  return out.sort((a, b) => (a.displayOrder - b.displayOrder) || (a.id - b.id))
}

function tasksContentEqual(a, b) {
  return (
    a.title === b.title &&
    a.description === b.description &&
    a.isCompleted === b.isCompleted &&
    a.targetDate === b.targetDate &&
    a.category === b.category &&
    a.priority === b.priority &&
    a.estimatedMinutes === b.estimatedMinutes &&
    a.isStarred === b.isStarred &&
    a.completedAt === b.completedAt &&
    a.subtasksRaw === b.subtasksRaw &&
    a.focusTotalSeconds === b.focusTotalSeconds &&
    a.focusRemainingSeconds === b.focusRemainingSeconds
  )
}

function nodesContentEqual(a, b) {
  return (
    a.subject === b.subject &&
    a.title === b.title &&
    a.gradeLevel === b.gradeLevel &&
    a.displayOrder === b.displayOrder &&
    a.lecturesDone === b.lecturesDone &&
    a.notesDone === b.notesDone &&
    a.dppDone === b.dppDone &&
    a.extraQuestionsDone === b.extraQuestionsDone &&
    a.notesText === b.notesText &&
    a.isPriority === b.isPriority &&
    a.questionsSolved === b.questionsSolved &&
    a.mediumCount === b.mediumCount &&
    a.hardCount === b.hardCount &&
    a.isOngoing === b.isOngoing &&
    a.bugTle === b.bugTle &&
    a.bugEdgeCase === b.bugEdgeCase &&
    a.bugPointer === b.bugPointer &&
    a.bugLogic === b.bugLogic
  )
}

function computeStoreSignature() {
  return JSON.stringify({
    t: store.tasks,
    d: store.deletedTasks,
    n: store.dailyNotes,
    m: store.masteryNodes
  })
}

function buildSnapshotPacket(requestReply = false) {
  return JSON.stringify({
    type: 'SNAPSHOT',
    requestReply,
    timestamp: Date.now(),
    profile: {
      displayName: store.profile.displayName,
      deviceId: store.profile.deviceId,
      deviceName: store.profile.deviceName
    },
    tasks: store.tasks,
    deletedTasks: store.deletedTasks,
    dailyNotes: store.dailyNotes,
    masteryNodes: store.masteryNodes
  })
}

function sendLineToPeer(jsonString) {
  if (activePeerSocket && !activePeerSocket.destroyed) {
    try {
      activePeerSocket.write(jsonString + '\n')
    } catch (e) {
      console.warn('Peer write failed:', e.message)
    }
  }
}

function mergeIncomingSnapshot(root) {
  let changedLocally = false
  let peerMetaChanged = false
  const isInitialPhoneAuth = Boolean(root.isInitialSync) || root.platform === 'android'
  const phoneStrongOverride = Boolean(root.isInitialSync)

  // 1. Update remote peer profile name only when changed
  const remoteProfile = root.profile && typeof root.profile === 'object' ? root.profile : {}
  const remoteDevName = sanitizeStr(remoteProfile.deviceName, 80)
  const remoteDispName = sanitizeStr(remoteProfile.displayName, 40)
  if (
    (remoteDevName && remoteDevName !== peerStatus.peerDeviceName) ||
    (remoteDispName && remoteDispName !== peerStatus.peerDisplayName)
  ) {
    peerStatus = {
      ...peerStatus,
      peerDeviceName: remoteDevName || peerStatus.peerDeviceName,
      peerDisplayName: remoteDispName || peerStatus.peerDisplayName
    }
    peerMetaChanged = true
  }
  if (!store.profile.displayName && remoteDispName) {
    store.profile.displayName = remoteDispName
    changedLocally = true
  }
  if (peerMetaChanged) emitPeerStatus()

  // 2. Merge deleted task tombstones (only mark changed when actually added/updated)
  const deletedMap = new Map()
  for (const d of dedupeDeletedTasks(store.deletedTasks)) {
    deletedMap.set(d.syncKey, d.deletedAt)
  }
  if (Array.isArray(root.deletedTasks)) {
    for (const d of dedupeDeletedTasks(root.deletedTasks)) {
      const prev = deletedMap.get(d.syncKey) || 0
      if (!deletedMap.has(d.syncKey) || d.deletedAt > prev) {
        deletedMap.set(d.syncKey, Math.max(prev, d.deletedAt))
        changedLocally = true
      }
    }
  }
  store.deletedTasks = Array.from(deletedMap.entries()).map(([syncKey, deletedAt]) => ({ syncKey, deletedAt }))

  // Remove local tasks deleted on peer
  const dedupedLocalTasks = dedupeTasks(store.tasks)
  if (dedupedLocalTasks.length !== store.tasks.length) {
    changedLocally = true
  }
  const survivingTasks = []
  for (const t of dedupedLocalTasks) {
    const delAt = deletedMap.get(t.syncKey) || 0
    const localUpdated = Math.max(t.updatedAt || 0, t.createdAt || 0, t.completedAt || 0)
    if (delAt > 0 && (phoneStrongOverride || delAt >= localUpdated)) {
      changedLocally = true
    } else {
      survivingTasks.push(t)
    }
  }

  // 3. Merge incoming tasks (strictly deduplicated, unique IDs, preserve remote updatedAt!)
  const taskMap = new Map()
  const usedTaskIds = new Set()
  let nextTaskId = 1
  for (const t of survivingTasks) {
    taskMap.set(t.syncKey, t)
    usedTaskIds.add(t.id)
    if (t.id >= nextTaskId) nextTaskId = t.id + 1
  }

  if (Array.isArray(root.tasks)) {
    const incomingTasks = dedupeTasks(root.tasks)
    for (const r of incomingTasks) {
      const delAt = deletedMap.get(r.syncKey) || 0
      if (!phoneStrongOverride && delAt > r.updatedAt) continue

      const existing = taskMap.get(r.syncKey)
      const localUpdated = existing
        ? Math.max(existing.updatedAt || 0, existing.createdAt || 0, existing.completedAt || 0)
        : -1

      const remoteWins =
        !existing ||
        phoneStrongOverride ||
        isFromPhoneWins(isInitialPhoneAuth, r.updatedAt, localUpdated)

      if (remoteWins) {
        let taskId = existing ? existing.id : r.id
        if (!existing && (taskId <= 0 || usedTaskIds.has(taskId))) {
          while (usedTaskIds.has(nextTaskId)) nextTaskId += 1
          taskId = nextTaskId
        }
        const merged = {
          ...r,
          id: taskId,
          updatedAt: r.updatedAt
        }
        if (!existing || !tasksContentEqual(existing, merged)) {
          changedLocally = true
        }
        taskMap.set(r.syncKey, merged)
        usedTaskIds.add(taskId)
        if (taskId >= nextTaskId) nextTaskId = taskId + 1
      }
    }
  }
  store.tasks = Array.from(taskMap.values())

  // 4. Merge Daily Notes (only mark changed if content/timestamp actually changed)
  const notesMap = new Map()
  for (const n of dedupeDailyNotes(store.dailyNotes)) {
    notesMap.set(n.date, n)
  }
  if (Array.isArray(root.dailyNotes)) {
    for (const rn of dedupeDailyNotes(root.dailyNotes)) {
      const existing = notesMap.get(rn.date)
      if (!existing || phoneStrongOverride || rn.updatedAt > existing.updatedAt) {
        if (!existing || existing.note !== rn.note || existing.updatedAt !== rn.updatedAt) {
          notesMap.set(rn.date, rn)
          changedLocally = true
        }
      }
    }
  }
  store.dailyNotes = Array.from(notesMap.values())

  // 5. Merge Mastery Nodes (deduplicated, unique IDs, only mark changed on actual diff)
  if (Array.isArray(root.masteryNodes) && root.masteryNodes.length > 0) {
    const incomingNodes = dedupeMasteryNodes(root.masteryNodes)
    const existingLocal = dedupeMasteryNodes(store.masteryNodes)
    const nodeMap = new Map()
    const usedNodeIds = new Set()
    let nextNodeId = 1

    if (!phoneStrongOverride) {
      for (const node of existingLocal) {
        nodeMap.set(nodeSyncKey(node.subject, node.title), node)
        usedNodeIds.add(node.id)
        if (node.id >= nextNodeId) nextNodeId = node.id + 1
      }
    }
    const previousByKey = new Map(existingLocal.map((n) => [nodeSyncKey(n.subject, n.title), n]))

    for (let i = 0; i < incomingNodes.length; i++) {
      const rn = incomingNodes[i]
      const key = nodeSyncKey(rn.subject, rn.title)
      const existing = nodeMap.get(key)
      const prevBaseline = previousByKey.get(key)

      if (!existing) {
        let nodeId = rn.id
        if (nodeId <= 0 || usedNodeIds.has(nodeId)) {
          while (usedNodeIds.has(nextNodeId)) nextNodeId += 1
          nodeId = nextNodeId
        }
        const created = { ...rn, id: nodeId }
        nodeMap.set(key, created)
        usedNodeIds.add(nodeId)
        if (nodeId >= nextNodeId) nextNodeId = nodeId + 1
        if (!prevBaseline || !nodesContentEqual(prevBaseline, created)) {
          changedLocally = true
        }
      } else {
        const remoteWins = phoneStrongOverride || rn.lastPracticedTimestamp >= (existing.lastPracticedTimestamp || 0)
        const merged = {
          ...existing,
          gradeLevel: rn.gradeLevel,
          displayOrder: rn.displayOrder,
          lecturesDone: remoteWins ? rn.lecturesDone : (existing.lecturesDone || rn.lecturesDone),
          notesDone: remoteWins ? rn.notesDone : (existing.notesDone || rn.notesDone),
          dppDone: remoteWins ? rn.dppDone : (existing.dppDone || rn.dppDone),
          extraQuestionsDone: remoteWins ? rn.extraQuestionsDone : (existing.extraQuestionsDone || rn.extraQuestionsDone),
          notesText: remoteWins
            ? rn.notesText
            : (rn.notesText.length > 0 ? rn.notesText : existing.notesText),
          isPriority: remoteWins ? rn.isPriority : existing.isPriority,
          questionsSolved: remoteWins ? rn.questionsSolved : Math.max(existing.questionsSolved, rn.questionsSolved),
          mediumCount: remoteWins ? rn.mediumCount : Math.max(existing.mediumCount, rn.mediumCount),
          hardCount: remoteWins ? rn.hardCount : Math.max(existing.hardCount, rn.hardCount),
          isOngoing: remoteWins ? rn.isOngoing : existing.isOngoing,
          lastPracticedTimestamp: Math.max(existing.lastPracticedTimestamp || 0, rn.lastPracticedTimestamp),
          bugTle: remoteWins ? rn.bugTle : Math.max(existing.bugTle, rn.bugTle),
          bugEdgeCase: remoteWins ? rn.bugEdgeCase : Math.max(existing.bugEdgeCase, rn.bugEdgeCase),
          bugPointer: remoteWins ? rn.bugPointer : Math.max(existing.bugPointer, rn.bugPointer),
          bugLogic: remoteWins ? rn.bugLogic : Math.max(existing.bugLogic, rn.bugLogic)
        }
        nodeMap.set(key, merged)
        if (!prevBaseline || !nodesContentEqual(prevBaseline, merged)) {
          changedLocally = true
        }
      }
    }
    if (nodeMap.size !== existingLocal.length) {
      changedLocally = true
    }
    store.masteryNodes = Array.from(nodeMap.values()).sort((a, b) => (a.displayOrder - b.displayOrder) || (a.id - b.id))
  }

  if (changedLocally) {
    saveStoreToDisk()
    emitStoreUpdated()
  }
  return changedLocally
}

function isFromPhoneWins(isFromPhone, remoteUpdated, localUpdated) {
  if (isFromPhone) return remoteUpdated >= localUpdated
  return remoteUpdated > localUpdated
}

function handlePeerMessage(msg) {
  if (!msg || typeof msg !== 'object') return
  if (msg.type === 'PING') return

  if (msg.type === 'SNAPSHOT') {
    mergeIncomingSnapshot(msg)
    // Snapshot signature matches what was just received/merged; prevents echo double-send from store:save
    lastSentSnapshotJson = computeStoreSignature()
    if (msg.requestReply) {
      sendLineToPeer(buildSnapshotPacket(false))
    }
  } else if (msg.type === 'PROFILE_UPDATE') {
    const devName = sanitizeStr(msg.deviceName, 80).trim()
    const dispName = sanitizeStr(msg.displayName, 40).trim()
    peerStatus = {
      ...peerStatus,
      peerDeviceName: devName || peerStatus.peerDeviceName,
      peerDisplayName: dispName
    }
    emitPeerStatus()
  } else if (msg.type === 'TIMER_COMMAND') {
    if (mainWindow && !mainWindow.isDestroyed()) {
      mainWindow.webContents.send('peer:timerCommand', {
        type: 'TIMER_COMMAND',
        action: sanitizeStr(msg.action, 24),
        taskId: sanitizeFiniteInt(msg.taskId, 0, 0),
        taskTitle: sanitizeStr(msg.taskTitle, 200),
        remainingSeconds: sanitizeFiniteInt(msg.remainingSeconds, 0, 0, 86400),
        totalSeconds: sanitizeFiniteInt(msg.totalSeconds, 0, 0, 86400),
        clientTimestamp: sanitizeFiniteInt(msg.clientTimestamp, Date.now(), 0)
      })
    }
  }
}

function wireAuthenticatedPeerSocket(socket, peerInfo) {
  const incomingDeviceId = sanitizeStr(peerInfo?.deviceId, 64)
  if (
    activePeerSocket &&
    activePeerSocket !== socket &&
    !activePeerSocket.destroyed &&
    incomingDeviceId &&
    incomingDeviceId === activePeerDeviceId &&
    Date.now() - activePeerConnectedAt < 1500
  ) {
    try { socket.destroy() } catch {}
    return
  }

  if (activePeerSocket && activePeerSocket !== socket && !activePeerSocket.destroyed) {
    try { activePeerSocket.destroy() } catch {}
  }
  activePeerSocket = socket
  activePeerDeviceId = incomingDeviceId
  activePeerConnectedAt = Date.now()
  lastSentSnapshotJson = ''
  authFailureCount = 0
  authLockoutUntil = 0

  peerStatus = {
    ...peerStatus,
    connected: true,
    listenError: '',
    peerDeviceName: sanitizeStr(peerInfo.deviceName, 80) || 'Android Phone',
    peerDisplayName: sanitizeStr(peerInfo.displayName, 40),
    peerIp: socket.remoteAddress ? socket.remoteAddress.replace('::ffff:', '') : ''
  }
  emitPeerStatus()

  try {
    socket.write(
      JSON.stringify({
        type: 'PAIR_ACK',
        deviceId: store.profile.deviceId,
        deviceName: store.profile.deviceName,
        displayName: store.profile.displayName,
        protocol: 2
      }) + '\n'
    )
  } catch {}

  const cleanup = () => {
    if (activePeerSocket === socket) {
      activePeerSocket = null
      activePeerDeviceId = ''
      lastSentSnapshotJson = ''
      peerStatus = {
        ...peerStatus,
        connected: false,
        peerDeviceName: '',
        peerDisplayName: '',
        peerIp: ''
      }
      emitPeerStatus()
    }
  }
  socket.on('close', cleanup)
  socket.on('error', cleanup)
}

function attachLineStream(socket, alreadyAuthenticated = false, peerInfo = null) {
  socket.setNoDelay(true)
  socket.setKeepAlive(true, 10000)
  let buffer = ''
  let authenticated = alreadyAuthenticated

  if (alreadyAuthenticated && peerInfo) {
    wireAuthenticatedPeerSocket(socket, peerInfo)
  } else {
    socket.setTimeout(5000, () => {
      if (!authenticated) {
        try { socket.destroy() } catch {}
      }
    })
  }

  socket.on('data', (chunk) => {
    buffer += chunk.toString('utf8')
    if (buffer.length > MAX_BUFFER_BYTES) {
      buffer = ''
      try { socket.destroy() } catch {}
      return
    }
    let idx
    while ((idx = buffer.indexOf('\n')) !== -1) {
      const line = buffer.slice(0, idx).trim()
      buffer = buffer.slice(idx + 1)
      if (!line) continue

      try {
        const msg = JSON.parse(line)
        if (!msg || typeof msg !== 'object') continue
        if (!authenticated) {
          if (msg.type === 'PAIR_HELLO') {
            if (isAuthLockedOut()) {
              socket.write(JSON.stringify({ type: 'PAIR_REJECT', reason: 'Too many attempts' }) + '\n')
              socket.end()
              return
            }
            if (!codesMatchConstantTime(msg.code, pairingCode)) {
              const locked = recordAuthFailure()
              socket.write(
                JSON.stringify({
                  type: 'PAIR_REJECT',
                  reason: locked ? 'Too many attempts' : 'Invalid code'
                }) + '\n'
              )
              socket.end()
              return
            }
            authenticated = true
            socket.setTimeout(0)
            wireAuthenticatedPeerSocket(socket, msg)
          } else {
            socket.end()
            return
          }
          continue
        }
        handlePeerMessage(msg)
      } catch (err) {
        console.warn('Malformed peer packet:', err.message)
      }
    }
  })

  if (!alreadyAuthenticated) {
    socket.on('error', () => {})
  }
}

function buildBeaconPayload() {
  const addrs = refreshPeerIps()
  const primaryIp = addrs[0]?.address || ''
  if (!primaryIp) return null
  return {
    addrs,
    payload: Buffer.from(
      JSON.stringify({
        type: BEACON_TYPE,
        deviceId: store.profile.deviceId,
        deviceName: store.profile.deviceName,
        displayName: store.profile.displayName,
        ip: primaryIp,
        allIps: addrs.map((a) => a.address),
        port: TCP_SYNC_PORT,
        udpPort: actualUdpPort,
        protocol: 2
      })
    )
  }
}

let reverseDialInFlight = false
function handleUdpKnock(msg, rinfo) {
  if (isAuthLockedOut()) {
    if (udpSocket) {
      const reject = Buffer.from(JSON.stringify({ type: 'TODOERY_PAIR_REJECT', reason: 'Too many attempts' }))
      try { udpSocket.send(reject, 0, reject.length, rinfo.port, rinfo.address) } catch {}
    }
    return
  }
  if (!codesMatchConstantTime(msg.code, pairingCode)) {
    const locked = recordAuthFailure()
    if (udpSocket) {
      const reject = Buffer.from(
        JSON.stringify({
          type: 'TODOERY_PAIR_REJECT',
          reason: locked ? 'Too many attempts' : 'Invalid code'
        })
      )
      try { udpSocket.send(reject, 0, reject.length, rinfo.port, rinfo.address) } catch {}
    }
    return
  }
  if (peerStatus.connected || reverseDialInFlight) return
  // Security: Always dial back strictly to the real packet source IP on a private/local subnet
  const targetIp = String(rinfo.address || '').replace('::ffff:', '').trim()
  const targetPort = sanitizeFiniteInt(msg.reversePort, 0, 1024, 65535)
  if (!isPrivateIpv4(targetIp) || targetPort <= 0) return

  reverseDialInFlight = true
  const outbound = net.connect({ host: targetIp, port: targetPort })
  outbound.setTimeout(4000, () => {
    reverseDialInFlight = false
    try { outbound.destroy() } catch {}
  })
  outbound.on('connect', () => {
    reverseDialInFlight = false
    outbound.setTimeout(0)
    attachLineStream(outbound, true, msg)
  })
  outbound.on('error', () => {
    reverseDialInFlight = false
    try { outbound.destroy() } catch {}
  })
}

function startPeerNetworking() {
  // 1. TCP Server on Port 42872
  if (tcpServer) {
    try { tcpServer.close() } catch {}
  }
  let listenRetried = false
  const startTcpServer = () => {
    tcpServer = net.createServer((socket) => {
      attachLineStream(socket, false, null)
    })

    tcpServer.on('error', (err) => {
      console.warn('TCP server warning:', err.message)
      if (err.code === 'EADDRINUSE' && !listenRetried) {
        listenRetried = true
        setTimeout(() => {
          try { tcpServer.close() } catch {}
          startTcpServer()
        }, 1200)
        return
      }
      peerStatus = { ...peerStatus, listenError: err.code || err.message || 'Listen failed' }
      emitPeerStatus()
    })

    tcpServer.listen(TCP_SYNC_PORT, '0.0.0.0', () => {
      peerStatus = { ...peerStatus, listenError: '' }
      refreshPeerIps()
      emitPeerStatus()
    })
  }
  startTcpServer()

  // 2. UDP LAN Discovery & Reverse-Knock Socket on Port 42871
  if (udpSocket) {
    try { udpSocket.close() } catch {}
  }
  udpSocket = dgram.createSocket({ type: 'udp4', reuseAddr: true })
  udpSocket.on('error', (err) => {
    console.warn('UDP socket warning:', err.message)
    if (err.code === 'EADDRINUSE' || err.code === 'EACCES') {
      try { udpSocket.bind() } catch {}
    }
  })

  udpSocket.on('message', (data, rinfo) => {
    if (!data || data.length > MAX_UDP_BYTES) return
    try {
      const text = data.toString('utf8').trim()
      if (!text.startsWith('{')) return
      const msg = JSON.parse(text)
      if (!msg || typeof msg !== 'object') return
      if (msg.type === 'TODOERY_DISCOVER_PING') {
        if (msg.deviceId === store.profile.deviceId) return
        const built = buildBeaconPayload()
        if (built) {
          try { udpSocket.send(built.payload, 0, built.payload.length, rinfo.port, rinfo.address) } catch {}
          if (rinfo.port !== DISCOVERY_PORT) {
            try { udpSocket.send(built.payload, 0, built.payload.length, DISCOVERY_PORT, rinfo.address) } catch {}
          }
        }
      } else if (msg.type === 'TODOERY_PAIR_KNOCK') {
        handleUdpKnock(msg, rinfo)
      }
    } catch {}
  })

  const startBeaconLoop = () => {
    try {
      actualUdpPort = udpSocket.address().port || DISCOVERY_PORT
      udpSocket.setBroadcast(true)
    } catch {}
    if (udpTimer) clearInterval(udpTimer)
    udpTimer = setInterval(() => {
      if (peerStatus.connected) return
      const built = buildBeaconPayload()
      if (!built) return
      const targets = new Set(['255.255.255.255', ...built.addrs.map((a) => a.broadcast)])
      for (const target of targets) {
        try {
          udpSocket.send(built.payload, 0, built.payload.length, DISCOVERY_PORT, target)
        } catch {}
      }
    }, 2000)
  }

  try {
    udpSocket.bind({ port: DISCOVERY_PORT, exclusive: false }, startBeaconLoop)
  } catch {
    udpSocket.bind(startBeaconLoop)
  }

  if (keepAliveTimer) clearInterval(keepAliveTimer)
  keepAliveTimer = setInterval(() => {
    if (peerStatus.connected && activePeerSocket && !activePeerSocket.destroyed) {
      sendLineToPeer(JSON.stringify({ type: 'PING' }))
    }
  }, 15000)
}

function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1220,
    height: 780,
    minWidth: 940,
    minHeight: 620,
    frame: false,
    titleBarStyle: 'hidden',
    backgroundColor: store.theme === 'light' ? '#F4F4F6' : '#0A0A0C',
    show: false,
    webPreferences: {
      preload: path.join(__dirname, 'preload.cjs'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true
    }
  })

  const devUrl = process.env.VITE_DEV_SERVER_URL

  mainWindow.webContents.setWindowOpenHandler(() => ({ action: 'deny' }))
  mainWindow.webContents.on('will-navigate', (event, targetUrl) => {
    const allowedDev = devUrl && targetUrl.startsWith(devUrl)
    const allowedLocal = targetUrl.startsWith('file://')
    if (!allowedDev && !allowedLocal) {
      event.preventDefault()
    }
  })

  if (devUrl) {
    mainWindow.loadURL(devUrl)
  } else {
    mainWindow.loadFile(path.join(__dirname, '..', 'dist', 'index.html'))
  }

  mainWindow.once('ready-to-show', () => {
    mainWindow.show()
    emitPeerStatus()
  })

  mainWindow.on('maximize', () => {
    mainWindow.webContents.send('window:maximized', true)
  })
  mainWindow.on('unmaximize', () => {
    mainWindow.webContents.send('window:maximized', false)
  })
}

const gotSingleInstanceLock = app.requestSingleInstanceLock()
if (!gotSingleInstanceLock) {
  app.quit()
} else {
  app.on('second-instance', () => {
    if (mainWindow) {
      if (mainWindow.isMinimized()) mainWindow.restore()
      mainWindow.focus()
    }
  })
}

app.whenReady().then(() => {
  if (!gotSingleInstanceLock) return
  loadStore([])
  createWindow()
  startPeerNetworking()

  ipcMain.handle('store:initAndGet', (_e, defaultMasteryNodes) => {
    if ((!store.masteryNodes || store.masteryNodes.length === 0) && Array.isArray(defaultMasteryNodes)) {
      store.masteryNodes = dedupeMasteryNodes(defaultMasteryNodes)
      saveStoreToDisk()
    }
    return store
  })

  ipcMain.handle('store:save', (_e, nextStore) => {
    if (!nextStore || typeof nextStore !== 'object') return false
    const updatedProfile = nextStore.profile && typeof nextStore.profile === 'object'
      ? {
          displayName: sanitizeStr(nextStore.profile.displayName, 40),
          deviceId: store.profile.deviceId,
          deviceName: store.profile.deviceName
        }
      : store.profile

    store = {
      profile: updatedProfile,
      theme: nextStore.theme === 'light' ? 'light' : 'dark',
      geminiApiKey: typeof nextStore.geminiApiKey === 'string' ? nextStore.geminiApiKey.slice(0, 256) : store.geminiApiKey,
      tasks: Array.isArray(nextStore.tasks) ? dedupeTasks(nextStore.tasks) : store.tasks,
      deletedTasks: Array.isArray(nextStore.deletedTasks) ? dedupeDeletedTasks(nextStore.deletedTasks) : store.deletedTasks,
      dailyNotes: Array.isArray(nextStore.dailyNotes) ? dedupeDailyNotes(nextStore.dailyNotes) : store.dailyNotes,
      masteryNodes: Array.isArray(nextStore.masteryNodes) ? dedupeMasteryNodes(nextStore.masteryNodes) : store.masteryNodes
    }
    if (mainWindow && !mainWindow.isDestroyed()) {
      mainWindow.setBackgroundColor(store.theme === 'light' ? '#F4F4F6' : '#0A0A0C')
    }
    saveStoreToDisk()
    if (peerStatus.connected) {
      if (pendingPeerPushTimer) clearTimeout(pendingPeerPushTimer)
      pendingPeerPushTimer = setTimeout(() => {
        pendingPeerPushTimer = null
        if (peerStatus.connected) {
          const sigObj = computeStoreSignature()
          if (sigObj !== lastSentSnapshotJson) {
            lastSentSnapshotJson = sigObj
            sendLineToPeer(buildSnapshotPacket(false))
          }
        }
      }, 200)
    }
    return true
  })

  ipcMain.handle('peer:getStatus', () => {
    refreshPeerIps()
    return peerStatus
  })

  ipcMain.handle('peer:refreshCode', () => {
    pairingCode = generatePairingCode()
    authFailureCount = 0
    authLockoutUntil = 0
    peerStatus = { ...peerStatus, pairingCode }
    emitPeerStatus()
    return peerStatus
  })

  ipcMain.handle('peer:disconnect', () => {
    if (pendingPeerPushTimer) {
      clearTimeout(pendingPeerPushTimer)
      pendingPeerPushTimer = null
    }
    if (activePeerSocket && !activePeerSocket.destroyed) {
      try { activePeerSocket.destroy() } catch {}
    }
    activePeerSocket = null
    activePeerDeviceId = ''
    lastSentSnapshotJson = ''
    peerStatus = {
      ...peerStatus,
      connected: false,
      peerDeviceName: '',
      peerDisplayName: '',
      peerIp: ''
    }
    emitPeerStatus()
    return peerStatus
  })

  ipcMain.handle('peer:sendTimerCommand', () => {
    // Laptop focus timer remains strictly local and never starts or alters the phone timer.
    return false
  })

  ipcMain.handle('peer:updateProfile', (_e, displayName) => {
    store.profile.displayName = sanitizeStr(displayName, 40).trim()
    saveStoreToDisk()
    if (peerStatus.connected) {
      sendLineToPeer(
        JSON.stringify({
          type: 'PROFILE_UPDATE',
          displayName: store.profile.displayName,
          deviceName: store.profile.deviceName,
          deviceId: store.profile.deviceId
        })
      )
    }
    return store.profile
  })

  ipcMain.handle('notify:show', (_e, title, body) => {
    if (Notification.isSupported()) {
      new Notification({
        title: sanitizeStr(title, 120).trim() || 'Todoery',
        body: sanitizeStr(body, 300)
      }).show()
    }
    return true
  })

  ipcMain.handle('window:minimize', () => mainWindow?.minimize())
  ipcMain.handle('window:maximizeToggle', () => {
    if (!mainWindow) return false
    if (mainWindow.isMaximized()) mainWindow.unmaximize()
    else mainWindow.maximize()
    return mainWindow.isMaximized()
  })
  ipcMain.handle('window:close', () => mainWindow?.close())
})

app.on('window-all-closed', () => {
  if (udpTimer) clearInterval(udpTimer)
  if (keepAliveTimer) clearInterval(keepAliveTimer)
  try { udpSocket?.close() } catch {}
  try { tcpServer?.close() } catch {}
  try { activePeerSocket?.destroy() } catch {}
  if (process.platform !== 'darwin') app.quit()
})
