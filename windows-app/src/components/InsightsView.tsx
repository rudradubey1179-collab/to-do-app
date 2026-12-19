import React, { useMemo, useState } from 'react'
import { ChevronLeft, ChevronRight } from 'lucide-react'
import {
  addDaysIso,
  DailyNoteEntity,
  formatIsoDate,
  MasteryNodeEntity,
  SkillTrack,
  TaskEntity
} from '../types'

interface InsightsViewProps {
  todayDate: string
  tasks: TaskEntity[]
  dailyNotes: DailyNoteEntity[]
  masteryNodes: MasteryNodeEntity[]
}

function formatHoursMinutes(totalMinutes: number): string {
  const safe = Math.max(0, Math.round(totalMinutes))
  if (safe < 60) return `${safe}m`
  const h = Math.floor(safe / 60)
  const m = safe % 60
  return m === 0 ? `${h}h` : `${h}h ${m}m`
}

interface HeatmapCell {
  iso: string
  count: number
  level: number
  inRange: boolean
}

interface MonthBlock {
  key: string
  label: string
  weeks: HeatmapCell[][]
}

export const InsightsView: React.FC<InsightsViewProps> = ({
  todayDate,
  tasks,
  dailyNotes,
  masteryNodes
}) => {
  const currentYear = Number(todayDate.slice(0, 4)) || new Date().getFullYear()
  const [selectedYear, setSelectedYear] = useState<number>(currentYear)
  const [hoveredCell, setHoveredCell] = useState<{ date: string; count: number } | null>(null)

  const stats = useMemo(() => {
    const total = tasks.length
    const completed = tasks.filter((t) => t.isCompleted).length
    const rate = total > 0 ? Math.round((completed / total) * 100) : 0
    const focusMinutes = tasks.reduce((sum, t) => {
      const used = Math.max(0, t.focusTotalSeconds - t.focusRemainingSeconds)
      if (t.isCompleted && used === 0) return sum + (t.estimatedMinutes || 25)
      return sum + Math.round(used / 60)
    }, 0)

    // Current streak ending today or yesterday
    const completedDates = new Set(tasks.filter((t) => t.isCompleted).map((t) => t.targetDate))
    let streak = 0
    let cursor = completedDates.has(todayDate) ? todayDate : addDaysIso(todayDate, -1)
    while (completedDates.has(cursor)) {
      streak += 1
      cursor = addDaysIso(cursor, -1)
    }

    // Build fixed single-calendar-year (Jan 1 – Dec 31) heatmap map & active days / max streak
    const countByDate = new Map<string, number>()
    for (const t of tasks) {
      if (!t.isCompleted) continue
      const dateKey = t.completedAt
        ? formatIsoDate(new Date(t.completedAt))
        : t.targetDate
      if (dateKey) {
        countByDate.set(dateKey, (countByDate.get(dateKey) || 0) + 1)
      }
    }

    const startIso = `${selectedYear}-01-01`
    const endIso = `${selectedYear}-12-31`
    const maxCount = Math.max(4, ...Array.from(countByDate.values()))
    let activeDays = 0
    let maxStreak = 0
    let runningStreak = 0

    const months: MonthBlock[] = []
    for (let monthIdx = 0; monthIdx < 12; monthIdx++) {
      const daysInMonth = new Date(selectedYear, monthIdx + 1, 0).getDate()
      const monthKey = `${selectedYear}-${String(monthIdx + 1).padStart(2, '0')}`
      const monthLabel = new Date(selectedYear, monthIdx, 1).toLocaleDateString('en-US', {
        month: 'short'
      })
      const weeks: HeatmapCell[][] = []

      for (let dayNum = 1; dayNum <= daysInMonth; dayNum++) {
        const dt = new Date(selectedYear, monthIdx, dayNum)
        const iso = `${monthKey}-${String(dayNum).padStart(2, '0')}`
        const dow = (dt.getDay() + 6) % 7 // Mon=0..Sun=6
        const count = countByDate.get(iso) || 0

        if (count > 0) {
          activeDays += 1
          runningStreak += 1
          if (runningStreak > maxStreak) maxStreak = runningStreak
        } else {
          runningStreak = 0
        }

        const level =
          count === 0
            ? 0
            : count >= maxCount * 0.75
            ? 4
            : count >= maxCount * 0.5
            ? 3
            : count >= maxCount * 0.25
            ? 2
            : 1

        if (weeks.length === 0 || dow === 0) {
          weeks.push(
            Array.from({ length: 7 }, () => ({ iso: '', count: 0, level: 0, inRange: false }))
          )
        }
        weeks[weeks.length - 1][dow] = {
          iso,
          count,
          level,
          inRange: true
        }
      }

      months.push({ key: monthKey, label: monthLabel, weeks })
    }

    const totalWeeks = months.reduce((sum, m) => sum + m.weeks.length, 0)

    const last7Days = Array.from({ length: 7 }, (_, i) => {
      const iso = addDaysIso(todayDate, i - 6)
      const d = new Date(iso + 'T00:00:00')
      const dayTotal = tasks.filter((t) => t.targetDate === iso).length
      const dayDone = tasks.filter((t) => t.targetDate === iso && t.isCompleted).length
      return {
        iso,
        label: d.toLocaleDateString('en-US', { weekday: 'short' }),
        total: dayTotal,
        done: dayDone
      }
    })

    const maxDay = Math.max(1, ...last7Days.map((d) => Math.max(d.total, d.done)))

    // Match Android MasteryTrackerViewModel combined syllabus formula (65% milestones + 35% solved questions)
    const tracks: { track: SkillTrack; label: string; pct: number; solved: number }[] = (
      [
        ['PHYSICS', 'Physics'],
        ['CHEMISTRY', 'Chemistry'],
        ['MATHEMATICS', 'Mathematics']
      ] as const
    ).map(([track, label]) => {
      const group = masteryNodes.filter((n) => n.subject === track)
      const count = Math.max(1, group.length)
      const totalM = count * 4
      const doneM = group.reduce(
        (acc, n) =>
          acc +
          (n.lecturesDone ? 1 : 0) +
          (n.notesDone ? 1 : 0) +
          (n.dppDone ? 1 : 0) +
          (n.extraQuestionsDone ? 1 : 0),
        0
      )
      const syllabusFrac = doneM / totalM
      const qTarget = count * 30
      const solvedCredit = group.reduce(
        (acc, n) => acc + Math.min(45, n.questionsSolved + n.mediumCount + n.hardCount),
        0
      )
      const qFrac = Math.min(1, solvedCredit / qTarget)
      const combinedPct = Math.round((syllabusFrac * 0.65 + qFrac * 0.35) * 100)
      const solved = group.reduce((acc, n) => acc + n.questionsSolved + n.mediumCount + n.hardCount, 0)
      return { track, label, pct: combinedPct, solved }
    })

    return {
      total,
      completed,
      rate,
      focusMinutes,
      streak,
      activeDays,
      maxStreak,
      months,
      totalWeeks,
      startIso,
      endIso,
      last7Days,
      maxDay,
      tracks
    }
  }, [tasks, masteryNodes, todayDate, selectedYear])

  const sortedNotes = useMemo(
    () => [...dailyNotes].filter((n) => n.note.trim().length > 0).sort((a, b) => b.date.localeCompare(a.date)).slice(0, 8),
    [dailyNotes]
  )

  const cellStyleForLevel = (level: number): React.CSSProperties => {
    switch (level) {
      case 1:
        return { backgroundColor: 'var(--accent)', opacity: 0.28 }
      case 2:
        return { backgroundColor: 'var(--accent)', opacity: 0.5 }
      case 3:
        return { backgroundColor: 'var(--accent)', opacity: 0.74 }
      case 4:
        return { backgroundColor: 'var(--accent)', opacity: 1 }
      default:
        return { backgroundColor: 'var(--surface-2)' }
    }
  }

  return (
    <div className="mx-auto flex w-full max-w-[1160px] flex-col gap-5 px-6 py-6">
      <div>
        <h1 className="text-[28px] font-semibold leading-[1.15] tracking-[-0.025em] text-[var(--ink-primary)]">
          Insights
        </h1>
      </div>

      {/* 4 KPI Cards */}
      <div className="grid grid-cols-2 gap-4 lg:grid-cols-4">
        {[
          { label: 'Completion', value: `${stats.rate}%` },
          { label: 'Completed', value: `${stats.completed}/${stats.total}` },
          { label: 'Focus Time', value: formatHoursMinutes(stats.focusMinutes) },
          { label: 'Streak', value: `${stats.streak}d` }
        ].map((kpi) => (
          <div
            key={kpi.label}
            className="squircle rounded-[24px] border border-[var(--hairline)] bg-[var(--surface-1)] p-5"
          >
            <p className="text-xs font-medium text-[var(--ink-secondary)]">{kpi.label}</p>
            <p className="mt-2 text-3xl font-semibold tracking-tight text-[var(--ink-primary)] tabular-nums">
              {kpi.value}
            </p>
          </div>
        ))}
      </div>

      {/* Whole-Year Activity Heatmap (Single Frame, Zero Scroll) */}
      <div className="squircle flex flex-col gap-3.5 rounded-[24px] border border-[var(--hairline)] bg-[var(--surface-1)] p-5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex flex-wrap items-center gap-3">
            <p className="text-sm font-semibold text-[var(--ink-primary)]">Activity</p>
            <div className="inline-flex items-center gap-0.5 rounded-full border border-[var(--hairline)] bg-[var(--surface-2)] p-0.5">
              <button
                type="button"
                aria-label="Previous year"
                onClick={() => {
                  setHoveredCell(null)
                  setSelectedYear((y) => y - 1)
                }}
                className="flex h-6 w-6 items-center justify-center rounded-full text-[var(--ink-secondary)] transition-colors hover:bg-[var(--surface-1)] hover:text-[var(--ink-primary)] active:scale-95"
              >
                <ChevronLeft size={13} strokeWidth={1.75} />
              </button>
              <span className="min-w-[40px] px-1 text-center text-xs font-semibold text-[var(--ink-primary)] tabular-nums">
                {selectedYear}
              </span>
              <button
                type="button"
                aria-label="Next year"
                onClick={() => {
                  setHoveredCell(null)
                  setSelectedYear((y) => y + 1)
                }}
                className="flex h-6 w-6 items-center justify-center rounded-full text-[var(--ink-secondary)] transition-colors hover:bg-[var(--surface-1)] hover:text-[var(--ink-primary)] active:scale-95"
              >
                <ChevronRight size={13} strokeWidth={1.75} />
              </button>
            </div>
            <span className="text-xs text-[var(--ink-secondary)] tabular-nums">
              Active days: {stats.activeDays} · Max streak: {stats.maxStreak}d
            </span>
            {hoveredCell && (
              <span className="rounded-full border border-[var(--hairline)] bg-[var(--surface-2)] px-2.5 py-0.5 text-xs font-medium text-[var(--ink-primary)] tabular-nums">
                {hoveredCell.date} · {hoveredCell.count}
              </span>
            )}
          </div>

          <div className="flex items-center gap-1.5 text-[11px] text-[var(--ink-tertiary)]">
            <span>Less</span>
            {[0, 1, 2, 3, 4].map((lvl) => (
              <span
                key={lvl}
                style={cellStyleForLevel(lvl)}
                className="h-2.5 w-2.5 rounded-[3px] border border-[var(--hairline)]"
              />
            ))}
            <span>More</span>
          </div>
        </div>

        {/* Full-year responsive calendar grid grouped by month — fits cleanly in one frame */}
        <div className="flex w-full items-stretch gap-2">
          {stats.months.map((month) => (
            <div
              key={month.key}
              style={{ flex: month.weeks.length }}
              className="flex min-w-0 flex-col gap-1.5"
            >
              <div
                style={{ gridTemplateColumns: `repeat(${month.weeks.length}, minmax(0, 1fr))` }}
                className="grid gap-[3px]"
              >
                {month.weeks.map((week, wIdx) => (
                  <div key={wIdx} className="grid grid-rows-7 gap-[3px]">
                    {week.map((cell, rIdx) =>
                      cell.inRange ? (
                        <button
                          key={cell.iso}
                          type="button"
                          aria-label={`${cell.iso}: ${cell.count}`}
                          onMouseEnter={() => setHoveredCell({ date: cell.iso, count: cell.count })}
                          onMouseLeave={() => setHoveredCell(null)}
                          onFocus={() => setHoveredCell({ date: cell.iso, count: cell.count })}
                          style={cellStyleForLevel(cell.level)}
                          className={`aspect-square w-full rounded-[2.5px] transition-transform duration-150 hover:scale-125 ${
                            cell.level === 0 ? 'border border-[var(--hairline)]' : ''
                          } ${cell.iso === todayDate ? 'ring-1 ring-[var(--ink-primary)]/50' : ''}`}
                        />
                      ) : (
                        <span
                          key={`empty-${wIdx}-${rIdx}`}
                          aria-hidden="true"
                          className="aspect-square w-full opacity-0 pointer-events-none"
                        />
                      )
                    )}
                  </div>
                ))}
              </div>
              <span className="truncate text-center text-[10px] font-medium text-[var(--ink-tertiary)]">
                {month.label}
              </span>
            </div>
          ))}
        </div>
      </div>

      <div className="grid grid-cols-1 gap-5 lg:grid-cols-12">
        {/* 7-Day Execution Chart */}
        <div className="squircle flex flex-col justify-between rounded-[24px] border border-[var(--hairline)] bg-[var(--surface-1)] p-5 lg:col-span-7">
          <p className="text-sm font-semibold text-[var(--ink-primary)]">7 Days</p>

          <div className="mt-6 flex h-44 items-end justify-between gap-3">
            {stats.last7Days.map((day) => {
              const totalH = Math.round((day.total / stats.maxDay) * 100)
              const doneH = Math.round((day.done / stats.maxDay) * 100)
              return (
                <div key={day.iso} className="flex flex-1 flex-col items-center gap-2">
                  <div className="relative flex h-32 w-full max-w-[32px] items-end justify-center overflow-hidden rounded-[10px] bg-[var(--surface-2)]">
                    <div
                      style={{ height: `${totalH}%` }}
                      className="w-full rounded-[10px] bg-[var(--surface-3)] transition-all duration-300"
                    />
                    <div
                      style={{ height: `${doneH}%` }}
                      className="absolute bottom-0 w-full rounded-[10px] bg-[var(--accent)] transition-all duration-300"
                    />
                  </div>
                  <span className="text-xs text-[var(--ink-secondary)]">{day.label}</span>
                </div>
              )
            })}
          </div>
        </div>

        {/* Subject Mastery Bars */}
        <div className="squircle flex flex-col gap-4 rounded-[24px] border border-[var(--hairline)] bg-[var(--surface-1)] p-5 lg:col-span-5">
          <p className="text-sm font-semibold text-[var(--ink-primary)]">Syllabus</p>

          <div className="flex flex-col gap-4">
            {stats.tracks.map((tr) => (
              <div key={tr.track} className="flex flex-col gap-1.5">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-medium text-[var(--ink-primary)]">{tr.label}</span>
                  <span className="text-[var(--ink-secondary)] tabular-nums">
                    {tr.pct}% · {tr.solved}
                  </span>
                </div>
                <div className="h-2 w-full overflow-hidden rounded-full bg-[var(--surface-2)]">
                  <div
                    style={{ width: `${tr.pct}%` }}
                    className="h-full rounded-full bg-[var(--accent)] transition-all duration-300"
                  />
                </div>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Recent Notes */}
      <div className="squircle rounded-[24px] border border-[var(--hairline)] bg-[var(--surface-1)] p-5">
        <p className="text-sm font-semibold text-[var(--ink-primary)]">Notes</p>
        {sortedNotes.length === 0 ? (
          <p className="py-8 text-center text-sm text-[var(--ink-secondary)]">No notes</p>
        ) : (
          <div className="mt-3 flex flex-col">
            {sortedNotes.map((n, idx) => (
              <div key={n.date}>
                <div className="flex items-start justify-between gap-4 py-3">
                  <span className="shrink-0 text-xs font-medium text-[var(--ink-secondary)] tabular-nums">
                    {n.date}
                  </span>
                  <p className="flex-1 text-sm text-[var(--ink-primary)]">{n.note}</p>
                </div>
                {idx < sortedNotes.length - 1 && <div className="h-px bg-[var(--hairline)]" />}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  )
}
