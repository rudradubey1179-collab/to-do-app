import React, { useState } from 'react'
import { motion } from 'framer-motion'
import { KeyRound, RefreshCw, Smartphone, User, X } from 'lucide-react'
import { LocalProfile, PeerStatus, SPRING_SHEET } from '../types'

interface ProfileModalProps {
  profile: LocalProfile
  peerStatus: PeerStatus
  geminiApiKey: string
  onUpdateName: (name: string) => void
  onUpdateGeminiKey: (key: string) => void
  onRefreshCode: () => void
  onDisconnect: () => void
  onClose: () => void
}

export const ProfileModal: React.FC<ProfileModalProps> = ({
  profile,
  peerStatus,
  geminiApiKey,
  onUpdateName,
  onUpdateGeminiKey,
  onRefreshCode,
  onDisconnect,
  onClose
}) => {
  const [nameDraft, setNameDraft] = useState(profile.displayName)
  const [keyDraft, setKeyDraft] = useState(geminiApiKey)

  const initial = nameDraft.trim().charAt(0).toUpperCase()
  const ipSummary = peerStatus.localIps.slice(0, 2).join(' / ')
  const formattedCode =
    peerStatus.pairingCode.length === 6
      ? `${peerStatus.pairingCode.slice(0, 3)} ${peerStatus.pairingCode.slice(3)}`
      : peerStatus.pairingCode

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
        className="squircle flex w-full max-w-[440px] flex-col gap-4 rounded-[28px] border border-[var(--hairline)] bg-[var(--canvas)] p-6 shadow-2xl"
      >
        <div className="flex items-center justify-between">
          <h2 className="text-xl font-semibold tracking-tight text-[var(--ink-primary)]">Profile</h2>
          <button
            type="button"
            aria-label="Close"
            onClick={onClose}
            className="flex h-9 w-9 items-center justify-center rounded-full text-[var(--ink-secondary)] transition-colors hover:bg-[var(--surface-3)] hover:text-[var(--ink-primary)]"
          >
            <X size={18} strokeWidth={1.75} />
          </button>
        </div>

        {/* Identity Card (Outer 24px, Padding 16px -> Inner 12px/Circle) */}
        <div className="squircle flex flex-col gap-3.5 rounded-[24px] border border-[var(--hairline)] bg-[var(--surface-1)] p-4">
          <div className="flex items-center gap-3.5">
            <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full border border-[var(--hairline)] bg-[var(--accent-tint)]">
              {initial ? (
                <span className="text-lg font-semibold text-[var(--accent)]">{initial}</span>
              ) : (
                <User size={20} strokeWidth={1.75} className="text-[var(--accent)]" />
              )}
            </div>
            <div className="min-w-0 flex-1">
              <p className="truncate text-[15px] font-semibold text-[var(--ink-primary)]">
                {nameDraft.trim() || profile.deviceName}
              </p>
              <p className="truncate text-xs text-[var(--ink-secondary)]">{profile.deviceName}</p>
            </div>
          </div>

          <input
            type="text"
            value={nameDraft}
            onChange={(e) => {
              setNameDraft(e.target.value)
              onUpdateName(e.target.value)
            }}
            placeholder="Name"
            className="h-10 w-full rounded-[12px] border border-[var(--hairline)] bg-[var(--surface-2)] px-3.5 text-sm text-[var(--ink-primary)] placeholder:text-[var(--ink-tertiary)]"
          />
        </div>

        {/* Phone Connection Card */}
        <div className="squircle flex flex-col gap-3.5 rounded-[24px] border border-[var(--hairline)] bg-[var(--surface-1)] p-4">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2.5">
              <Smartphone size={17} strokeWidth={1.75} className="text-[var(--ink-secondary)]" />
              <span className="text-sm font-semibold text-[var(--ink-primary)]">Phone</span>
            </div>

            <div className="flex items-center gap-1.5 rounded-full border border-[var(--hairline)] bg-[var(--surface-2)] px-2.5 py-1">
              <span
                className={`h-2 w-2 rounded-full ${
                  peerStatus.connected
                    ? 'bg-[var(--green)]'
                    : peerStatus.listenError
                      ? 'bg-[#FF453A]'
                      : 'bg-[var(--ink-tertiary)]'
                }`}
              />
              <span className="text-xs font-medium text-[var(--ink-secondary)]">
                {peerStatus.connected
                  ? 'Connected'
                  : peerStatus.listenError
                    ? 'Port busy'
                    : 'Waiting'}
              </span>
            </div>
          </div>

          {peerStatus.connected ? (
            <div className="flex items-center justify-between rounded-[14px] border border-[var(--hairline)] bg-[var(--surface-2)] px-3.5 py-3">
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-semibold text-[var(--ink-primary)]">
                  {peerStatus.peerDisplayName || peerStatus.peerDeviceName}
                </p>
                {peerStatus.peerIp && (
                  <p className="text-xs text-[var(--ink-secondary)] tabular-nums">{peerStatus.peerIp}</p>
                )}
              </div>
              <button
                type="button"
                onClick={onDisconnect}
                className="rounded-full bg-[#FF453A]/15 px-3.5 py-1.5 text-xs font-semibold text-[#FF453A] transition-opacity hover:opacity-90 active:scale-[0.97]"
              >
                Disconnect
              </button>
            </div>
          ) : (
            <div className="flex flex-col gap-3 rounded-[14px] border border-[var(--hairline)] bg-[var(--surface-2)] p-4">
              <div className="flex items-center justify-between">
                <span className="text-3xl font-semibold tracking-[0.18em] text-[var(--ink-primary)] tabular-nums">
                  {formattedCode}
                </span>
                <button
                  type="button"
                  aria-label="New Code"
                  onClick={onRefreshCode}
                  className="flex h-9 w-9 items-center justify-center rounded-full border border-[var(--hairline)] bg-[var(--surface-1)] text-[var(--ink-secondary)] transition-colors hover:bg-[var(--surface-3)] hover:text-[var(--ink-primary)] active:scale-[0.95]"
                >
                  <RefreshCw size={14} strokeWidth={1.75} />
                </button>
              </div>

              {ipSummary && (
                <div className="flex items-center justify-between gap-3 border-t border-[var(--hairline)] pt-2.5 text-xs text-[var(--ink-secondary)] tabular-nums">
                  <span>Address</span>
                  <span className="truncate font-medium text-[var(--ink-primary)]">{ipSummary}</span>
                </div>
              )}
            </div>
          )}
        </div>

        {/* Optional Local AI Key */}
        <div className="squircle flex items-center gap-2.5 rounded-[20px] border border-[var(--hairline)] bg-[var(--surface-1)] px-3.5 py-2.5">
          <KeyRound size={15} strokeWidth={1.75} className="shrink-0 text-[var(--ink-secondary)]" />
          <input
            type="password"
            value={keyDraft}
            onChange={(e) => {
              setKeyDraft(e.target.value)
              onUpdateGeminiKey(e.target.value)
            }}
            placeholder="AI key"
            className="h-8 w-full bg-transparent text-sm text-[var(--ink-primary)] placeholder:text-[var(--ink-tertiary)] focus:outline-none"
          />
        </div>
      </motion.div>
    </div>
  )
}
