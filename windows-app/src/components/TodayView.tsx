import React, { useMemo, useState } from 'react'
import {
  Check,
  Clock,
  Pencil,
  Play,
  Plus,
  Search,
  Sparkles,
  Star,
  Trash2
} from 'lucide-react'
import { parseSubtasks, TaskEntity, TaskFilter } from '../types'
import { SegmentedControl } from './SegmentedControl'

interface TodayViewProps {
  todayDate: string
  tasks: TaskEntity[]
  overdueTasks: TaskEntity[]
  dailyNote: string
  onSaveDailyNote: (note: string) => void
  onOpenAdd: () => void
  onOpenAiPlan: () => void
  onEditTask: (task: TaskEntity) => void
  onToggleTask: (task: TaskEntity) => void
  onToggleStar: (task: TaskEntity) => void
  onToggleSubtask: (task: TaskEntity, subtaskId: string) => void
  onDeleteTask: (task: TaskEntity) => void
  onStartFocus: (task: TaskEntity) => void
  onMoveOverdueToday: () => void
}

export const TodayView: React.FC<TodayViewProps> = ({
  todayDate,
  tasks,
  overdueTasks,
  dailyNote,
  onSaveDailyNote,
  onOpenAdd,
  onOpenAiPlan,
  onEditTask,
  onToggleTask,
  onToggleStar,
  onToggleSubtask,
  onDeleteTask,
  onStartFocus,
  onMoveOverdueToday
}) => {
  const [filter, setFilter] = useState<TaskFilter>('ALL')
  const [onlyStarred, setOnlyStarred] = useState(false)
  const [search, setSearch] = useState('')
  const [expandedTaskId, setExpandedTaskId] = useState<number | null>(null)

  const todayTasks = useMemo(
    () =>
      tasks
        .filter((t) => t.targetDate === todayDate)
        .sort((a, b) => {
          if (a.isCompleted !== b.isCompleted) return a.isCompleted ? 1 : -1
          if (a.isStarred !== b.isStarred) return a.isStarred ? -1 : 1
          return b.id - a.id
        }),
    [tasks, todayDate]
  )

  const filteredTasks = useMemo(() => {
    const q = search.trim().toLowerCase()
    return todayTasks.filter((t) => {
      if (filter === 'PENDING' && t.isCompleted) return false
      if (filter === 'COMPLETED' && !t.isCompleted) return false
      if (onlyStarred && !t.isStarred) return false
      if (q && !t.title.toLowerCase().includes(q) && !t.description.toLowerCase().includes(q)) return false
      return true
    })
  }, [todayTasks, filter, onlyStarred, search])

  const totalCount = todayTasks.length
  const doneCount = todayTasks.filter((t) => t.isCompleted).length
  const pct = totalCount > 0 ? Math.round((doneCount / totalCount) * 100) : 0
  const remainingMinutes = todayTasks
    .filter((t) => !t.isCompleted)
    .reduce((acc, t) => acc + (t.estimatedMinutes || 25), 0)

  const dateLabel = new Date(todayDate + 'T00:00:00').toLocaleDateString('en-US', {
    weekday: 'long',
    month: 'short',
    day: 'numeric'
  })

  const ringRadius = 42
  const ringCircumference = 2 * Math.PI * ringRadius
  const ringOffset = ringCircumference * (1 - pct / 100)

  return (
    <div className="mx-auto flex w-full max-w-[1160px] flex-col gap-6 px-6 py-6">
      {/* Header Row */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-[28px] font-semibold leading-[1.15] tracking-[-0.025em] text-[var(--ink-primary)]">
            Today
          </h1>
          <p className="mt-1 text-sm text-[var(--ink-secondary)] tabular-nums">{dateLabel}</p>
        </div>

        <div className="flex items-center gap-2.5">
          <button
            type="button"
            onClick={onOpenAiPlan}
            className="flex h-10 items-center gap-2 rounded-full border border-[var(--hairline)] bg-[var(--surface-1)] px-4 text-[13px] font-medium text-[var(--ink-primary)] transition-colors duration-150 hover:bg-[var(--surface-3)] active:scale-[0.97]"
          >
            <Sparkles size={15} strokeWidth={1.75} className="text-[var(--accent)]" />
            <span>AI Plan</span>
          </button>

          <button
            type="button"
            onClick={onOpenAdd}
            className="flex h-10 items-center gap-1.5 rounded-full bg-[var(--accent)] px-4 text-[13px] font-semibold text-white transition-opacity duration-150 hover:opacity-90 active:scale-[0.97]"
          >
            <Plus size={16} strokeWidth={2} />
            <span>New Task</span>
          </button>
        </div>
      </div>

      {/* Main Grid */}
      <div className="grid grid-cols-1 gap-5 lg:grid-cols-12">
        {/* Left Tasks Workspace */}
        <div className="flex flex-col gap-4 lg:col-span-8">
          {overdueTasks.length > 0 && (
            <div className="squircle flex items-center justify-between rounded-[20px] border border-[var(--hairline)] bg-[var(--surface-1)] px-4 py-3">
              <div className="flex items-center gap-2.5">
                <span className="h-2 w-2 rounded-full bg-[var(--amber)]" />
                <span className="text-sm font-medium text-[var(--ink-primary)] tabular-nums">
                  {overdueTasks.length} overdue
                </span>
              </div>
              <button
                type="button"
                onClick={onMoveOverdueToday}
                className="rounded-full bg-[var(--accent-tint)] px-3.5 py-1.5 text-xs font-semibold text-[var(--accent)] transition-opacity hover:opacity-90 active:scale-[0.97]"
              >
                Move to Today
              </button>
            </div>
          )}

          {/* Filter + Search Bar */}
          <div className="flex flex-wrap items-center justify-between gap-3">
            <SegmentedControl
              layoutId="today-filter-pill"
              compact
              value={filter}
              onChange={setFilter}
              options={[
                { value: 'ALL', label: 'All' },
                { value: 'PENDING', label: 'Left' },
                { value: 'COMPLETED', label: 'Done' }
              ]}
            />

            <div className="flex items-center gap-2">
              <div className="relative flex items-center">
                <Search
                  size={14}
                  strokeWidth={1.75}
                  className="pointer-events-none absolute left-3 text-[var(--ink-tertiary)]"
                />
                <input
                  type="text"
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  placeholder="Search"
                  className="h-9 w-48 rounded-full border border-[var(--hairline)] bg-[var(--surface-1)] pl-8 pr-3 text-[13px] text-[var(--ink-primary)] placeholder:text-[var(--ink-tertiary)]"
                />
              </div>

              <button
                type="button"
                aria-label="Starred"
                onClick={() => setOnlyStarred((s) => !s)}
                className={`flex h-9 w-9 items-center justify-center rounded-full border transition-colors duration-150 active:scale-[0.97] ${
                  onlyStarred
                    ? 'border-transparent bg-[var(--accent-tint)] text-[var(--accent)]'
                    : 'border-[var(--hairline)] bg-[var(--surface-1)] text-[var(--ink-secondary)] hover:text-[var(--ink-primary)]'
                }`}
              >
                <Star size={14} strokeWidth={1.75} fill={onlyStarred ? 'currentColor' : 'none'} />
              </button>
            </div>
          </div>

          {/* One UI Grouped Task List (Outer 24px, Padding 8px -> Inner rows 16px) */}
          <div className="squircle rounded-[24px] border border-[var(--hairline)] bg-[var(--surface-1)] p-2">
            {filteredTasks.length === 0 ? (
              <div className="flex flex-col items-center justify-center gap-3 py-14">
                <p className="text-sm text-[var(--ink-secondary)]">No tasks</p>
                <button
                  type="button"
                  onClick={onOpenAdd}
                  className="rounded-full bg-[var(--accent-tint)] px-4 py-2 text-xs font-semibold text-[var(--accent)] transition-opacity hover:opacity-90 active:scale-[0.97]"
                >
                  New Task
                </button>
              </div>
            ) : (
              <div className="flex flex-col">
                {filteredTasks.map((task, idx) => {
                  const subtasks = parseSubtasks(task.subtasksRaw)
                  const subDone = subtasks.filter((s) => s.isCompleted).length
                  const isExpanded = expandedTaskId === task.id

                  return (
                    <div key={task.id} className="group">
                      <div className="flex items-center gap-3 rounded-[16px] px-3 py-3 transition-colors duration-150 hover:bg-[var(--surface-2)]">
                        <button
                          type="button"
                          aria-label={task.isCompleted ? 'Mark incomplete' : 'Mark complete'}
                          onClick={() => onToggleTask(task)}
                          className={`flex h-6 w-6 shrink-0 items-center justify-center rounded-full border transition-all duration-150 active:scale-[0.92] ${
                            task.isCompleted
                              ? 'border-[var(--accent)] bg-[var(--accent)] text-white'
                              : 'border-[var(--hairline-active)] bg-transparent hover:border-[var(--accent)]'
                          }`}
                        >
                          {task.isCompleted && <Check size={13} strokeWidth={2.5} />}
                        </button>

                        <button
                          type="button"
                          onClick={() => setExpandedTaskId(isExpanded ? null : task.id)}
                          className="flex min-w-0 flex-1 flex-col text-left"
                        >
                          <div className="flex items-center gap-2">
                            <span
                              className={`truncate text-[15px] font-medium ${
                                task.isCompleted
                                  ? 'line-through text-[var(--ink-tertiary)]'
                                  : 'text-[var(--ink-primary)]'
                              }`}
                            >
                              {task.title}
                            </span>
                            {task.priority === 'HIGH' && !task.isCompleted && (
                              <span className="h-1.5 w-1.5 shrink-0 rounded-full bg-[var(--red)]" />
                            )}
                          </div>

                          <div className="mt-1 flex flex-wrap items-center gap-2 text-xs text-[var(--ink-secondary)] tabular-nums">
                            <span>{task.category.replace('_', ' ')}</span>
                            {task.estimatedMinutes && (
                              <span className="inline-flex items-center gap-1">
                                <Clock size={11} strokeWidth={1.75} />
                                {task.estimatedMinutes}m
                              </span>
                            )}
                            {subtasks.length > 0 && (
                              <span>
                                {subDone}/{subtasks.length}
                              </span>
                            )}
                          </div>
                        </button>

                        <div className="flex shrink-0 items-center gap-1">
                          <button
                            type="button"
                            aria-label="Focus"
                            onClick={() => onStartFocus(task)}
                            className="flex h-9 w-9 items-center justify-center rounded-[12px] text-[var(--ink-secondary)] transition-colors hover:bg-[var(--accent-tint)] hover:text-[var(--accent)] active:scale-[0.95]"
                          >
                            <Play size={14} strokeWidth={1.75} />
                          </button>

                          <button
                            type="button"
                            aria-label="Star"
                            onClick={() => onToggleStar(task)}
                            className={`flex h-9 w-9 items-center justify-center rounded-[12px] transition-colors active:scale-[0.95] ${
                              task.isStarred
                                ? 'text-[var(--amber)]'
                                : 'text-[var(--ink-secondary)] hover:bg-[var(--surface-3)] hover:text-[var(--ink-primary)]'
                            }`}
                          >
                            <Star size={14} strokeWidth={1.75} fill={task.isStarred ? 'currentColor' : 'none'} />
                          </button>

                          <button
                            type="button"
                            aria-label="Edit"
                            onClick={() => onEditTask(task)}
                            className="flex h-9 w-9 items-center justify-center rounded-[12px] text-[var(--ink-secondary)] transition-colors hover:bg-[var(--surface-3)] hover:text-[var(--ink-primary)] active:scale-[0.95]"
                          >
                            <Pencil size={14} strokeWidth={1.75} />
                          </button>

                          <button
                            type="button"
                            aria-label="Delete"
                            onClick={() => onDeleteTask(task)}
                            className="flex h-9 w-9 items-center justify-center rounded-[12px] text-[var(--ink-secondary)] transition-colors hover:bg-[var(--surface-3)] hover:text-[var(--red)] active:scale-[0.95]"
                          >
                            <Trash2 size={14} strokeWidth={1.75} />
                          </button>
                        </div>
                      </div>

                      {/* Expandable Subtasks & Description */}
                      {isExpanded && (task.description || subtasks.length > 0) && (
                        <div className="mb-2 ml-12 mr-3 flex flex-col gap-2 rounded-[12px] bg-[var(--surface-2)] p-3">
                          {task.description && (
                            <p className="text-xs leading-relaxed text-[var(--ink-secondary)]">
                              {task.description}
                            </p>
                          )}
                          {subtasks.map((sub) => (
                            <button
                              key={sub.id}
                              type="button"
                              onClick={() => onToggleSubtask(task, sub.id)}
                              className="flex items-center gap-2.5 rounded-[8px] py-1 text-left text-xs transition-colors hover:text-[var(--ink-primary)]"
                            >
                              <span
                                className={`flex h-4 w-4 shrink-0 items-center justify-center rounded-full border ${
                                  sub.isCompleted
                                    ? 'border-[var(--accent)] bg-[var(--accent)] text-white'
                                    : 'border-[var(--hairline-active)]'
                                }`}
                              >
                                {sub.isCompleted && <Check size={10} strokeWidth={2.5} />}
                              </span>
                              <span
                                className={
                                  sub.isCompleted
                                    ? 'line-through text-[var(--ink-tertiary)]'
                                    : 'text-[var(--ink-primary)]'
                                }
                              >
                                {sub.title}
                              </span>
                            </button>
                          ))}
                        </div>
                      )}

                      {idx < filteredTasks.length - 1 && (
                        <div className="mx-4 h-px bg-[var(--hairline)]" />
                      )}
                    </div>
                  )
                })}
              </div>
            )}
          </div>
        </div>

        {/* Right Summary & Daily Notes Column */}
        <div className="flex flex-col gap-4 lg:col-span-4">
          <div className="squircle rounded-[24px] border border-[var(--hairline)] bg-[var(--surface-1)] p-5">
            <div className="flex items-center justify-between">
              <div>
                <p className="text-xs font-medium text-[var(--ink-secondary)]">Progress</p>
                <p className="mt-1 text-3xl font-semibold tracking-tight text-[var(--ink-primary)] tabular-nums">
                  {pct}%
                </p>
              </div>

              <svg width="96" height="96" viewBox="0 0 100 100" className="-rotate-90">
                <circle
                  cx="50"
                  cy="50"
                  r={ringRadius}
                  fill="none"
                  stroke="var(--surface-3)"
                  strokeWidth="8"
                />
                <circle
                  cx="50"
                  cy="50"
                  r={ringRadius}
                  fill="none"
                  stroke="var(--accent)"
                  strokeWidth="8"
                  strokeLinecap="round"
                  strokeDasharray={ringCircumference}
                  strokeDashoffset={ringOffset}
                  className="transition-all duration-300"
                />
              </svg>
            </div>

            <div className="mt-4 grid grid-cols-2 gap-2.5">
              <div className="rounded-[14px] bg-[var(--surface-2)] p-3">
                <p className="text-xs text-[var(--ink-secondary)]">Completed</p>
                <p className="mt-1 text-lg font-semibold text-[var(--ink-primary)] tabular-nums">
                  {doneCount}/{totalCount}
                </p>
              </div>
              <div className="rounded-[14px] bg-[var(--surface-2)] p-3">
                <p className="text-xs text-[var(--ink-secondary)]">Remaining</p>
                <p className="mt-1 text-lg font-semibold text-[var(--ink-primary)] tabular-nums">
                  {remainingMinutes >= 60
                    ? `${Math.floor(remainingMinutes / 60)}h${remainingMinutes % 60 > 0 ? ` ${remainingMinutes % 60}m` : ''}`
                    : `${remainingMinutes}m`}
                </p>
              </div>
            </div>
          </div>

          <div className="squircle rounded-[24px] border border-[var(--hairline)] bg-[var(--surface-1)] p-5">
            <p className="text-sm font-semibold text-[var(--ink-primary)]">Notes</p>
            <textarea
              value={dailyNote}
              onChange={(e) => onSaveDailyNote(e.target.value)}
              placeholder="Notes"
              rows={6}
              className="mt-3 w-full resize-none rounded-[14px] border border-[var(--hairline)] bg-[var(--surface-2)] p-3 text-sm text-[var(--ink-primary)] placeholder:text-[var(--ink-tertiary)]"
            />
          </div>
        </div>
      </div>
    </div>
  )
}
