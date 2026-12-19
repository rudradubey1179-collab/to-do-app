import React from 'react'
import { motion } from 'framer-motion'
import { Check, Minus, Pause, Play, Plus, RotateCcw, X } from 'lucide-react'
import { SPRING_SHEET, TimerState } from '../types'
import { SegmentedControl } from './SegmentedControl'

interface FocusDrawerProps {
  timerState: TimerState
  onSetDurationMinutes: (minutes: number) => void
  onAdjustSeconds: (deltaSeconds: number) => void
  onStartOrResume: () => void
  onPause: () => void
  onReset: () => void
  onComplete: () => void
  onClose: () => void
}

type PresetOption = '25' | '45' | '60'

export const FocusDrawer: React.FC<FocusDrawerProps> = ({
  timerState,
  onSetDurationMinutes,
  onAdjustSeconds,
  onStartOrResume,
  onPause,
  onReset,
  onComplete,
  onClose
}) => {
  const mins = Math.floor(timerState.remainingSeconds / 60)
  const secs = timerState.remainingSeconds % 60
  const formatted = `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`

  const total = Math.max(1, timerState.totalSeconds)
  const progress = Math.max(0, Math.min(1, timerState.remainingSeconds / total))

  const radius = 84
  const circumference = 2 * Math.PI * radius
  const dashOffset = circumference * (1 - progress)

  const currentPreset: PresetOption =
    timerState.totalSeconds === 45 * 60
      ? '45'
      : timerState.totalSeconds === 60 * 60
      ? '60'
      : '25'

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-sm"
      onClick={onClose}
    >
      <motion.div
        initial={{ opacity: 0, scale: 0.96, y: 8 }}
        animate={{ opacity: 1, scale: 1, y: 0 }}
        exit={{ opacity: 0, scale: 0.96, y: 8 }}
        transition={SPRING_SHEET}
        onClick={(e) => e.stopPropagation()}
        className="squircle flex w-full max-w-[420px] flex-col items-center gap-5 rounded-[28px] border border-[var(--hairline)] bg-[var(--canvas)] p-6 shadow-2xl"
      >
        <div className="flex w-full items-center justify-between">
          <div className="min-w-0 flex-1 pr-2">
            <h2 className="text-xl font-semibold tracking-tight text-[var(--ink-primary)]">Focus</h2>
            {timerState.taskTitle && (
              <p className="truncate text-xs text-[var(--ink-secondary)]">{timerState.taskTitle}</p>
            )}
          </div>
          <button
            type="button"
            aria-label="Close"
            onClick={onClose}
            className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full text-[var(--ink-secondary)] transition-colors hover:bg-[var(--surface-3)] hover:text-[var(--ink-primary)]"
          >
            <X size={18} strokeWidth={1.75} />
          </button>
        </div>

        {/* Preset Duration Track */}
        <SegmentedControl
          layoutId="focus-preset-seg"
          value={currentPreset}
          onChange={(val) => onSetDurationMinutes(Number(val))}
          options={[
            { value: '25', label: '25m' },
            { value: '45', label: '45m' },
            { value: '60', label: '60m' }
          ]}
        />

        {/* Circular Chronometer */}
        <div className="relative flex h-52 w-52 items-center justify-center">
          <svg className="h-full w-full -rotate-90" viewBox="0 0 200 200">
            <circle
              cx="100"
              cy="100"
              r={radius}
              fill="none"
              stroke="var(--surface-2)"
              strokeWidth="10"
            />
            <circle
              cx="100"
              cy="100"
              r={radius}
              fill="none"
              stroke="var(--accent)"
              strokeWidth="10"
              strokeLinecap="round"
              strokeDasharray={circumference}
              strokeDashoffset={dashOffset}
              style={{ transition: 'stroke-dashoffset 0.35s cubic-bezier(0.22, 1, 0.36, 1)' }}
            />
          </svg>
          <div className="absolute flex flex-col items-center">
            <span className="text-[42px] font-semibold tracking-tight text-[var(--ink-primary)] tabular-nums">
              {formatted}
            </span>
          </div>
        </div>

        {/* Quick Time Adjustments */}
        <div className="flex items-center gap-3">
          <button
            type="button"
            onClick={() => onAdjustSeconds(-300)}
            className="flex h-9 items-center gap-1 rounded-full border border-[var(--hairline)] bg-[var(--surface-1)] px-3.5 text-xs font-medium text-[var(--ink-secondary)] tabular-nums hover:bg-[var(--surface-3)] hover:text-[var(--ink-primary)] active:scale-[0.97]"
          >
            <Minus size={13} strokeWidth={1.75} />
            <span>5m</span>
          </button>
          <button
            type="button"
            onClick={() => onAdjustSeconds(300)}
            className="flex h-9 items-center gap-1 rounded-full border border-[var(--hairline)] bg-[var(--surface-1)] px-3.5 text-xs font-medium text-[var(--ink-secondary)] tabular-nums hover:bg-[var(--surface-3)] hover:text-[var(--ink-primary)] active:scale-[0.97]"
          >
            <Plus size={13} strokeWidth={1.75} />
            <span>5m</span>
          </button>
        </div>

        {/* Transport Controls */}
        <div className="flex w-full items-center gap-2.5">
          <button
            type="button"
            aria-label="Reset"
            onClick={onReset}
            className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full border border-[var(--hairline)] bg-[var(--surface-1)] text-[var(--ink-secondary)] hover:bg-[var(--surface-3)] hover:text-[var(--ink-primary)] active:scale-[0.97]"
          >
            <RotateCcw size={16} strokeWidth={1.75} />
          </button>

          <button
            type="button"
            onClick={timerState.isRunning ? onPause : onStartOrResume}
            className="flex h-11 flex-1 items-center justify-center gap-2 rounded-full bg-[var(--accent)] text-sm font-semibold text-white transition-opacity hover:opacity-95 active:scale-[0.98]"
          >
            {timerState.isRunning ? (
              <>
                <Pause size={16} strokeWidth={2} />
                <span>Pause</span>
              </>
            ) : (
              <>
                <Play size={16} strokeWidth={2} />
                <span>{timerState.isPaused ? 'Resume' : 'Start'}</span>
              </>
            )}
          </button>

          {timerState.taskId > 0 && (
            <button
              type="button"
              aria-label="Complete"
              onClick={onComplete}
              className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full border border-[var(--hairline)] bg-[var(--green)]/15 text-[var(--green)] hover:bg-[var(--green)]/25 active:scale-[0.97]"
            >
              <Check size={17} strokeWidth={2} />
            </button>
          )}
        </div>
      </motion.div>
    </div>
  )
}
