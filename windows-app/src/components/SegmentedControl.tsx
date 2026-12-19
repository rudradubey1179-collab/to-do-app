import React, { useState } from 'react'
import { motion } from 'framer-motion'
import { SPRING_CONTROL, SPRING_LIQUID } from '../types'

export interface SegmentedOption<T extends string> {
  value: T
  label: string
  icon?: React.ReactNode
}

interface SegmentedControlProps<T extends string> {
  options: SegmentedOption<T>[]
  value: T
  onChange: (val: T) => void
  layoutId: string
  compact?: boolean
  variant?: 'default' | 'liquid'
}

export function SegmentedControl<T extends string>({
  options,
  value,
  onChange,
  layoutId,
  compact = false,
  variant = 'default'
}: SegmentedControlProps<T>) {
  const [hoveredValue, setHoveredValue] = useState<T | null>(null)
  const isLiquid = variant === 'liquid'
  const springSpec = isLiquid ? SPRING_LIQUID : SPRING_CONTROL

  return (
    <div
      onMouseLeave={() => setHoveredValue(null)}
      className={
        isLiquid
          ? 'liquid-glass-track relative isolate inline-flex items-center overflow-hidden rounded-full p-1'
          : 'relative isolate inline-flex items-center overflow-hidden rounded-full border border-[var(--hairline)] bg-[var(--surface-2)] p-1'
      }
      role="tablist"
    >
      {options.map((opt) => {
        const active = opt.value === value
        const isHovered = hoveredValue === opt.value && !active
        return (
          <button
            key={opt.value}
            type="button"
            role="tab"
            aria-selected={active}
            onClick={() => onChange(opt.value)}
            onMouseEnter={() => setHoveredValue(opt.value)}
            className={`group relative flex items-center gap-1.5 rounded-full transition-colors duration-150 ${
              compact ? 'px-3 py-1.5 text-xs' : 'px-4 py-1.5 text-[13px]'
            } font-medium whitespace-nowrap ${
              active
                ? 'text-[var(--ink-primary)]'
                : 'text-[var(--ink-secondary)] hover:text-[var(--ink-primary)]'
            }`}
          >
            {isLiquid && isHovered && (
              <motion.span
                layoutId={`${layoutId}-hover`}
                transition={SPRING_LIQUID}
                className="pointer-events-none absolute inset-0 rounded-full bg-[var(--glass-hover-bg)]"
              />
            )}
            {active && (
              <motion.span
                layoutId={layoutId}
                transition={springSpec}
                className={
                  isLiquid
                    ? 'liquid-glass-pill pointer-events-none absolute inset-0 rounded-full'
                    : 'pointer-events-none absolute inset-0 rounded-full border border-[var(--hairline)] bg-[var(--surface-1)] shadow-sm'
                }
              />
            )}
            <motion.span
              whileTap={{ scale: 0.96 }}
              transition={springSpec}
              className="relative z-10 flex items-center gap-1.5"
            >
              {opt.icon && (
                <span
                  className={`inline-flex items-center justify-center transition-colors duration-150 ${
                    isLiquid && active ? 'text-[var(--accent)]' : ''
                  }`}
                >
                  {opt.icon}
                </span>
              )}
              <span className={active ? 'font-semibold' : 'font-medium'}>{opt.label}</span>
            </motion.span>
          </button>
        )
      })}
    </div>
  )
}
