import React, { useState } from 'react'
import { motion } from 'framer-motion'
import { Check, Loader2, Sparkles, X } from 'lucide-react'
import { generateWindowsAiPlan } from '../aiPlanner'
import { AiGeneratedTask, SPRING_SHEET } from '../types'

interface AiPlanModalProps {
  geminiApiKey: string
  todayDate: string
  onApplyTasks: (tasks: AiGeneratedTask[]) => void
  onOpenProfile: () => void
  onClose: () => void
}

export const AiPlanModal: React.FC<AiPlanModalProps> = ({
  geminiApiKey,
  todayDate,
  onApplyTasks,
  onOpenProfile,
  onClose
}) => {
  const [goal, setGoal] = useState('')
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState('')
  const [results, setResults] = useState<AiGeneratedTask[]>([])

  const handleGenerate = async (e: React.FormEvent) => {
    e.preventDefault()
    const clean = goal.trim()
    if (!clean || isLoading) return

    setError('')
    setIsLoading(true)
    const response = await generateWindowsAiPlan(geminiApiKey, clean, todayDate)
    setIsLoading(false)

    if (response.error) {
      setError(response.error)
      return
    }
    setResults(response.tasks)
  }

  const toggleItem = (idx: number) => {
    setResults((prev) =>
      prev.map((item, i) => (i === idx ? { ...item, isSelected: !item.isSelected } : item))
    )
  }

  const selectedCount = results.filter((t) => t.isSelected).length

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
        className="squircle flex max-h-[86vh] w-full max-w-[520px] flex-col gap-4 overflow-y-auto rounded-[28px] border border-[var(--hairline)] bg-[var(--canvas)] p-6 shadow-2xl"
      >
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Sparkles size={18} strokeWidth={1.75} className="text-[var(--accent)]" />
            <h2 className="text-xl font-semibold tracking-tight text-[var(--ink-primary)]">AI Plan</h2>
          </div>
          <button
            type="button"
            aria-label="Close"
            onClick={onClose}
            className="flex h-9 w-9 items-center justify-center rounded-full text-[var(--ink-secondary)] transition-colors hover:bg-[var(--surface-3)] hover:text-[var(--ink-primary)]"
          >
            <X size={18} strokeWidth={1.75} />
          </button>
        </div>

        <form onSubmit={handleGenerate} className="flex items-center gap-2">
          <input
            type="text"
            autoFocus
            value={goal}
            onChange={(e) => setGoal(e.target.value)}
            placeholder="Plan your day"
            className="h-11 flex-1 rounded-[14px] border border-[var(--hairline)] bg-[var(--surface-1)] px-4 text-sm text-[var(--ink-primary)] placeholder:text-[var(--ink-tertiary)]"
          />
          <button
            type="submit"
            disabled={!goal.trim() || isLoading}
            className="flex h-11 items-center gap-2 rounded-[14px] bg-[var(--accent)] px-4 text-sm font-semibold text-white transition-opacity disabled:opacity-40 active:scale-[0.97]"
          >
            {isLoading ? (
              <Loader2 size={15} strokeWidth={2} className="animate-spin" />
            ) : (
              <Sparkles size={15} strokeWidth={1.75} />
            )}
            <span>Generate</span>
          </button>
        </form>

        {error && (
          <div className="flex items-center justify-between rounded-[14px] border border-[#FF453A]/30 bg-[#FF453A]/10 px-3.5 py-2.5 text-xs text-[#FF453A]">
            <span>{error}</span>
            {error.toLowerCase().includes('profile') && (
              <button
                type="button"
                onClick={onOpenProfile}
                className="font-semibold underline"
              >
                Open Profile
              </button>
            )}
          </div>
        )}

        {results.length > 0 && (
          <>
            <div className="squircle flex flex-col divide-y divide-[var(--hairline)] overflow-hidden rounded-[22px] border border-[var(--hairline)] bg-[var(--surface-1)]">
              {results.map((item, idx) => (
                <button
                  key={`${item.title}-${idx}`}
                  type="button"
                  onClick={() => toggleItem(idx)}
                  className="flex items-start gap-3 px-4 py-3 text-left transition-colors hover:bg-[var(--surface-2)]"
                >
                  <span
                    className={`mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-full border transition-colors ${
                      item.isSelected
                        ? 'border-[var(--accent)] bg-[var(--accent)] text-white'
                        : 'border-[var(--hairline-strong)] bg-transparent'
                    }`}
                  >
                    {item.isSelected && <Check size={12} strokeWidth={2.5} />}
                  </span>
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center justify-between gap-2">
                      <span className="truncate text-sm font-medium text-[var(--ink-primary)]">
                        {item.title}
                      </span>
                      <span className="shrink-0 text-xs text-[var(--ink-secondary)] tabular-nums">
                        {item.estimatedMinutes}m
                      </span>
                    </div>
                    <div className="mt-1 flex items-center gap-2 text-[11px] text-[var(--ink-secondary)] tabular-nums">
                      <span>{item.targetDate}</span>
                      <span>•</span>
                      <span>{item.category}</span>
                      <span>•</span>
                      <span>{item.priority}</span>
                    </div>
                  </div>
                </button>
              ))}
            </div>

            <button
              type="button"
              disabled={selectedCount === 0}
              onClick={() => onApplyTasks(results.filter((t) => t.isSelected))}
              className="h-11 w-full rounded-full bg-[var(--accent)] text-sm font-semibold text-white transition-opacity disabled:opacity-40 active:scale-[0.98]"
            >
              Add Selected ({selectedCount})
            </button>
          </>
        )}
      </motion.div>
    </div>
  )
}
