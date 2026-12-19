import React, { useRef, useState } from 'react'
import { motion } from 'framer-motion'
import { Plus, Star, Trash2, X } from 'lucide-react'
import {
  makeSyncKey,
  parseSubtasks,
  serializeSubtasks,
  SPRING_SHEET,
  SubtaskItem,
  TaskEntity
} from '../types'
import { SegmentedControl } from './SegmentedControl'

interface TaskModalProps {
  initialTask: TaskEntity | null
  defaultDate: string
  onSave: (task: TaskEntity) => void
  onClose: () => void
}

const CATEGORIES = ['GENERAL', 'PHYSICS', 'CHEMISTRY', 'MATHEMATICS', 'MOCK_TEST', 'REVISION']
const CATEGORY_LABELS: Record<string, string> = {
  GENERAL: 'General',
  PHYSICS: 'Physics',
  CHEMISTRY: 'Chemistry',
  MATHEMATICS: 'Math',
  MOCK_TEST: 'Mock',
  REVISION: 'Review'
}
const DURATIONS = [15, 25, 45, 60, 90]

export const TaskModal: React.FC<TaskModalProps> = ({
  initialTask,
  defaultDate,
  onSave,
  onClose
}) => {
  const [title, setTitle] = useState(initialTask?.title ?? '')
  const [description, setDescription] = useState(initialTask?.description ?? '')
  const [targetDate, setTargetDate] = useState(initialTask?.targetDate ?? defaultDate)
  const [category, setCategory] = useState(initialTask?.category ?? 'GENERAL')
  const [priority, setPriority] = useState<'LOW' | 'MEDIUM' | 'HIGH'>(
    initialTask?.priority ?? 'MEDIUM'
  )
  const [estimatedMinutes, setEstimatedMinutes] = useState<number>(
    initialTask?.estimatedMinutes ?? 25
  )
  const [isStarred, setIsStarred] = useState<boolean>(initialTask?.isStarred ?? false)
  const [subtasks, setSubtasks] = useState<SubtaskItem[]>(() =>
    parseSubtasks(initialTask?.subtasksRaw)
  )
  const [subtaskInput, setSubtaskInput] = useState('')
  const submittedRef = useRef(false)

  const handleAddSubtask = () => {
    const clean = subtaskInput.trim()
    if (!clean) return
    setSubtasks((prev) => [
      ...prev,
      { id: `${Date.now()}-${Math.random().toString(36).slice(2, 6)}`, title: clean, isCompleted: false }
    ])
    setSubtaskInput('')
  }

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault()
    if (submittedRef.current) return
    const cleanTitle = title.trim().replace(/\s+/g, ' ')
    if (!cleanTitle) return
    submittedRef.current = true

    const now = Date.now()
    const focusTotal = estimatedMinutes * 60
    const nextKey = makeSyncKey(cleanTitle, targetDate)
    const nextTask: TaskEntity = initialTask
      ? {
          ...initialTask,
          syncKey: nextKey,
          title: cleanTitle,
          description: description.trim(),
          targetDate,
          category,
          priority,
          estimatedMinutes,
          isStarred,
          subtasksRaw: serializeSubtasks(subtasks),
          focusTotalSeconds:
            initialTask.estimatedMinutes !== estimatedMinutes
              ? focusTotal
              : initialTask.focusTotalSeconds || focusTotal,
          focusRemainingSeconds:
            initialTask.estimatedMinutes !== estimatedMinutes
              ? focusTotal
              : initialTask.focusRemainingSeconds || focusTotal,
          updatedAt: now
        }
      : {
          id: now,
          syncKey: nextKey,
          title: cleanTitle,
          description: description.trim(),
          isCompleted: false,
          createdAt: now,
          updatedAt: now,
          targetDate,
          category,
          priority,
          estimatedMinutes,
          isStarred,
          completedAt: null,
          subtasksRaw: serializeSubtasks(subtasks),
          focusTotalSeconds: focusTotal,
          focusRemainingSeconds: focusTotal
        }

    onSave(nextTask)
  }

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-sm"
      onClick={onClose}
    >
      <motion.form
        initial={{ opacity: 0, scale: 0.96, y: 8 }}
        animate={{ opacity: 1, scale: 1, y: 0 }}
        exit={{ opacity: 0, scale: 0.96, y: 8 }}
        transition={SPRING_SHEET}
        onSubmit={handleSubmit}
        onClick={(e) => e.stopPropagation()}
        className="squircle flex max-h-[88vh] w-full max-w-[500px] flex-col gap-4 overflow-y-auto rounded-[28px] border border-[var(--hairline)] bg-[var(--canvas)] p-6 shadow-2xl"
      >
        <div className="flex items-center justify-between">
          <h2 className="text-xl font-semibold tracking-tight text-[var(--ink-primary)]">
            {initialTask ? 'Edit Task' : 'New Task'}
          </h2>
          <div className="flex items-center gap-1.5">
            <button
              type="button"
              aria-label="Star"
              onClick={() => setIsStarred((s) => !s)}
              className={`flex h-9 w-9 items-center justify-center rounded-full border border-[var(--hairline)] transition-colors ${
                isStarred
                  ? 'bg-[var(--accent-tint)] text-[var(--accent)]'
                  : 'bg-[var(--surface-1)] text-[var(--ink-secondary)] hover:text-[var(--ink-primary)]'
              }`}
            >
              <Star
                size={15}
                strokeWidth={1.75}
                fill={isStarred ? 'currentColor' : 'none'}
              />
            </button>
            <button
              type="button"
              aria-label="Close"
              onClick={onClose}
              className="flex h-9 w-9 items-center justify-center rounded-full text-[var(--ink-secondary)] transition-colors hover:bg-[var(--surface-3)] hover:text-[var(--ink-primary)]"
            >
              <X size={18} strokeWidth={1.75} />
            </button>
          </div>
        </div>

        {/* Title & Notes */}
        <div className="squircle flex flex-col gap-2.5 rounded-[22px] border border-[var(--hairline)] bg-[var(--surface-1)] p-4">
          <input
            type="text"
            autoFocus
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="Title"
            className="h-10 w-full rounded-[12px] border border-[var(--hairline)] bg-[var(--surface-2)] px-3.5 text-[15px] font-medium text-[var(--ink-primary)] placeholder:text-[var(--ink-tertiary)]"
          />
          <textarea
            rows={2}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            placeholder="Notes"
            className="w-full resize-none rounded-[12px] border border-[var(--hairline)] bg-[var(--surface-2)] px-3.5 py-2.5 text-sm text-[var(--ink-primary)] placeholder:text-[var(--ink-tertiary)]"
          />
        </div>

        {/* Date & Priority */}
        <div className="grid grid-cols-2 gap-3">
          <div className="squircle flex flex-col gap-1.5 rounded-[20px] border border-[var(--hairline)] bg-[var(--surface-1)] p-3.5">
            <span className="text-xs font-medium text-[var(--ink-secondary)]">Date</span>
            <input
              type="date"
              value={targetDate}
              onChange={(e) => setTargetDate(e.target.value)}
              className="h-9 w-full rounded-[10px] border border-[var(--hairline)] bg-[var(--surface-2)] px-2.5 text-xs font-medium text-[var(--ink-primary)] tabular-nums"
            />
          </div>

          <div className="squircle flex flex-col gap-1.5 rounded-[20px] border border-[var(--hairline)] bg-[var(--surface-1)] p-3.5">
            <span className="text-xs font-medium text-[var(--ink-secondary)]">Priority</span>
            <SegmentedControl
              layoutId="task-priority-seg"
              value={priority}
              onChange={setPriority}
              options={[
                { value: 'LOW', label: 'Low' },
                { value: 'MEDIUM', label: 'Med' },
                { value: 'HIGH', label: 'High' }
              ]}
            />
          </div>
        </div>

        {/* Category & Duration */}
        <div className="squircle flex flex-col gap-3 rounded-[22px] border border-[var(--hairline)] bg-[var(--surface-1)] p-4">
          <div className="flex flex-col gap-2">
            <span className="text-xs font-medium text-[var(--ink-secondary)]">Category</span>
            <div className="flex flex-wrap gap-1.5">
              {CATEGORIES.map((cat) => {
                const active = category === cat
                return (
                  <button
                    key={cat}
                    type="button"
                    onClick={() => setCategory(cat)}
                    className={`rounded-full border px-3 py-1.5 text-xs font-medium transition-colors active:scale-[0.97] ${
                      active
                        ? 'border-transparent bg-[var(--accent-tint)] text-[var(--accent)]'
                        : 'border-[var(--hairline)] bg-[var(--surface-2)] text-[var(--ink-secondary)] hover:text-[var(--ink-primary)]'
                    }`}
                  >
                    {CATEGORY_LABELS[cat]}
                  </button>
                )
              })}
            </div>
          </div>

          <div className="flex flex-col gap-2 border-t border-[var(--hairline)] pt-3">
            <span className="text-xs font-medium text-[var(--ink-secondary)]">Duration</span>
            <div className="flex flex-wrap gap-1.5">
              {DURATIONS.map((mins) => {
                const active = estimatedMinutes === mins
                return (
                  <button
                    key={mins}
                    type="button"
                    onClick={() => setEstimatedMinutes(mins)}
                    className={`rounded-full border px-3 py-1.5 text-xs font-medium tabular-nums transition-colors active:scale-[0.97] ${
                      active
                        ? 'border-transparent bg-[var(--accent)] text-white'
                        : 'border-[var(--hairline)] bg-[var(--surface-2)] text-[var(--ink-secondary)] hover:text-[var(--ink-primary)]'
                    }`}
                  >
                    {mins}m
                  </button>
                )
              })}
            </div>
          </div>
        </div>

        {/* Subtasks */}
        <div className="squircle flex flex-col gap-2.5 rounded-[22px] border border-[var(--hairline)] bg-[var(--surface-1)] p-4">
          <span className="text-xs font-medium text-[var(--ink-secondary)]">Subtasks</span>
          {subtasks.length > 0 && (
            <div className="flex flex-col gap-1.5">
              {subtasks.map((st) => (
                <div
                  key={st.id}
                  className="flex items-center justify-between rounded-[12px] border border-[var(--hairline)] bg-[var(--surface-2)] px-3 py-2"
                >
                  <span className="truncate text-xs text-[var(--ink-primary)]">{st.title}</span>
                  <button
                    type="button"
                    aria-label="Remove"
                    onClick={() =>
                      setSubtasks((prev) => prev.filter((item) => item.id !== st.id))
                    }
                    className="ml-2 flex h-6 w-6 shrink-0 items-center justify-center rounded-full text-[var(--ink-tertiary)] hover:text-[#FF453A]"
                  >
                    <Trash2 size={13} strokeWidth={1.75} />
                  </button>
                </div>
              ))}
            </div>
          )}

          <div className="flex items-center gap-2">
            <input
              type="text"
              value={subtaskInput}
              onChange={(e) => setSubtaskInput(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === 'Enter') {
                  e.preventDefault()
                  handleAddSubtask()
                }
              }}
              placeholder="Subtask"
              className="h-9 flex-1 rounded-[12px] border border-[var(--hairline)] bg-[var(--surface-2)] px-3 text-xs text-[var(--ink-primary)] placeholder:text-[var(--ink-tertiary)]"
            />
            <button
              type="button"
              aria-label="Add subtask"
              onClick={handleAddSubtask}
              className="flex h-9 w-9 shrink-0 items-center justify-center rounded-[12px] border border-[var(--hairline)] bg-[var(--surface-2)] text-[var(--ink-primary)] hover:bg-[var(--surface-3)] active:scale-[0.97]"
            >
              <Plus size={15} strokeWidth={1.75} />
            </button>
          </div>
        </div>

        <button
          type="submit"
          disabled={!title.trim()}
          className="h-11 w-full rounded-full bg-[var(--accent)] text-sm font-semibold text-white transition-opacity disabled:opacity-40 active:scale-[0.98]"
        >
          {initialTask ? 'Save' : 'Add Task'}
        </button>
      </motion.form>
    </div>
  )
}
