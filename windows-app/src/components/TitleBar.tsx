import React from 'react'
import {
  CalendarDays,
  CheckCircle2,
  Copy,
  Layers,
  Minus,
  Moon,
  PieChart,
  Square,
  Sun,
  Timer,
  User,
  X
} from 'lucide-react'
import { NavTabId, PeerStatus, TimerState } from '../types'
import { SegmentedControl } from './SegmentedControl'

interface TitleBarProps {
  activeTab: NavTabId
  onTabChange: (tab: NavTabId) => void
  theme: 'dark' | 'light'
  onToggleTheme: () => void
  displayName: string
  peerStatus: PeerStatus
  timerState: TimerState
  isMaximized: boolean
  onOpenFocus: () => void
  onOpenProfile: () => void
}

export const TitleBar: React.FC<TitleBarProps> = ({
  activeTab,
  onTabChange,
  theme,
  onToggleTheme,
  displayName,
  peerStatus,
  timerState,
  isMaximized,
  onOpenFocus,
  onOpenProfile
}) => {
  const navOptions = [
    { value: 'today' as NavTabId, label: 'Today', icon: <CheckCircle2 size={14} strokeWidth={1.75} /> },
    { value: 'schedule' as NavTabId, label: 'Schedule', icon: <CalendarDays size={14} strokeWidth={1.75} /> },
    { value: 'mastery' as NavTabId, label: 'Mastery', icon: <Layers size={14} strokeWidth={1.75} /> },
    { value: 'insights' as NavTabId, label: 'Insights', icon: <PieChart size={14} strokeWidth={1.75} /> }
  ]

  const mins = Math.floor(timerState.remainingSeconds / 60)
  const secs = timerState.remainingSeconds % 60
  const timerFormatted = `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`
  const isTimerLive = timerState.isRunning || timerState.isPaused
  const initial = displayName.trim().charAt(0).toUpperCase()

  return (
    <header className="app-drag liquid-header-glass relative z-30 flex h-14 w-full shrink-0 items-center justify-between border-b border-[var(--hairline)] px-4">
      {/* Left Brand Identity */}
      <div className="app-no-drag flex items-center gap-2.5 min-w-[140px]">
        <span className="h-2.5 w-2.5 rounded-full bg-[var(--accent)]" />
        <span className="text-[15px] font-semibold tracking-tight text-[var(--ink-primary)]">
          Todoery
        </span>
      </div>

      {/* Center Segmented Navigation */}
      <div className="app-no-drag flex items-center justify-center">
        <SegmentedControl
          layoutId="top-nav-pill"
          variant="liquid"
          options={navOptions}
          value={activeTab}
          onChange={onTabChange}
        />
      </div>

      {/* Right Utilities + Native Window Controls */}
      <div className="app-no-drag flex items-center gap-2">
        <button
          type="button"
          onClick={onOpenFocus}
          aria-label="Focus Timer"
          className={`flex h-9 items-center gap-1.5 rounded-full border px-3 text-xs font-medium tabular-nums transition-colors duration-150 active:scale-[0.97] ${
            isTimerLive
              ? 'border-transparent bg-[var(--accent-tint)] text-[var(--accent)]'
              : 'border-[var(--hairline)] bg-[var(--surface-1)] text-[var(--ink-secondary)] hover:text-[var(--ink-primary)]'
          }`}
        >
          <Timer size={14} strokeWidth={1.75} />
          <span>{isTimerLive ? timerFormatted : 'Focus'}</span>
        </button>

        <button
          type="button"
          onClick={onToggleTheme}
          aria-label="Theme"
          className="flex h-9 w-9 items-center justify-center rounded-full border border-[var(--hairline)] bg-[var(--surface-1)] text-[var(--ink-secondary)] transition-colors duration-150 hover:bg-[var(--surface-3)] hover:text-[var(--ink-primary)] active:scale-[0.97]"
        >
          {theme === 'dark' ? <Sun size={15} strokeWidth={1.75} /> : <Moon size={15} strokeWidth={1.75} />}
        </button>

        <button
          type="button"
          onClick={onOpenProfile}
          aria-label="Profile"
          className="relative flex h-9 w-9 items-center justify-center rounded-full border border-[var(--hairline)] bg-[var(--surface-1)] text-[var(--ink-primary)] transition-colors duration-150 hover:bg-[var(--surface-3)] active:scale-[0.97]"
        >
          {initial ? (
            <span className="text-xs font-semibold text-[var(--accent)]">{initial}</span>
          ) : (
            <User size={15} strokeWidth={1.75} />
          )}
          {peerStatus.connected && (
            <span className="absolute -right-0.5 -top-0.5 h-2.5 w-2.5 rounded-full border-2 border-[var(--canvas)] bg-[var(--green)]" />
          )}
        </button>

        <div className="ml-1 flex items-center gap-1 border-l border-[var(--hairline)] pl-2">
          <button
            type="button"
            aria-label="Minimize"
            onClick={() => window.todoery?.windowControls.minimize()}
            className="flex h-8 w-8 items-center justify-center rounded-[10px] text-[var(--ink-secondary)] transition-colors duration-150 hover:bg-[var(--surface-3)] hover:text-[var(--ink-primary)] active:scale-[0.97]"
          >
            <Minus size={14} strokeWidth={1.75} />
          </button>
          <button
            type="button"
            aria-label="Maximize"
            onClick={() => window.todoery?.windowControls.maximizeToggle()}
            className="flex h-8 w-8 items-center justify-center rounded-[10px] text-[var(--ink-secondary)] transition-colors duration-150 hover:bg-[var(--surface-3)] hover:text-[var(--ink-primary)] active:scale-[0.97]"
          >
            {isMaximized ? <Copy size={12} strokeWidth={1.75} /> : <Square size={12} strokeWidth={1.75} />}
          </button>
          <button
            type="button"
            aria-label="Close"
            onClick={() => window.todoery?.windowControls.close()}
            className="flex h-8 w-8 items-center justify-center rounded-[10px] text-[var(--ink-secondary)] transition-colors duration-150 hover:bg-[#FF453A] hover:text-white active:scale-[0.97]"
          >
            <X size={14} strokeWidth={1.75} />
          </button>
        </div>
      </div>
    </header>
  )
}
