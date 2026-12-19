package com.example.data.sync

import androidx.compose.runtime.Immutable

/**
 * Local user profile stored on-device and shared with paired peer.
 */
@Immutable
data class LocalProfile(
  val displayName: String = "",
  val deviceId: String = "",
  val deviceName: String = "Android Phone"
) {
  val avatarInitial: String
    get() = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "T"
}

/**
 * Discovered Todoery desktop peer on the same Wi-Fi LAN.
 */
@Immutable
data class DiscoveredPeer(
  val deviceId: String,
  val deviceName: String,
  val displayName: String,
  val ip: String,
  val port: Int,
  val udpPort: Int = 42871,
  val lastSeenMs: Long = System.currentTimeMillis()
)

/**
 * Encrypted or secure device pairing payload rendered in Windows QR / Code modal.
 */
@Immutable
data class DevicePairingPayload(
  val serverIp: String,
  val port: Int,
  val pairingToken: String,
  val deviceName: String,
  val protocolVersion: Int = 2,
  val timestamp: Long = System.currentTimeMillis()
)

/**
 * Peer-to-peer synchronization delta packet representing an incremental mutation.
 */
@Immutable
data class SyncDelta(
  val deltaId: String,
  val entityType: String,
  val entityId: Long,
  val operation: String,
  val fieldMapJson: String,
  val logicalTimestamp: Long,
  val originDeviceId: String
)

/**
 * Bidirectional Real-Time Remote Timer Command.
 */
@Immutable
data class RemoteTimerCommand(
  val action: Action,
  val taskId: Long = 0L,
  val taskTitle: String = "",
  val remainingSeconds: Int = 0,
  val totalSeconds: Int = 0,
  val rhythmName: String = "Flow",
  val chapterId: Long = 0L,
  val chapterTitle: String = "",
  val subjectName: String = "",
  val checkpointIndex: Int = -1,
  val checkpointLabel: String = "",
  val clientTimestamp: Long = System.currentTimeMillis()
) {
  enum class Action {
    START,
    PAUSE,
    RESUME,
    STOP,
    COMPLETE,
    ADJUST_MINUTES,
    STATE_UPDATE,
    HEARTBEAT,
    REQUEST_SYNC
  }
}

/**
 * Live pairing & connection state between desktop and mobile peers.
 */
sealed class SyncConnectionState {
  object Disconnected : SyncConnectionState()
  data class Discovering(val channel: String = "Wi-Fi") : SyncConnectionState()
  data class Listening(val host: String, val port: Int) : SyncConnectionState()
  data class Connected(
    val peerName: String,
    val peerDisplayName: String = "",
    val peerIp: String = "",
    val latencyMs: Long = 0L
  ) : SyncConnectionState()
  data class Error(val message: String) : SyncConnectionState()
}
