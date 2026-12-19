import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { AnimatePresence } from 'framer-motion'
import { getDefaultMasteryNodes } from './defaultSyllabus'
import {
  AiGeneratedTask,
  formatIsoDate,
  makeSyncKey,
  MasteryNodeEntity,
  NavTabId,
  parseSubtasks,
  PeerStatus,
  serializeSubtasks,
  SkillTrack,
  TaskEntity,
  TimerState,
  TodoeryStoreState
} from './types'
import { TitleBar } from './components/TitleBar'
import { TodayView } from './components/TodayView'
import { ScheduleView } from './components/ScheduleView'
import { MasteryView } from './components/MasteryView'
import { InsightsView } from './components/InsightsView'
import { ProfileModal } from './components/ProfileModal'
import { TaskModal } from './components/TaskModal'
import { FocusDrawer } from './components/FocusDrawer'
import { AiPlanModal } from './components/AiPlanModal'

declare global {
  interface Window {
    todoery?: {
      initStore: (defaultMasteryNodes: MasteryNodeEntity[]) => Promise<TodoeryStoreState>
      saveStore: (nextStore: TodoeryStoreState) => Promise<boolean>
      getPeerStatus: () => Promise<PeerStatus>
      refreshPairingCode: () => Promise<PeerStatus>
      disconnectPeer: () => Promise<PeerStatus>
      sendTimerCommand: (cmd: Record<string, unknown>) => Promise<boolean>
      updateProfile: (displayName: string) => Promise<TodoeryStoreState['profile']>
      showNotification: (title: string, body: string) => Promise<boolean>
      windowControls: {
        minimize: () => Promise<void>
        maximizeToggle: () => Promise<boolean>
        close: () => Promise<void>
      }
      onStoreUpdated: (cb: (data: TodoeryStoreState) => void) => () => void
      onPeerStatus: (cb: (status: PeerStatus) => void) => () => void
      onTimerCommand: (cb: (cmd: Record<string, unknown>) => void) => () => void
      onWindowMaximized: (cb: (maximized: boolean) => void) => () => void
    }
  }
}

const DEFAULT_PEER_STATUS: PeerStatus = {
  localIps: [],
  port: 42872,
  pairingCode: '000000',
  connected: false,
  peerDeviceName: '',
  peerDisplayName: '',
  peerIp: ''
}

export const App: React.FC = () => {
  const [todayDate] = useState(() => formatIsoDate(new Date()))
  const [activeTab, setActiveTab] = useState<NavTabId>('today')
  const [store, setStore] = useState<TodoeryStoreState>(() => ({
    profile: { displayName: '', deviceId: 'win-local', deviceName: 'Windows PC' },
    theme: 'dark',
    geminiApiKey: '',
    tasks: [],
    deletedTasks: [],
    dailyNotes: [],
    masteryNodes: getDefaultMasteryNodes()
  }))
  const [peerStatus, setPeerStatus] = useState<PeerStatus>(DEFAULT_PEER_STATUS)
  const [isMaximized, setIsMaximized] = useState(false)

  const [isProfileOpen, setIsProfileOpen] = useState(false)
  const [isAiPlanOpen, setIsAiPlanOpen] = useState(false)
  const [isFocusOpen, setIsFocusOpen] = useState(false)
  const [taskModalState, setTaskModalState] = useState<{
    open: boolean
    task: TaskEntity | null
    defaultDate: string
  }>({ open: false, task: null, defaultDate: todayDate })

  const [timerState, setTimerState] = useState<TimerState>({
    taskId: 0,
    taskTitle: '',
    remainingSeconds: 25 * 60,
    totalSeconds: 25 * 60,
    isRunning: false,
    isPaused: false
  })

  const storeRef = useRef(store)
  storeRef.current = store

  const persistStore = useCallback((updater: (prev: TodoeryStoreState) => TodoeryStoreState) => {
    setStore((prev) => {
      const next = updater(prev)
      storeRef.current = next
      window.todoery?.saveStore(next)
      return next
    })
  }, [])

  // Bootstrap store and subscribe to IPC updates
  useEffect(() => {
    const api = window.todoery
    if (!api) return

    const defaults = getDefaultMasteryNodes()
    api.initStore(defaults).then((loaded) => {
      if (loaded) {
        setStore(loaded)
        storeRef.current = loaded
      }
    })
    api.getPeerStatus().then((status) => {
      if (status) setPeerStatus(status)
    })

    const unsubStore = api.onStoreUpdated((updated) => {
      setStore(updated)
      storeRef.current = updated
    })
    const unsubPeer = api.onPeerStatus((status) => {
      setPeerStatus(status)
    })
    const unsubMax = api.onWindowMaximized((max) => {
      setIsMaximized(max)
    })
    const unsubTimer = api.onTimerCommand((cmd) => {
      const action = String(cmd.action || '')
      if (action === 'START' || action === 'RESUME') {
        setTimerState((prev) => ({
          taskId: Number(cmd.taskId ?? prev.taskId),
          taskTitle: String(cmd.taskTitle || prev.taskTitle),
          remainingSeconds: Number(cmd.remainingSeconds ?? prev.remainingSeconds) || 25 * 60,
          totalSeconds: Number(cmd.totalSeconds ?? prev.totalSeconds) || 25 * 60,
          isRunning: true,
          isPaused: false
        }))
      } else if (action === 'PAUSE') {
        setTimerState((prev) => ({
          ...prev,
          remainingSeconds: Number(cmd.remainingSeconds ?? prev.remainingSeconds),
          isRunning: false,
          isPaused: true
        }))
      } else if (action === 'RESET' || action === 'COMPLETE') {
        setTimerState((prev) => ({
          ...prev,
          remainingSeconds: prev.totalSeconds,
          isRunning: false,
          isPaused: false
        }))
      }
    })

    return () => {
      unsubStore()
      unsubPeer()
      unsubMax()
      unsubTimer()
    }
  }, [])

  // Apply root theme class cleanly (toggle both 'dark' and 'light')
  useEffect(() => {
    const root = document.documentElement
    root.classList.toggle('dark', store.theme === 'dark')
    root.classList.toggle('light', store.theme === 'light')
  }, [store.theme])

  // Global keyboard shortcuts
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'n') {
        e.preventDefault()
        setTaskModalState({ open: true, task: null, defaultDate: todayDate })
      } else if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault()
        setIsAiPlanOpen(true)
      } else if (e.key === 'Escape') {
        setTaskModalState((prev) => ({ ...prev, open: false }))
        setIsProfileOpen(false)
        setIsAiPlanOpen(false)
        setIsFocusOpen(false)
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [todayDate])

  // Live focus countdown tick
  useEffect(() => {
    if (!timerState.isRunning) return
    const id = window.setInterval(() => {
      setTimerState((prev) => {
        if (!prev.isRunning) return prev
        if (prev.remainingSeconds <= 1) {
          window.todoery?.showNotification('Focus Complete', prev.taskTitle || 'Session finished')
          return {
            ...prev,
            remainingSeconds: prev.totalSeconds,
            isRunning: false,
            isPaused: false
          }
        }
        return { ...prev, remainingSeconds: prev.remainingSeconds - 1 }
      })
    }, 1000)
    return () => window.clearInterval(id)
  }, [timerState.isRunning])

  const overdueTasks = useMemo(
    () =>
      store.tasks.filter((t) => !t.isCompleted && t.targetDate && t.targetDate < todayDate),
    [store.tasks, todayDate]
  )

  const todayNote = useMemo(
    () => store.dailyNotes.find((n) => n.date === todayDate)?.note ?? '',
    [store.dailyNotes, todayDate]
  )

  const handleSaveDailyNote = (note: string) => {
    const now = Date.now()
    persistStore((prev) => {
      const idx = prev.dailyNotes.findIndex((n) => n.date === todayDate)
      const nextNotes = [...prev.dailyNotes]
      if (idx >= 0) nextNotes[idx] = { date: todayDate, note, updatedAt: now }
      else nextNotes.push({ date: todayDate, note, updatedAt: now })
      return { ...prev, dailyNotes: nextNotes }
    })
  }

  const ensureUniqueId = (existingIds: Set<number>, preferred: number): number => {
    if (Number.isFinite(preferred) && preferred > 0 && !existingIds.has(preferred)) {
      return preferred
    }
    let candidate = Math.max(Date.now(), 1)
    while (existingIds.has(candidate)) candidate += 1
    return candidate
  }

  const upsertTaskDeduplicated = (
    prev: TodoeryStoreState,
    incoming: TaskEntity,
    oldTask?: TaskEntity | null
  ): TodoeryStoreState => {
    const now = Date.now()
    const cleanTitle = incoming.title.trim().replace(/\s+/g, ' ')
    const newKey = makeSyncKey(cleanTitle, incoming.targetDate)
    const oldKey = oldTask ? (oldTask.syncKey || makeSyncKey(oldTask.title, oldTask.targetDate)) : null

    const nextDeleted = prev.deletedTasks.filter((d) => d.syncKey !== newKey)
    if (oldKey && oldKey !== newKey) {
      const idx = nextDeleted.findIndex((d) => d.syncKey === oldKey)
      if (idx >= 0) nextDeleted[idx] = { syncKey: oldKey, deletedAt: now }
      else nextDeleted.push({ syncKey: oldKey, deletedAt: now })
    }

    const retained = prev.tasks.filter((t) => {
      if (oldTask && t.id === oldTask.id) return false
      const k = t.syncKey || makeSyncKey(t.title, t.targetDate)
      return k !== newKey
    })
    const usedIds = new Set(retained.map((t) => t.id))
    const finalId = ensureUniqueId(usedIds, oldTask ? oldTask.id : incoming.id)

    const merged: TaskEntity = {
      ...incoming,
      id: finalId,
      syncKey: newKey,
      title: cleanTitle,
      updatedAt: now
    }
    return {
      ...prev,
      tasks: [merged, ...retained],
      deletedTasks: nextDeleted
    }
  }

  const handleSaveTask = (task: TaskEntity) => {
    const oldTask = taskModalState.task
    persistStore((prev) => upsertTaskDeduplicated(prev, task, oldTask))
    setTaskModalState((prev) => ({ ...prev, open: false, task: null }))
  }

  const handleToggleTask = (task: TaskEntity) => {
    const now = Date.now()
    const nextCompleted = !task.isCompleted
    const targetKey = task.syncKey || makeSyncKey(task.title, task.targetDate)
    persistStore((prev) => ({
      ...prev,
      tasks: prev.tasks.map((t) =>
        (t.id === task.id && (t.syncKey || makeSyncKey(t.title, t.targetDate)) === targetKey)
          ? {
              ...t,
              syncKey: targetKey,
              isCompleted: nextCompleted,
              completedAt: nextCompleted ? now : null,
              updatedAt: now
            }
          : t
      )
    }))
  }

  const handleToggleStar = (task: TaskEntity) => {
    const now = Date.now()
    const targetKey = task.syncKey || makeSyncKey(task.title, task.targetDate)
    persistStore((prev) => ({
      ...prev,
      tasks: prev.tasks.map((t) =>
        (t.id === task.id && (t.syncKey || makeSyncKey(t.title, t.targetDate)) === targetKey)
          ? { ...t, syncKey: targetKey, isStarred: !t.isStarred, updatedAt: now }
          : t
      )
    }))
  }

  const handleToggleSubtask = (task: TaskEntity, subtaskId: string) => {
    const now = Date.now()
    const targetKey = task.syncKey || makeSyncKey(task.title, task.targetDate)
    const updatedList = parseSubtasks(task.subtasksRaw).map((s) =>
      s.id === subtaskId ? { ...s, isCompleted: !s.isCompleted } : s
    )
    const serialized = serializeSubtasks(updatedList)
    persistStore((prev) => ({
      ...prev,
      tasks: prev.tasks.map((t) =>
        (t.id === task.id && (t.syncKey || makeSyncKey(t.title, t.targetDate)) === targetKey)
          ? { ...t, syncKey: targetKey, subtasksRaw: serialized, updatedAt: now }
          : t
      )
    }))
  }

  const handleDeleteTask = (task: TaskEntity) => {
    const now = Date.now()
    const key = task.syncKey || makeSyncKey(task.title, task.targetDate)
    persistStore((prev) => ({
      ...prev,
      tasks: prev.tasks.filter((t) => t.id !== task.id && (t.syncKey || makeSyncKey(t.title, t.targetDate)) !== key),
      deletedTasks: [
        ...prev.deletedTasks.filter((d) => d.syncKey !== key),
        { syncKey: key, deletedAt: now }
      ]
    }))
  }

  const handleMoveOverdueToday = () => {
    const now = Date.now()
    persistStore((prev) => {
      const deletedMap = new Map(prev.deletedTasks.map((d) => [d.syncKey, d.deletedAt]))
      const byKey = new Map<string, TaskEntity>()
      for (const t of prev.tasks) {
        const oldKey = t.syncKey || makeSyncKey(t.title, t.targetDate)
        if (!t.isCompleted && t.targetDate && t.targetDate < todayDate) {
          const newKey = makeSyncKey(t.title, todayDate)
          if (oldKey !== newKey) deletedMap.set(oldKey, now)
          deletedMap.delete(newKey)
          if (!byKey.has(newKey)) {
            byKey.set(newKey, { ...t, syncKey: newKey, targetDate: todayDate, updatedAt: now })
          }
        } else {
          byKey.set(oldKey, { ...t, syncKey: oldKey })
        }
      }
      return {
        ...prev,
        tasks: Array.from(byKey.values()),
        deletedTasks: Array.from(deletedMap.entries()).map(([syncKey, deletedAt]) => ({ syncKey, deletedAt }))
      }
    })
  }

  const handleMoveToDate = (task: TaskEntity, date: string) => {
    if (task.targetDate === date) return
    persistStore((prev) =>
      upsertTaskDeduplicated(prev, { ...task, targetDate: date }, task)
    )
  }

  const handleStartFocus = (task: TaskEntity) => {
    const total = (task.estimatedMinutes || 25) * 60
    const next: TimerState = {
      taskId: task.id,
      taskTitle: task.title,
      remainingSeconds: task.focusRemainingSeconds > 0 ? task.focusRemainingSeconds : total,
      totalSeconds: task.focusTotalSeconds > 0 ? task.focusTotalSeconds : total,
      isRunning: true,
      isPaused: false
    }
    setTimerState(next)
    setIsFocusOpen(true)
  }

  const handleUpdateMasteryNode = (updated: MasteryNodeEntity) => {
    persistStore((prev) => ({
      ...prev,
      masteryNodes: prev.masteryNodes.map((n) => {
        if (n.id === updated.id) return updated
        if (updated.isOngoing && n.subject === updated.subject && n.isOngoing) {
          return { ...n, isOngoing: false }
        }
        return n
      })
    }))
  }

  const handleAddCustomNode = (title: string, subject: SkillTrack, isPriority: boolean) => {
    const cleanTitle = title.trim().replace(/\s+/g, ' ')
    if (!cleanTitle) return
    const now = Date.now()
    const targetNodeKey = `${subject}|${cleanTitle.toLowerCase()}`
    persistStore((prev) => {
      if (prev.masteryNodes.some((n) => `${n.subject}|${n.title.trim().replace(/\s+/g, ' ').toLowerCase()}` === targetNodeKey)) {
        return prev
      }
      const nextId = prev.masteryNodes.reduce((max, n) => Math.max(max, n.id), 0) + 1
      const nextOrder =
        prev.masteryNodes
          .filter((n) => n.subject === subject)
          .reduce((max, n) => Math.max(max, n.displayOrder), -1) + 1
      const newNode: MasteryNodeEntity = {
        id: nextId,
        subject,
        title: cleanTitle,
        gradeLevel: isPriority ? 1 : 2,
        displayOrder: nextOrder,
        lecturesDone: false,
        notesDone: false,
        dppDone: false,
        extraQuestionsDone: false,
        notesText: '',
        isPriority,
        questionsSolved: 0,
        mediumCount: 0,
        hardCount: 0,
        isOngoing: false,
        lastPracticedTimestamp: now,
        bugTle: 0,
        bugEdgeCase: 0,
        bugPointer: 0,
        bugLogic: 0
      }
      return { ...prev, masteryNodes: [...prev.masteryNodes, newNode] }
    })
  }

  const handleScheduleReview = (node: MasteryNodeEntity) => {
    const now = Date.now()
    const reviewTitle = `Review: ${node.title}`
    const reviewTask: TaskEntity = {
      id: now,
      syncKey: makeSyncKey(reviewTitle, todayDate),
      title: reviewTitle,
      description: node.notesText || '',
      isCompleted: false,
      createdAt: now,
      updatedAt: now,
      targetDate: todayDate,
      category: node.subject,
      priority: node.isPriority ? 'HIGH' : 'MEDIUM',
      estimatedMinutes: 45,
      isStarred: node.isPriority,
      completedAt: null,
      subtasksRaw: '',
      focusTotalSeconds: 45 * 60,
      focusRemainingSeconds: 45 * 60
    }
    persistStore((prev) => upsertTaskDeduplicated(prev, reviewTask, null))
    setActiveTab('today')
  }

  const handleApplyAiTasks = (generated: AiGeneratedTask[]) => {
    persistStore((prev) => {
      let current = prev
      const baseNow = Date.now()
      generated.forEach((item, idx) => {
        const subs = serializeSubtasks(
          item.subtasks.map((st, sIdx) => ({
            id: `${baseNow}-${idx}-${sIdx}`,
            title: st,
            isCompleted: false
          }))
        )
        const total = item.estimatedMinutes * 60
        const newTask: TaskEntity = {
          id: baseNow + idx,
          syncKey: makeSyncKey(item.title, item.targetDate),
          title: item.title,
          description: item.description,
          isCompleted: false,
          createdAt: baseNow + idx,
          updatedAt: baseNow + idx,
          targetDate: item.targetDate,
          category: item.category,
          priority: item.priority,
          estimatedMinutes: item.estimatedMinutes,
          isStarred: item.priority === 'HIGH',
          completedAt: null,
          subtasksRaw: subs,
          focusTotalSeconds: total,
          focusRemainingSeconds: total
        }
        current = upsertTaskDeduplicated(current, newTask, null)
      })
      return current
    })
    setIsAiPlanOpen(false)
  }

  return (
    <div className="flex h-screen w-screen flex-col overflow-hidden bg-[var(--canvas)] text-[var(--ink-primary)]">
      <TitleBar
        activeTab={activeTab}
        onTabChange={setActiveTab}
        theme={store.theme}
        onToggleTheme={() =>
          persistStore((prev) => ({
            ...prev,
            theme: prev.theme === 'dark' ? 'light' : 'dark'
          }))
        }
        displayName={store.profile.displayName}
        peerStatus={peerStatus}
        timerState={timerState}
        isMaximized={isMaximized}
        onOpenFocus={() => setIsFocusOpen(true)}
        onOpenProfile={() => setIsProfileOpen(true)}
      />

      <main className="-mt-14 flex-1 overflow-y-auto px-6 pb-6 pt-20">
        <div className="mx-auto w-full max-w-[1120px]">
          {activeTab === 'today' && (
            <TodayView
              todayDate={todayDate}
              tasks={store.tasks}
              overdueTasks={overdueTasks}
              dailyNote={todayNote}
              onSaveDailyNote={handleSaveDailyNote}
              onOpenAdd={() =>
                setTaskModalState({ open: true, task: null, defaultDate: todayDate })
              }
              onOpenAiPlan={() => setIsAiPlanOpen(true)}
              onEditTask={(t) =>
                setTaskModalState({ open: true, task: t, defaultDate: t.targetDate })
              }
              onToggleTask={handleToggleTask}
              onToggleStar={handleToggleStar}
              onToggleSubtask={handleToggleSubtask}
              onDeleteTask={handleDeleteTask}
              onStartFocus={handleStartFocus}
              onMoveOverdueToday={handleMoveOverdueToday}
            />
          )}

          {activeTab === 'schedule' && (
            <ScheduleView
              todayDate={todayDate}
              tasks={store.tasks}
              onOpenAddForDate={(date) =>
                setTaskModalState({ open: true, task: null, defaultDate: date })
              }
              onEditTask={(t) =>
                setTaskModalState({ open: true, task: t, defaultDate: t.targetDate })
              }
              onToggleTask={handleToggleTask}
              onToggleStar={handleToggleStar}
              onDeleteTask={handleDeleteTask}
              onMoveToDate={handleMoveToDate}
            />
          )}

          {activeTab === 'mastery' && (
            <MasteryView
              nodes={store.masteryNodes}
              onUpdateNode={handleUpdateMasteryNode}
              onAddCustomNode={handleAddCustomNode}
              onScheduleReview={handleScheduleReview}
            />
          )}

          {activeTab === 'insights' && (
            <InsightsView
              todayDate={todayDate}
              tasks={store.tasks}
              dailyNotes={store.dailyNotes}
              masteryNodes={store.masteryNodes}
            />
          )}
        </div>
      </main>

      <AnimatePresence>
        {isProfileOpen && (
          <ProfileModal
            profile={store.profile}
            peerStatus={peerStatus}
            geminiApiKey={store.geminiApiKey}
            onUpdateName={(name) => {
              persistStore((prev) => ({
                ...prev,
                profile: { ...prev.profile, displayName: name }
              }))
              window.todoery?.updateProfile(name)
            }}
            onUpdateGeminiKey={(key) => {
              persistStore((prev) => ({ ...prev, geminiApiKey: key }))
            }}
            onRefreshCode={() => {
              window.todoery?.refreshPairingCode().then((status) => {
                if (status) setPeerStatus(status)
              })
            }}
            onDisconnect={() => {
              window.todoery?.disconnectPeer().then((status) => {
                if (status) setPeerStatus(status)
              })
            }}
            onClose={() => setIsProfileOpen(false)}
          />
        )}

        {taskModalState.open && (
          <TaskModal
            initialTask={taskModalState.task}
            defaultDate={taskModalState.defaultDate}
            onSave={handleSaveTask}
            onClose={() => setTaskModalState((prev) => ({ ...prev, open: false }))}
          />
        )}

        {isFocusOpen && (
          <FocusDrawer
            timerState={timerState}
            onSetDurationMinutes={(mins) => {
              const total = mins * 60
              setTimerState((prev) => ({
                ...prev,
                totalSeconds: total,
                remainingSeconds: total,
                isRunning: false,
                isPaused: false
              }))
            }}
            onAdjustSeconds={(delta) => {
              setTimerState((prev) => {
                const nextRem = Math.max(60, prev.remainingSeconds + delta)
                const nextTotal = Math.max(nextRem, prev.totalSeconds)
                return { ...prev, remainingSeconds: nextRem, totalSeconds: nextTotal }
              })
            }}
            onStartOrResume={() => {
              setTimerState((prev) => ({ ...prev, isRunning: true, isPaused: false }))
            }}
            onPause={() => {
              setTimerState((prev) => ({ ...prev, isRunning: false, isPaused: true }))
            }}
            onReset={() => {
              setTimerState((prev) => ({
                ...prev,
                remainingSeconds: prev.totalSeconds,
                isRunning: false,
                isPaused: false
              }))
            }}
            onComplete={() => {
              const matched = store.tasks.find((t) => t.id === timerState.taskId)
              if (matched && !matched.isCompleted) {
                handleToggleTask(matched)
              }
              setTimerState((prev) => ({
                ...prev,
                remainingSeconds: prev.totalSeconds,
                isRunning: false,
                isPaused: false
              }))
              setIsFocusOpen(false)
            }}
            onClose={() => setIsFocusOpen(false)}
          />
        )}

        {isAiPlanOpen && (
          <AiPlanModal
            geminiApiKey={store.geminiApiKey}
            todayDate={todayDate}
            onApplyTasks={handleApplyAiTasks}
            onOpenProfile={() => {
              setIsAiPlanOpen(false)
              setIsProfileOpen(true)
            }}
            onClose={() => setIsAiPlanOpen(false)}
          />
        )}
      </AnimatePresence>
    </div>
  )
}

export default App
