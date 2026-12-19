import React, { useMemo, useState } from 'react'
import { Calendar, Check, Clock, Pencil, Plus, Star, Trash2 } from 'lucide-react'
import { addDaysIso, TaskEntity } from '../types'

interface ScheduleViewProps {
  todayDate: string
  tasks: TaskEntity[]
  onOpenAddForDate: (date: string) => void
  onEditTask: (task: TaskEntity) => void
  onToggleTask: (task: TaskEntity) => void
  onToggleStar: (task: TaskEntity) => void
  onDeleteTask: (task: TaskEntity) => void
  onMoveToDate: (task: TaskEntity, date: string) => void
}

export const ScheduleView: React.FC<ScheduleViewProps> = ({
  todayDate,
  tasks,
  onOpenAddForDate,
  onEditTask,
  onToggleTask,
  onToggleStar,
  onDeleteTask,
  onMoveToDate
}) => {
  const [selectedDate, setSelectedDate] = useState(todayDate)

  const upcomingDays = useMemo(() => {
    return Array.from({ length: 14 }, (_, idx) => {
      const iso = addDaysIso(todayDate, idx)
      const d = new Date(iso + 'T00:00:00')
      const count = tasks.filter((t) => t.targetDate === iso && !t.isCompleted).length
      return {
        iso,
        weekday: d.toLocaleDateString('en-US', { weekday: 'short' }),
        dayNum: d.getDate(),
        count
      }
    })
  }, [todayDate, tasks])

  const dayTasks = useMemo(
    () =>
      tasks
        .filter((t) => t.targetDate === selectedDate)
        .sort((a, b) => {
          if (a.isCompleted !== b.isCompleted) return a.isCompleted ? 1 : -1
          if (a.isStarred !== b.isStarred) return a.isStarred ? -1 : 1
          return b.id - a.id
        }),
    [tasks, selectedDate]
  )

  const selectedLabel = new Date(selectedDate + 'T00:00:00').toLocaleDateString('en-US', {
    weekday: 'long',
    month: 'long',
    day: 'numeric'
  })

  return (
    <div className="mx-auto flex w-full max-w-[1160px] flex-col gap-5 px-6 py-6">
      <div className="flex items-center justify-between gap-4">
        <div>
          <h1 className="text-[28px] font-semibold leading-[1.15] tracking-[-0.025em] text-[var(--ink-primary)]">
            Schedule
          </h1>
          <p className="mt-1 text-sm text-[var(--ink-secondary)] tabular-nums">{selectedLabel}</p>
        </div>

        <button
          type="button"
          onClick={() => onOpenAddForDate(selectedDate)}
          className="flex h-10 items-center gap-1.5 rounded-full bg-[var(--accent)] px-4 text-[13px] font-semibold text-white transition-opacity duration-150 hover:opacity-90 active:scale-[0.97]"
        >
          <Plus size={16} strokeWidth={2} />
          <span>New Task</span>
        </button>
      </div>

      {/* 14-Day Horizontal Strip (Outer 24px, Padding 8px -> Inner cells 16px) */}
      <div className="squircle grid grid-cols-7 gap-2 rounded-[24px] border border-[var(--hairline)] bg-[var(--surface-1)] p-2 lg:grid-cols-[repeat(14,minmax(0,1fr))]">
        {upcomingDays.map((day) => {
          const active = day.iso === selectedDate
          return (
            <button
              key={day.iso}
              type="button"
              onClick={() => setSelectedDate(day.iso)}
              className={`flex flex-col items-center justify-center rounded-[16px] py-2.5 transition-colors duration-150 active:scale-[0.97] ${
                active
                  ? 'bg-[var(--accent)] text-white'
                  : 'bg-[var(--surface-2)] text-[var(--ink-primary)] hover:bg-[var(--surface-3)]'
              }`}
            >
              <span
                className={`text-[11px] font-medium ${
                  active ? 'text-white/85' : 'text-[var(--ink-secondary)]'
                }`}
              >
                {day.weekday}
              </span>
              <span className="mt-1 text-base font-semibold tabular-nums">{day.dayNum}</span>
              <span
                className={`mt-1 h-1.5 w-1.5 rounded-full ${
                  day.count > 0
                    ? active
                      ? 'bg-white'
                      : 'bg-[var(--accent)]'
                    : 'bg-transparent'
                }`}
              />
            </button>
          )
        })}
      </div>

      {/* Day Task Ledger */}
      <div className="squircle rounded-[24px] border border-[var(--hairline)] bg-[var(--surface-1)] p-2">
        {dayTasks.length === 0 ? (
          <div className="flex flex-col items-center justify-center gap-3 py-14">
            <Calendar size={20} strokeWidth={1.75} className="text-[var(--ink-tertiary)]" />
            <p className="text-sm text-[var(--ink-secondary)]">No tasks</p>
            <button
              type="button"
              onClick={() => onOpenAddForDate(selectedDate)}
              className="rounded-full bg-[var(--accent-tint)] px-4 py-2 text-xs font-semibold text-[var(--accent)] transition-opacity hover:opacity-90 active:scale-[0.97]"
            >
              New Task
            </button>
          </div>
        ) : (
          <div className="flex flex-col">
            {dayTasks.map((task, idx) => (
              <div key={task.id}>
                <div className="flex items-center gap-3 rounded-[16px] px-3 py-3 transition-colors duration-150 hover:bg-[var(--surface-2)]">
                  <button
                    type="button"
                    aria-label={task.isCompleted ? 'Mark incomplete' : 'Mark complete'}
                    onClick={() => onToggleTask(task)}
                    className={`flex h-6 w-6 shrink-0 items-center justify-center rounded-full border transition-all duration-150 active:scale-[0.92] ${
                      task.isCompleted
                        ? 'border-[var(--accent)] bg-[var(--accent)] text-white'
                        : 'border-[var(--hairline-active)] hover:border-[var(--accent)]'
                    }`}
                  >
                    {task.isCompleted && <Check size={13} strokeWidth={2.5} />}
                  </button>

                  <div className="min-w-0 flex-1">
                    <p
                      className={`truncate text-[15px] font-medium ${
                        task.isCompleted
                          ? 'line-through text-[var(--ink-tertiary)]'
                          : 'text-[var(--ink-primary)]'
                      }`}
                    >
                      {task.title}
                    </p>
                    <div className="mt-1 flex items-center gap-2 text-xs text-[var(--ink-secondary)] tabular-nums">
                      <span>{task.category.replace('_', ' ')}</span>
                      {task.estimatedMinutes && (
                        <span className="inline-flex items-center gap-1">
                          <Clock size={11} strokeWidth={1.75} />
                          {task.estimatedMinutes}m
                        </span>
                      )}
                    </div>
                  </div>

                  <div className="flex items-center gap-1.5">
                    {selectedDate !== todayDate && (
                      <button
                        type="button"
                        onClick={() => onMoveToDate(task, todayDate)}
                        className="rounded-full bg-[var(--surface-2)] px-3 py-1.5 text-xs font-medium text-[var(--ink-secondary)] transition-colors hover:bg-[var(--surface-3)] hover:text-[var(--ink-primary)] active:scale-[0.97]"
                      >
                        Today
                      </button>
                    )}

                    <button
                      type="button"
                      aria-label="Star"
                      onClick={() => onToggleStar(task)}
                      className={`flex h-9 w-9 items-center justify-center rounded-[12px] transition-colors active:scale-[0.95] ${
                        task.isStarred
                          ? 'text-[var(--amber)]'
                          : 'text-[var(--ink-secondary)] hover:bg-[var(--surface-3)]'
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

                {idx < dayTasks.length - 1 && <div className="mx-4 h-px bg-[var(--hairline)]" />}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  )
}
