import React, { useMemo, useState } from 'react'
import { Check, Minus, Plus, Search, Star } from 'lucide-react'
import { MasteryNodeEntity, SkillTrack } from '../types'
import { SegmentedControl } from './SegmentedControl'

interface MasteryViewProps {
  nodes: MasteryNodeEntity[]
  onUpdateNode: (updated: MasteryNodeEntity) => void
  onAddCustomNode?: (title: string, subject: SkillTrack, isPriority: boolean) => void
  onScheduleReview: (node: MasteryNodeEntity) => void
}

type TrackFilter = 'ALL' | SkillTrack

function formatGradeLabel(gradeLevel: number): string {
  if (gradeLevel >= 11) return `Class ${gradeLevel}`
  if (gradeLevel === 1) return 'Core'
  return 'Advanced'
}

export const MasteryView: React.FC<MasteryViewProps> = ({
  nodes,
  onUpdateNode,
  onAddCustomNode,
  onScheduleReview
}) => {
  const [trackFilter, setTrackFilter] = useState<TrackFilter>('ALL')
  const [search, setSearch] = useState('')
  const [selectedId, setSelectedId] = useState<number>(() => nodes[0]?.id ?? 1)
  const [showAddInput, setShowAddInput] = useState(false)
  const [customTitle, setCustomTitle] = useState('')

  const filteredNodes = useMemo(() => {
    const q = search.trim().toLowerCase()
    return nodes.filter((n) => {
      if (trackFilter !== 'ALL' && n.subject !== trackFilter) return false
      if (q && !n.title.toLowerCase().includes(q) && !n.notesText.toLowerCase().includes(q)) return false
      return true
    })
  }, [nodes, trackFilter, search])

  const selectedNode = useMemo(
    () => nodes.find((n) => n.id === selectedId) || filteredNodes[0] || null,
    [nodes, selectedId, filteredNodes]
  )

  const overallStats = useMemo(() => {
    const scope = trackFilter === 'ALL' ? nodes : nodes.filter((n) => n.subject === trackFilter)
    const count = Math.max(1, scope.length)
    const completedMilestones = scope.reduce(
      (sum, n) =>
        sum +
        (n.lecturesDone ? 1 : 0) +
        (n.notesDone ? 1 : 0) +
        (n.dppDone ? 1 : 0) +
        (n.extraQuestionsDone ? 1 : 0),
      0
    )
    const masteredCount = scope.filter(
      (n) => n.lecturesDone && n.notesDone && n.dppDone && n.extraQuestionsDone
    ).length
    const totalSolved = scope.reduce(
      (sum, n) => sum + n.questionsSolved + n.mediumCount + n.hardCount,
      0
    )
    const effectivePts = scope.reduce(
      (sum, n) => sum + n.questionsSolved + n.mediumCount * 2 + n.hardCount * 3,
      0
    )
    const syllabusFrac = completedMilestones / (count * 4)
    const qCredit = scope.reduce(
      (sum, n) => sum + Math.min(45, n.questionsSolved + n.mediumCount + n.hardCount),
      0
    )
    const qFrac = Math.min(1, qCredit / (count * 30))
    const pct = Math.round((syllabusFrac * 0.65 + qFrac * 0.35) * 100)
    return { pct, masteredCount, total: scope.length, totalSolved, effectivePts }
  }, [nodes, trackFilter])

  const toggleMilestone = (
    node: MasteryNodeEntity,
    field: 'lecturesDone' | 'notesDone' | 'dppDone' | 'extraQuestionsDone'
  ) => {
    onUpdateNode({
      ...node,
      [field]: !node[field],
      lastPracticedTimestamp: Date.now()
    })
  }

  const adjustCount = (
    node: MasteryNodeEntity,
    field: 'questionsSolved' | 'mediumCount' | 'hardCount',
    delta: number
  ) => {
    onUpdateNode({
      ...node,
      [field]: Math.max(0, node[field] + delta),
      lastPracticedTimestamp: Date.now()
    })
  }

  const adjustBug = (
    node: MasteryNodeEntity,
    field: 'bugTle' | 'bugEdgeCase' | 'bugPointer' | 'bugLogic',
    delta: number
  ) => {
    onUpdateNode({
      ...node,
      [field]: Math.max(0, node[field] + delta),
      lastPracticedTimestamp: Date.now()
    })
  }

  const handleAddChapter = (e: React.FormEvent) => {
    e.preventDefault()
    const clean = customTitle.trim()
    if (!clean || !onAddCustomNode) return
    const targetTrack: SkillTrack = trackFilter === 'ALL' ? 'PHYSICS' : trackFilter
    onAddCustomNode(clean, targetTrack, true)
    setCustomTitle('')
    setShowAddInput(false)
  }

  return (
    <div className="mx-auto flex w-full max-w-[1160px] flex-col gap-5 px-6 py-6">
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-[28px] font-semibold leading-[1.15] tracking-[-0.025em] text-[var(--ink-primary)]">
            Mastery
          </h1>
          <p className="mt-1 text-sm text-[var(--ink-secondary)] tabular-nums">
            {overallStats.pct}% · {overallStats.masteredCount}/{overallStats.total} · {overallStats.totalSolved} solved · {overallStats.effectivePts} pts
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <SegmentedControl
            layoutId="mastery-track-pill"
            compact
            value={trackFilter}
            onChange={setTrackFilter}
            options={[
              { value: 'ALL', label: 'All' },
              { value: 'PHYSICS', label: 'Physics' },
              { value: 'CHEMISTRY', label: 'Chemistry' },
              { value: 'MATHEMATICS', label: 'Math' }
            ]}
          />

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
              className="h-9 w-44 rounded-full border border-[var(--hairline)] bg-[var(--surface-1)] pl-8 pr-3 text-[13px] text-[var(--ink-primary)] placeholder:text-[var(--ink-tertiary)]"
            />
          </div>

          {onAddCustomNode && (
            <button
              type="button"
              onClick={() => setShowAddInput((s) => !s)}
              className="flex h-9 items-center gap-1 rounded-full bg-[var(--accent)] px-3.5 text-xs font-semibold text-white transition-opacity hover:opacity-90 active:scale-[0.97]"
            >
              <Plus size={14} strokeWidth={2} />
              <span>Chapter</span>
            </button>
          )}
        </div>
      </div>

      {showAddInput && onAddCustomNode && (
        <form
          onSubmit={handleAddChapter}
          className="squircle flex items-center gap-2.5 rounded-[20px] border border-[var(--hairline)] bg-[var(--surface-1)] p-3"
        >
          <input
            type="text"
            autoFocus
            value={customTitle}
            onChange={(e) => setCustomTitle(e.target.value)}
            placeholder="Chapter title"
            className="h-9 flex-1 rounded-[12px] border border-[var(--hairline)] bg-[var(--surface-2)] px-3.5 text-sm text-[var(--ink-primary)] placeholder:text-[var(--ink-tertiary)]"
          />
          <button
            type="submit"
            disabled={!customTitle.trim()}
            className="h-9 rounded-full bg-[var(--accent)] px-4 text-xs font-semibold text-white disabled:opacity-40 active:scale-[0.97]"
          >
            Add
          </button>
        </form>
      )}

      {/* 2-Pane Split Workstation */}
      <div className="grid grid-cols-1 gap-5 lg:grid-cols-12">
        {/* Left Chapter List */}
        <div className="squircle max-h-[calc(100vh-210px)] overflow-y-auto rounded-[24px] border border-[var(--hairline)] bg-[var(--surface-1)] p-2 lg:col-span-7">
          {filteredNodes.length === 0 ? (
            <div className="py-14 text-center text-sm text-[var(--ink-secondary)]">No chapters</div>
          ) : (
            <div className="flex flex-col">
              {filteredNodes.map((node, idx) => {
                const selected = selectedNode?.id === node.id
                const doneMilestones =
                  (node.lecturesDone ? 1 : 0) +
                  (node.notesDone ? 1 : 0) +
                  (node.dppDone ? 1 : 0) +
                  (node.extraQuestionsDone ? 1 : 0)
                const solved = node.questionsSolved + node.mediumCount + node.hardCount

                return (
                  <div key={`${node.subject}-${node.id}-${node.title}`}>
                    <button
                      type="button"
                      onClick={() => setSelectedId(node.id)}
                      className={`flex w-full items-center justify-between gap-3 rounded-[16px] px-3.5 py-3 text-left transition-colors duration-150 ${
                        selected
                          ? 'bg-[var(--accent-tint)]'
                          : 'hover:bg-[var(--surface-2)]'
                      }`}
                    >
                      <div className="min-w-0 flex-1">
                        <div className="flex items-center gap-2">
                          {node.isOngoing && (
                            <span className="h-2 w-2 shrink-0 rounded-full bg-[var(--green)]" />
                          )}
                          <span className="truncate text-[14px] font-medium text-[var(--ink-primary)]">
                            {node.title}
                          </span>
                          {node.isPriority && (
                            <Star size={12} strokeWidth={1.75} className="shrink-0 text-[var(--amber)]" fill="currentColor" />
                          )}
                        </div>
                        <div className="mt-1 flex items-center gap-2.5 text-xs text-[var(--ink-secondary)] tabular-nums">
                          <span>{node.subject}</span>
                          <span>{formatGradeLabel(node.gradeLevel)}</span>
                          <span>{solved} solved</span>
                        </div>
                      </div>

                      <div className="flex shrink-0 items-center gap-1.5">
                        {[node.lecturesDone, node.notesDone, node.dppDone, node.extraQuestionsDone].map(
                          (done, dotIdx) => (
                            <span
                              key={dotIdx}
                              className={`h-2 w-2 rounded-full ${
                                done ? 'bg-[var(--accent)]' : 'bg-[var(--surface-3)]'
                              }`}
                            />
                          )
                        )}
                        <span className="ml-1.5 text-xs font-medium text-[var(--ink-secondary)] tabular-nums">
                          {doneMilestones}/4
                        </span>
                      </div>
                    </button>

                    {idx < filteredNodes.length - 1 && (
                      <div className="mx-4 h-px bg-[var(--hairline)]" />
                    )}
                  </div>
                )
              })}
            </div>
          )}
        </div>

        {/* Right Sticky Inspector */}
        <div className="lg:col-span-5">
          {selectedNode && (
            <div className="squircle sticky top-4 flex flex-col gap-5 rounded-[24px] border border-[var(--hairline)] bg-[var(--surface-1)] p-5">
              <div className="flex items-start justify-between gap-3">
                <div className="min-w-0 flex-1">
                  <span className="text-xs font-medium text-[var(--accent)]">
                    {selectedNode.subject} · {formatGradeLabel(selectedNode.gradeLevel)}
                  </span>
                  <h2 className="mt-1 text-lg font-semibold leading-snug text-[var(--ink-primary)]">
                    {selectedNode.title}
                  </h2>
                </div>

                <div className="flex shrink-0 items-center gap-1.5">
                  <button
                    type="button"
                    aria-label="Priority"
                    onClick={() =>
                      onUpdateNode({
                        ...selectedNode,
                        isPriority: !selectedNode.isPriority,
                        lastPracticedTimestamp: Date.now()
                      })
                    }
                    className={`flex h-8 w-8 items-center justify-center rounded-full border border-[var(--hairline)] transition-colors ${
                      selectedNode.isPriority
                        ? 'bg-[var(--amber)]/15 text-[var(--amber)]'
                        : 'bg-[var(--surface-2)] text-[var(--ink-tertiary)] hover:text-[var(--ink-primary)]'
                    }`}
                  >
                    <Star
                      size={14}
                      strokeWidth={1.75}
                      fill={selectedNode.isPriority ? 'currentColor' : 'none'}
                    />
                  </button>

                  <button
                    type="button"
                    onClick={() =>
                      onUpdateNode({
                        ...selectedNode,
                        isOngoing: !selectedNode.isOngoing,
                        lastPracticedTimestamp: Date.now()
                      })
                    }
                    className={`rounded-full border px-3 py-1.5 text-xs font-medium transition-colors active:scale-[0.97] ${
                      selectedNode.isOngoing
                        ? 'border-transparent bg-[var(--green)]/15 text-[var(--green)]'
                        : 'border-[var(--hairline)] bg-[var(--surface-2)] text-[var(--ink-secondary)] hover:text-[var(--ink-primary)]'
                    }`}
                  >
                    {selectedNode.isOngoing ? 'Active' : 'Set Active'}
                  </button>

                  <button
                    type="button"
                    onClick={() => onScheduleReview(selectedNode)}
                    className="rounded-full bg-[var(--accent-tint)] px-3.5 py-1.5 text-xs font-semibold text-[var(--accent)] transition-opacity hover:opacity-90 active:scale-[0.97]"
                  >
                    Schedule
                  </button>
                </div>
              </div>

              {/* 4 Checkpoints */}
              <div className="grid grid-cols-2 gap-2">
                {(
                  [
                    ['lecturesDone', 'Theory'],
                    ['notesDone', 'Notes'],
                    ['dppDone', 'Practice'],
                    ['extraQuestionsDone', 'PYQs']
                  ] as const
                ).map(([key, label]) => {
                  const active = selectedNode[key]
                  return (
                    <button
                      key={key}
                      type="button"
                      onClick={() => toggleMilestone(selectedNode, key)}
                      className={`flex items-center justify-between rounded-[14px] border px-3.5 py-2.5 text-sm font-medium transition-colors active:scale-[0.97] ${
                        active
                          ? 'border-[var(--accent)] bg-[var(--accent-tint)] text-[var(--accent)]'
                          : 'border-[var(--hairline)] bg-[var(--surface-2)] text-[var(--ink-primary)] hover:bg-[var(--surface-3)]'
                      }`}
                    >
                      <span>{label}</span>
                      <span
                        className={`flex h-5 w-5 items-center justify-center rounded-full border ${
                          active
                            ? 'border-[var(--accent)] bg-[var(--accent)] text-white'
                            : 'border-[var(--hairline-active)]'
                        }`}
                      >
                        {active && <Check size={12} strokeWidth={2.5} />}
                      </span>
                    </button>
                  )
                })}
              </div>

              {/* Problem Counters */}
              <div className="flex flex-col gap-2 rounded-[16px] bg-[var(--surface-2)] p-3">
                {(
                  [
                    ['questionsSolved', 'Standard'],
                    ['mediumCount', 'Applied'],
                    ['hardCount', 'Advanced']
                  ] as const
                ).map(([field, label]) => (
                  <div key={field} className="flex items-center justify-between py-1">
                    <span className="text-xs font-medium text-[var(--ink-secondary)]">{label}</span>
                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        aria-label={`Decrease ${label}`}
                        onClick={() => adjustCount(selectedNode, field, -1)}
                        className="flex h-7 w-7 items-center justify-center rounded-[8px] border border-[var(--hairline)] bg-[var(--surface-1)] text-[var(--ink-secondary)] hover:text-[var(--ink-primary)] active:scale-[0.95]"
                      >
                        <Minus size={12} strokeWidth={2} />
                      </button>
                      <span className="w-10 text-center text-sm font-semibold text-[var(--ink-primary)] tabular-nums">
                        {selectedNode[field]}
                      </span>
                      <button
                        type="button"
                        aria-label={`Increase ${label}`}
                        onClick={() => adjustCount(selectedNode, field, 1)}
                        className="flex h-7 w-7 items-center justify-center rounded-[8px] border border-[var(--hairline)] bg-[var(--surface-1)] text-[var(--ink-secondary)] hover:text-[var(--ink-primary)] active:scale-[0.95]"
                      >
                        <Plus size={12} strokeWidth={2} />
                      </button>
                      <button
                        type="button"
                        onClick={() => adjustCount(selectedNode, field, 5)}
                        className="rounded-[8px] bg-[var(--accent-tint)] px-2 py-1 text-xs font-semibold text-[var(--accent)] tabular-nums active:scale-[0.95]"
                      >
                        +5
                      </button>
                    </div>
                  </div>
                ))}
              </div>

              {/* Error Typology */}
              <div className="grid grid-cols-2 gap-2">
                {(
                  [
                    ['bugTle', 'Concept'],
                    ['bugEdgeCase', 'Formula'],
                    ['bugPointer', 'Calculation'],
                    ['bugLogic', 'Misread']
                  ] as const
                ).map(([field, label]) => (
                  <div
                    key={field}
                    className="flex items-center justify-between rounded-[12px] border border-[var(--hairline)] bg-[var(--surface-2)] px-3 py-2"
                  >
                    <span className="text-xs text-[var(--ink-secondary)]">{label}</span>
                    <div className="flex items-center gap-1">
                      <button
                        type="button"
                        aria-label={`Decrease ${label}`}
                        onClick={() => adjustBug(selectedNode, field, -1)}
                        className="flex h-6 w-6 items-center justify-center rounded-[6px] text-[var(--ink-tertiary)] hover:bg-[var(--surface-3)] hover:text-[var(--ink-primary)]"
                      >
                        <Minus size={11} strokeWidth={2} />
                      </button>
                      <button
                        type="button"
                        onClick={() => adjustBug(selectedNode, field, 1)}
                        className="rounded-[8px] bg-[var(--surface-1)] px-2 py-0.5 text-xs font-semibold text-[var(--ink-primary)] tabular-nums hover:bg-[var(--surface-3)]"
                      >
                        {selectedNode[field]}
                      </button>
                    </div>
                  </div>
                ))}
              </div>

              {/* Notes */}
              <textarea
                value={selectedNode.notesText}
                onChange={(e) =>
                  onUpdateNode({
                    ...selectedNode,
                    notesText: e.target.value,
                    lastPracticedTimestamp: Date.now()
                  })
                }
                placeholder="Notes"
                rows={4}
                className="w-full resize-none rounded-[14px] border border-[var(--hairline)] bg-[var(--surface-2)] p-3 text-sm text-[var(--ink-primary)] placeholder:text-[var(--ink-tertiary)]"
              />
            </div>
          )}
        </div>
      </div>
    </div>
  )
}
