export type NavTabId = 'today' | 'schedule' | 'mastery' | 'insights'
export type TaskFilter = 'ALL' | 'PENDING' | 'COMPLETED'
export type SkillTrack = 'PHYSICS' | 'CHEMISTRY' | 'MATHEMATICS'

export interface SubtaskItem {
  id: string
  title: string
  isCompleted: boolean
}

export interface TaskEntity {
  id: number
  syncKey: string
  title: string
  description: string
  isCompleted: boolean
  createdAt: number
  updatedAt: number
  targetDate: string
  category: string
  priority: 'LOW' | 'MEDIUM' | 'HIGH'
  estimatedMinutes: number | null
  isStarred: boolean
  completedAt: number | null
  subtasksRaw: string
  focusTotalSeconds: number
  focusRemainingSeconds: number
}

export interface DailyNoteEntity {
  date: string
  note: string
  updatedAt: number
}

export interface MasteryNodeEntity {
  id: number
  subject: SkillTrack
  title: string
  gradeLevel: number
  displayOrder: number
  lecturesDone: boolean
  notesDone: boolean
  dppDone: boolean
  extraQuestionsDone: boolean
  notesText: string
  isPriority: boolean
  questionsSolved: number
  mediumCount: number
  hardCount: number
  isOngoing: boolean
  lastPracticedTimestamp: number
  bugTle: number
  bugEdgeCase: number
  bugPointer: number
  bugLogic: number
}

export interface LocalProfile {
  displayName: string
  deviceId: string
  deviceName: string
}

export interface DeletedTaskRecord {
  syncKey: string
  deletedAt: number
}

export interface TodoeryStoreState {
  profile: LocalProfile
  theme: 'dark' | 'light'
  geminiApiKey: string
  tasks: TaskEntity[]
  deletedTasks: DeletedTaskRecord[]
  dailyNotes: DailyNoteEntity[]
  masteryNodes: MasteryNodeEntity[]
}

export interface PeerStatus {
  localIps: string[]
  port: number
  pairingCode: string
  connected: boolean
  peerDeviceName: string
  peerDisplayName: string
  peerIp: string
  listenError?: string
}

export interface TimerState {
  taskId: number
  taskTitle: string
  remainingSeconds: number
  totalSeconds: number
  isRunning: boolean
  isPaused: boolean
}

export interface AiGeneratedTask {
  title: string
  description: string
  category: string
  priority: 'HIGH' | 'MEDIUM' | 'LOW'
  targetDate: string
  estimatedMinutes: number
  subtasks: string[]
  isSelected: boolean
}

export const SPRING_CONTROL = {
  type: 'spring' as const,
  stiffness: 420,
  damping: 39,
  mass: 0.85
}

export const SPRING_LIQUID = {
  type: 'spring' as const,
  stiffness: 380,
  damping: 38,
  mass: 0.9
}

export const SPRING_SHEET = {
  type: 'spring' as const,
  stiffness: 320,
  damping: 32,
  mass: 1
}

export function parseSubtasks(raw: string | undefined | null): SubtaskItem[] {
  if (!raw || !raw.trim()) return []
  return raw
    .split('###')
    .map((entry) => {
      const parts = entry.split(';;;')
      if (parts.length >= 3) {
        return { id: parts[0], title: parts[1], isCompleted: parts[2] === 'true' }
      }
      if (parts.length === 2) {
        return { id: parts[0], title: parts[1], isCompleted: false }
      }
      return null
    })
    .filter((item): item is SubtaskItem => item !== null)
}

export function serializeSubtasks(list: SubtaskItem[]): string {
  return list.map((s) => `${s.id};;;${s.title};;;${s.isCompleted}`).join('###')
}

export function makeSyncKey(title: string, targetDate: string): string {
  const cleanTitle = String(title || '').trim().replace(/\s+/g, ' ').toLowerCase()
  const cleanDate = String(targetDate || '').trim()
  return `${cleanTitle}|${cleanDate}`
}

export function formatIsoDate(date: Date): string {
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

export function addDaysIso(isoDate: string, deltaDays: number): string {
  const [y, m, d] = isoDate.split('-').map(Number)
  const dt = new Date(y, m - 1, d)
  dt.setDate(dt.getDate() + deltaDays)
  return formatIsoDate(dt)
}
