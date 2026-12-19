package com.example.data.sync

import android.content.Context
import android.net.wifi.WifiManager
import android.os.Build
import android.util.Log
import com.example.data.database.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Todoery Local Peer-to-Peer Wi-Fi Pairing & Live Data Engine.
 *
 * Implements:
 * 1. Automatic same-Wi-Fi UDP discovery (Port 42871).
 * 2. 6-digit pairing code handshake over TCP (Port 42872).
 * 3. Bidirectional Room <-> Windows snapshot & delta transfer.
 * 4. Real-time Focus Timer mirroring & user Profile updates.
 */
class AuraSyncEngine private constructor() {

  companion object {
    private const val TAG = "AuraSyncEngine"
    const val DISCOVERY_PORT = 42871
    const val TCP_SYNC_PORT = 42872
    private const val BEACON_TYPE = "TODOERY_PEER_BEACON"
    private const val LEGACY_UDP_MAGIC = "AURA_PEER_DISCOVERY_V1"
    private const val PREFS_NAME = "todoery_profile_prefs"
    private const val KEY_DISPLAY_NAME = "display_name"
    private const val KEY_DEVICE_ID = "device_id"
    private const val KEY_LAST_HOST_IP = "last_host_ip"
    private const val MAX_PACKET_CHARS = 10 * 1024 * 1024
    private const val MAX_HANDSHAKE_CHARS = 4096
    private const val MAX_AUTH_FAILURES = 5
    private const val AUTH_LOCKOUT_MS = 15_000L
    private val IPV4_RE = Regex("^(?:\\d{1,3}\\.){3}\\d{1,3}$")

    @Volatile
    private var INSTANCE: AuraSyncEngine? = null

    fun getInstance(): AuraSyncEngine {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: AuraSyncEngine().also { INSTANCE = it }
      }
    }
  }

  var deviceId: String = UUID.randomUUID().toString().take(8)
    private set

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val packetMutex = Mutex()
  private val secureRandom = SecureRandom()
  private val authFailures = AtomicInteger(0)
  @Volatile
  private var authLockoutUntilMs: Long = 0L

  private var serverJob: Job? = null
  private var clientJob: Job? = null
  private var udpBroadcastJob: Job? = null
  private var udpListenerJob: Job? = null
  private var debouncePushJob: Job? = null

  private var appContext: Context? = null
  private var database: AppDatabase? = null

  @Volatile
  private var hostServerSocket: ServerSocket? = null
  @Volatile
  private var activeSocket: Socket? = null
  @Volatile
  private var activeWriter: BufferedWriter? = null
  private val writeLock = Any()
  private val connectionGeneration = AtomicLong(0L)
  private val peerAlternateIps = ConcurrentHashMap<String, List<String>>()
  @Volatile
  private var isApplyingRemoteSnapshot = false

  private val _connectionState = MutableStateFlow<SyncConnectionState>(SyncConnectionState.Disconnected)
  val connectionState: StateFlow<SyncConnectionState> = _connectionState.asStateFlow()

  private val _localProfile = MutableStateFlow(
    LocalProfile(
      displayName = "",
      deviceId = deviceId,
      deviceName = buildAndroidDeviceName()
    )
  )
  val localProfile: StateFlow<LocalProfile> = _localProfile.asStateFlow()

  private val _discoveredPeers = MutableStateFlow<List<DiscoveredPeer>>(emptyList())
  val discoveredPeers: StateFlow<List<DiscoveredPeer>> = _discoveredPeers.asStateFlow()

  private val _lastHostIp = MutableStateFlow("")
  val lastHostIp: StateFlow<String> = _lastHostIp.asStateFlow()

  private val _remoteTimerEvents = MutableSharedFlow<RemoteTimerCommand>(extraBufferCapacity = 64)
  val remoteTimerEvents: SharedFlow<RemoteTimerCommand> = _remoteTimerEvents.asSharedFlow()

  private val _incomingDeltas = MutableSharedFlow<SyncDelta>(extraBufferCapacity = 128)
  val incomingDeltas: SharedFlow<SyncDelta> = _incomingDeltas.asSharedFlow()

  private val _pairingPayload = MutableStateFlow<DevicePairingPayload?>(null)
  val pairingPayload: StateFlow<DevicePairingPayload?> = _pairingPayload.asStateFlow()

  fun initialize(context: Context, db: AppDatabase) {
    val ctx = context.applicationContext
    if (appContext == null) {
      appContext = ctx
      val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      val savedId = prefs.getString(KEY_DEVICE_ID, null)?.takeIf { it.isNotBlank() }
        ?: UUID.randomUUID().toString().take(8).also {
          prefs.edit().putString(KEY_DEVICE_ID, it).apply()
        }
      deviceId = savedId
      val savedName = prefs.getString(KEY_DISPLAY_NAME, "") ?: ""
      val savedHostIp = prefs.getString(KEY_LAST_HOST_IP, "") ?: ""
      _lastHostIp.value = savedHostIp
      _localProfile.value = LocalProfile(
        displayName = savedName,
        deviceId = savedId,
        deviceName = buildAndroidDeviceName()
      )
    }
    if (database == null) {
      database = db
      SyncDatabaseBridge.attachTimerObserver(ctx, this, scope)
    }
  }

  fun updateDisplayName(name: String) {
    val trimmed = name.take(40)
    val updated = _localProfile.value.copy(displayName = trimmed)
    _localProfile.value = updated
    appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      ?.edit()
      ?.putString(KEY_DISPLAY_NAME, trimmed)
      ?.apply()

    if (_connectionState.value is SyncConnectionState.Connected) {
      scope.launch {
        val msg = JSONObject().apply {
          put("type", "PROFILE_UPDATE")
          put("displayName", trimmed)
          put("deviceName", updated.deviceName)
          put("deviceId", updated.deviceId)
        }
        sendRaw(msg.toString())
      }
    }
  }

  fun getLocalWifiIpAddress(): String {
    return runCatching {
      val interfaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching "127.0.0.1"
      var fallbackIp: String? = null
      for (iface in interfaces) {
        if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
        val nameLower = iface.name.lowercase()
        val isWifiOrEth = nameLower.contains("wlan") || nameLower.contains("eth") || nameLower.contains("en")
        for (addr in iface.inetAddresses) {
          if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
            val host = addr.hostAddress ?: continue
            if (isWifiOrEth) return@runCatching host
            if (fallbackIp == null) fallbackIp = host
          }
        }
      }
      fallbackIp ?: "127.0.0.1"
    }.getOrDefault("127.0.0.1")
  }

  fun startDiscovery() {
    if (udpListenerJob?.isActive == true) return
    udpListenerJob = scope.launch {
      var socket: DatagramSocket? = null
      val multicastLock = runCatching {
        val wm = appContext?.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        wm?.createMulticastLock("todoery_wifi_discovery")?.apply {
          setReferenceCounted(false)
          acquire()
        }
      }.getOrNull()
      try {
        socket = DatagramSocket(null).apply {
          reuseAddress = true
          broadcast = true
          soTimeout = 2500
          bind(InetSocketAddress(DISCOVERY_PORT))
        }
        sendDiscoveryPing(socket)
        val buffer = ByteArray(4096)
        var pingTicks = 0
        while (isActive) {
          try {
            val packet = DatagramPacket(buffer, buffer.size)
            socket.receive(packet)
            val raw = String(packet.data, 0, packet.length, Charsets.UTF_8).trim()
            val senderIp = packet.address?.hostAddress ?: continue
            parseDiscoveryBeacon(raw, senderIp, packet.port)?.let { peer ->
              val now = System.currentTimeMillis()
              val updated = (_discoveredPeers.value
                .filter { it.ip != peer.ip && (now - it.lastSeenMs) < 12000L } + peer.copy(lastSeenMs = now))
                .sortedBy { it.deviceName }
              _discoveredPeers.value = updated
            }
          } catch (_: java.net.SocketTimeoutException) {
            pingTicks += 1
            if (pingTicks % 2 == 1) {
              sendDiscoveryPing(socket)
            }
            val now = System.currentTimeMillis()
            val pruned = _discoveredPeers.value.filter { (now - it.lastSeenMs) < 12000L }
            if (pruned.size != _discoveredPeers.value.size) {
              _discoveredPeers.value = pruned
            }
          }
        }
      } catch (e: Exception) {
        Log.w(TAG, "UDP discovery listener unavailable: ${e.message}")
      } finally {
        runCatching { socket?.close() }
        runCatching {
          if (multicastLock?.isHeld == true) multicastLock.release()
        }
      }
    }
  }

  private fun sendDiscoveryPing(socket: DatagramSocket) {
    runCatching {
      val ping = JSONObject().apply {
        put("type", "TODOERY_DISCOVER_PING")
        put("deviceId", deviceId)
      }.toString().toByteArray(Charsets.UTF_8)
      for (target in getBroadcastTargets()) {
        runCatching {
          socket.send(DatagramPacket(ping, ping.size, InetSocketAddress(target, DISCOVERY_PORT)))
        }
      }
    }
  }

  private fun getBroadcastTargets(): List<String> {
    val targets = LinkedHashSet<String>()
    val localIp = getLocalWifiIpAddress()
    val parts = localIp.split(".")
    if (parts.size == 4 && localIp != "127.0.0.1") {
      targets.add("${parts[0]}.${parts[1]}.${parts[2]}.255")
    }
    targets.add("255.255.255.255")
    return targets.toList()
  }

  fun stopDiscovery() {
    udpListenerJob?.cancel()
    udpListenerJob = null
  }

  private fun isValidIpv4(ip: String): Boolean {
    if (!IPV4_RE.matches(ip)) return false
    return ip.split(".").all { part ->
      val n = part.toIntOrNull()
      n != null && n in 0..255
    }
  }

  private fun constantTimeCodeEquals(provided: String, expected: String): Boolean {
    val a = provided.toByteArray(Charsets.UTF_8)
    val b = expected.toByteArray(Charsets.UTF_8)
    return a.size == b.size && MessageDigest.isEqual(a, b)
  }

  private fun readLineBounded(reader: BufferedReader, maxChars: Int = MAX_PACKET_CHARS): String? {
    val sb = StringBuilder()
    while (true) {
      val ch = reader.read()
      if (ch == -1) {
        return if (sb.isEmpty()) null else sb.toString()
      }
      if (ch == '\n'.code) {
        return sb.toString()
      }
      if (ch == '\r'.code) {
        continue
      }
      if (sb.length >= maxChars) {
        throw java.io.IOException("Incoming packet exceeded max size")
      }
      sb.append(ch.toChar())
    }
  }

  private fun parseDiscoveryBeacon(
    raw: String,
    fallbackIp: String,
    senderUdpPort: Int = DISCOVERY_PORT
  ): DiscoveredPeer? {
    if (raw.length > MAX_HANDSHAKE_CHARS) return null
    if (raw.startsWith("{")) {
      return runCatching {
        val obj = JSONObject(raw)
        if (obj.optString("type") != BEACON_TYPE) return null
        val peerId = obj.optString("deviceId", "").trim().take(64)
        if (peerId.isBlank() || peerId == deviceId) return null
        val safeFallback = fallbackIp.trim().takeIf { isValidIpv4(it) && it != "0.0.0.0" } ?: ""
        val advertisedRaw = obj.optString("ip", "").trim()
        val advertisedIp = advertisedRaw.takeIf { isValidIpv4(it) && it != "0.0.0.0" } ?: safeFallback
        if (advertisedIp.isBlank()) return null
        val allIpsArr = obj.optJSONArray("allIps")
        val allIps = mutableListOf<String>()
        allIps.add(advertisedIp)
        if (safeFallback.isNotBlank() && safeFallback !in allIps) allIps.add(safeFallback)
        if (allIpsArr != null) {
          val count = allIpsArr.length().coerceAtMost(12)
          for (i in 0 until count) {
            val cand = allIpsArr.optString(i, "").trim()
            if (isValidIpv4(cand) && cand != "0.0.0.0" && cand !in allIps) allIps.add(cand)
          }
        }
        peerAlternateIps[advertisedIp] = allIps
        if (safeFallback.isNotBlank()) peerAlternateIps[safeFallback] = allIps
        val port = obj.optInt("port", TCP_SYNC_PORT).takeIf { it in 1..65535 } ?: TCP_SYNC_PORT
        val udpPort = obj.optInt("udpPort", senderUdpPort).takeIf { it in 1..65535 } ?: senderUdpPort
        val deviceName = obj.optString("deviceName", "Windows PC").trim().take(60).ifBlank { "Windows PC" }
        val displayName = obj.optString("displayName", "").trim().take(60)
        DiscoveredPeer(
          deviceId = peerId,
          deviceName = deviceName,
          displayName = displayName,
          ip = advertisedIp,
          port = port,
          udpPort = udpPort
        )
      }.getOrNull()
    }
    if (raw.startsWith(LEGACY_UDP_MAGIC)) {
      val parts = raw.split("|")
      if (parts.size >= 4) {
        val candidateIp = parts[1].trim().takeIf { isValidIpv4(it) } ?: fallbackIp.takeIf { isValidIpv4(it) } ?: return null
        return DiscoveredPeer(
          deviceId = parts.getOrElse(4) { candidateIp }.trim().take(64),
          deviceName = parts[3].trim().take(60).ifBlank { "Windows PC" },
          displayName = "",
          ip = candidateIp,
          port = parts[2].toIntOrNull()?.takeIf { it in 1..65535 } ?: TCP_SYNC_PORT,
          udpPort = senderUdpPort
        )
      }
    }
    return null
  }

  /**
   * Pairs with a Windows host on the same Wi-Fi using its 6-digit pairing code.
   * Supports:
   * 1. Direct TCP connect (including alternate discovered adapter IPs)
   * 2. Stateful UDP reverse-knock pairing (bypasses Windows Defender Firewall inbound blocks)
   * 3. Fast /24 subnet probe fallback if IP was omitted or stale
   */
  fun connectWithPairingCode(
    hostIp: String,
    port: Int = TCP_SYNC_PORT,
    pairingCode: String
  ) {
    val trimmedInput = hostIp.trim()
    val colonIdx = trimmedInput.lastIndexOf(':')
    val parsedIp = if (colonIdx > 0 && trimmedInput.substring(colonIdx + 1).all { it.isDigit() }) {
      trimmedInput.substring(0, colonIdx).trim()
    } else {
      trimmedInput
    }
    val parsedPort = if (colonIdx > 0) {
      trimmedInput.substring(colonIdx + 1).toIntOrNull()?.takeIf { it in 1..65535 } ?: port
    } else {
      port
    }
    val cleanCode = pairingCode.replace(" ", "").trim()
    if (cleanCode.length != 6) {
      _connectionState.value = SyncConnectionState.Error("Enter 6-digit code")
      return
    }

    val gen = connectionGeneration.incrementAndGet()
    closeActiveConnectionOnly()
    _connectionState.value = SyncConnectionState.Discovering("Connecting")

    if (parsedIp.isNotBlank()) {
      appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        ?.edit()
        ?.putString(KEY_LAST_HOST_IP, parsedIp)
        ?.apply()
      _lastHostIp.value = parsedIp
    }

    clientJob = scope.launch {
      var connectedSocket: Socket? = null
      var connectedReader: BufferedReader? = null
      var connectedWriter: BufferedWriter? = null
      var connectedHostIp = parsedIp
      var peerName = "Windows PC"
      var peerDisplayName = ""
      var rejectedReason: String? = null

      try {
        val candidateIps = LinkedHashSet<String>()
        if (parsedIp.isNotBlank()) candidateIps.add(parsedIp)
        peerAlternateIps[parsedIp]?.forEach { if (it.isNotBlank()) candidateIps.add(it) }
        _discoveredPeers.value.forEach { p ->
          if (p.ip.isNotBlank()) candidateIps.add(p.ip)
          peerAlternateIps[p.ip]?.forEach { if (it.isNotBlank()) candidateIps.add(it) }
        }
        val savedLast = _lastHostIp.value.trim()
        if (savedLast.isNotBlank()) candidateIps.add(savedLast)

        // Phase 1: Direct TCP attempt to known/discovered IPs
        for (targetIp in candidateIps) {
          if (!isActive || connectionGeneration.get() != gen) return@launch
          val outcome = tryDirectTcpHandshake(targetIp, parsedPort, cleanCode)
          if (outcome.rejectedReason != null) {
            rejectedReason = outcome.rejectedReason
            break
          }
          if (outcome.socket != null) {
            connectedSocket = outcome.socket
            connectedReader = outcome.reader
            connectedWriter = outcome.writer
            connectedHostIp = targetIp
            peerName = outcome.peerName
            peerDisplayName = outcome.peerDisplayName
            break
          }
        }

        // Phase 2: UDP Reverse-Knock (bypasses Windows Firewall blocking inbound port 42872)
        if (connectedSocket == null && rejectedReason == null && isActive && connectionGeneration.get() == gen) {
          val reverseOutcome = tryUdpReverseKnockHandshake(candidateIps.toList(), cleanCode)
          if (reverseOutcome.rejectedReason != null) {
            rejectedReason = reverseOutcome.rejectedReason
          } else if (reverseOutcome.socket != null) {
            connectedSocket = reverseOutcome.socket
            connectedReader = reverseOutcome.reader
            connectedWriter = reverseOutcome.writer
            connectedHostIp = reverseOutcome.resolvedIp.ifBlank { parsedIp }
            peerName = reverseOutcome.peerName
            peerDisplayName = reverseOutcome.peerDisplayName
          }
        }

        // Phase 3: Fast local /24 subnet scan on port 42872 if still unreachable
        if (connectedSocket == null && rejectedReason == null && isActive && connectionGeneration.get() == gen) {
          val scannedHosts = scanSubnetForTcpPort(parsedPort, candidateIps)
          for (foundIp in scannedHosts) {
            if (!isActive || connectionGeneration.get() != gen) return@launch
            val outcome = tryDirectTcpHandshake(foundIp, parsedPort, cleanCode)
            if (outcome.rejectedReason != null) {
              rejectedReason = outcome.rejectedReason
              break
            }
            if (outcome.socket != null) {
              connectedSocket = outcome.socket
              connectedReader = outcome.reader
              connectedWriter = outcome.writer
              connectedHostIp = foundIp
              peerName = outcome.peerName
              peerDisplayName = outcome.peerDisplayName
              break
            }
          }
        }

        if (rejectedReason != null) {
          if (connectionGeneration.get() == gen) {
            _connectionState.value = SyncConnectionState.Error(rejectedReason)
          }
          return@launch
        }

        val finalSocket = connectedSocket
        val finalReader = connectedReader
        val finalWriter = connectedWriter
        if (finalSocket == null || finalReader == null || finalWriter == null) {
          if (connectionGeneration.get() == gen) {
            _connectionState.value = SyncConnectionState.Error("Check Wi-Fi / PC app")
          }
          return@launch
        }

        if (connectedHostIp.isNotBlank()) {
          appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(KEY_LAST_HOST_IP, connectedHostIp)
            ?.apply()
          _lastHostIp.value = connectedHostIp
        }

        activeSocket = finalSocket
        activeWriter = finalWriter
        _connectionState.value = SyncConnectionState.Connected(
          peerName = peerName,
          peerDisplayName = peerDisplayName,
          peerIp = connectedHostIp,
          latencyMs = 4L
        )

        // Immediately send full authoritative Phone snapshot to Windows
        pushSnapshotNow(isInitialSync = true, requestReply = true)

        // Stream incoming packets from Windows sequentially with bounded line reads
        while (isActive && connectionGeneration.get() == gen) {
          val line = readLineBounded(finalReader, MAX_PACKET_CHARS) ?: break
          processIncomingPacket(line)
        }
      } catch (e: Exception) {
        Log.e(TAG, "Connection error: ${e.message}")
        if (connectionGeneration.get() == gen && _connectionState.value !is SyncConnectionState.Error) {
          _connectionState.value = SyncConnectionState.Error("Could not reach PC")
        }
      } finally {
        runCatching { connectedSocket?.close() }
        if (connectionGeneration.get() == gen) {
          activeSocket = null
          activeWriter = null
          if (_connectionState.value is SyncConnectionState.Connected ||
            _connectionState.value is SyncConnectionState.Discovering
          ) {
            _connectionState.value = SyncConnectionState.Disconnected
          }
        }
      }
    }
  }

  private data class HandshakeOutcome(
    val socket: Socket? = null,
    val reader: BufferedReader? = null,
    val writer: BufferedWriter? = null,
    val peerName: String = "Windows PC",
    val peerDisplayName: String = "",
    val resolvedIp: String = "",
    val rejectedReason: String? = null
  )

  private fun tryDirectTcpHandshake(
    hostIp: String,
    port: Int,
    cleanCode: String
  ): HandshakeOutcome {
    var socket: Socket? = null
    return try {
      socket = Socket()
      socket.tcpNoDelay = true
      socket.keepAlive = true
      socket.connect(InetSocketAddress(hostIp, port), 2600)

      val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))
      val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
      val profile = _localProfile.value

      val hello = JSONObject().apply {
        put("type", "PAIR_HELLO")
        put("code", cleanCode)
        put("deviceId", profile.deviceId)
        put("deviceName", profile.deviceName)
        put("displayName", profile.displayName)
        put("protocol", 2)
      }
      synchronized(writeLock) {
        writer.write(hello.toString())
        writer.newLine()
        writer.flush()
      }

      socket.soTimeout = 4500
      val ackLine = readLineBounded(reader, MAX_HANDSHAKE_CHARS)
      if (ackLine == null) {
        runCatching { socket.close() }
        return HandshakeOutcome()
      }
      val ackObj = JSONObject(ackLine)
      val msgType = ackObj.optString("type")
      if (msgType == "PAIR_REJECT") {
        val reason = ackObj.optString("reason", "Invalid code")
        runCatching { socket.close() }
        return HandshakeOutcome(rejectedReason = reason)
      }
      if (msgType != "PAIR_ACK") {
        runCatching { socket.close() }
        return HandshakeOutcome()
      }
      socket.soTimeout = 0
      HandshakeOutcome(
        socket = socket,
        reader = reader,
        writer = writer,
        peerName = ackObj.optString("deviceName", "Windows PC"),
        peerDisplayName = ackObj.optString("displayName", ""),
        resolvedIp = hostIp
      )
    } catch (_: Exception) {
      runCatching { socket?.close() }
      HandshakeOutcome()
    }
  }

  private suspend fun tryUdpReverseKnockHandshake(
    candidateIps: List<String>,
    cleanCode: String
  ): HandshakeOutcome = coroutineScope {
    val phoneIp = getLocalWifiIpAddress()
    if (phoneIp == "127.0.0.1") return@coroutineScope HandshakeOutcome()

    var reverseServer: ServerSocket? = null
    var knockSocket: DatagramSocket? = null
    try {
      reverseServer = ServerSocket(0).apply {
        soTimeout = 4500
      }
      val reversePort = reverseServer.localPort
      knockSocket = DatagramSocket().apply {
        broadcast = true
        soTimeout = 400
      }

      val profile = _localProfile.value
      val knockJson = JSONObject().apply {
        put("type", "TODOERY_PAIR_KNOCK")
        put("code", cleanCode)
        put("phoneIp", phoneIp)
        put("reversePort", reversePort)
        put("deviceId", profile.deviceId)
        put("deviceName", profile.deviceName)
        put("displayName", profile.displayName)
      }.toString().toByteArray(Charsets.UTF_8)

      val targets = LinkedHashSet<InetSocketAddress>()
      for (peer in _discoveredPeers.value) {
        if (peer.ip.isNotBlank()) {
          targets.add(InetSocketAddress(peer.ip, peer.udpPort))
          targets.add(InetSocketAddress(peer.ip, DISCOVERY_PORT))
        }
      }
      for (ip in candidateIps) {
        if (ip.isNotBlank()) {
          targets.add(InetSocketAddress(ip, DISCOVERY_PORT))
        }
      }
      for (bcast in getBroadcastTargets()) {
        targets.add(InetSocketAddress(bcast, DISCOVERY_PORT))
      }

      // Launch UDP knock sender + reject listener in parallel with reverseServer.accept()
      var udpRejectReason: String? = null
      val knockJob = async(Dispatchers.IO) {
        val buf = ByteArray(1024)
        repeat(5) {
          for (addr in targets) {
            runCatching {
              knockSocket.send(DatagramPacket(knockJson, knockJson.size, addr))
            }
          }
          runCatching {
            val resp = DatagramPacket(buf, buf.size)
            knockSocket.receive(resp)
            val str = String(resp.data, 0, resp.length, Charsets.UTF_8).trim()
            val obj = JSONObject(str)
            if (obj.optString("type") == "TODOERY_PAIR_REJECT") {
              udpRejectReason = obj.optString("reason", "Invalid code")
              runCatching { reverseServer.close() }
              return@async
            }
          }
          delay(450)
        }
      }

      val accepted: Socket? = runCatching { reverseServer.accept() }.getOrNull()
      runCatching { knockSocket.close() }
      knockJob.cancel()

      if (udpRejectReason != null) {
        runCatching { accepted?.close() }
        return@coroutineScope HandshakeOutcome(rejectedReason = udpRejectReason)
      }
      if (accepted == null) {
        return@coroutineScope HandshakeOutcome()
      }

      accepted.tcpNoDelay = true
      accepted.keepAlive = true
      accepted.soTimeout = 4500
      val writer = BufferedWriter(OutputStreamWriter(accepted.getOutputStream(), Charsets.UTF_8))
      val reader = BufferedReader(InputStreamReader(accepted.getInputStream(), Charsets.UTF_8))
      val ackLine = readLineBounded(reader, MAX_HANDSHAKE_CHARS)
      if (ackLine == null) {
        runCatching { accepted.close() }
        return@coroutineScope HandshakeOutcome()
      }
      val ackObj = JSONObject(ackLine)
      val msgType = ackObj.optString("type")
      if (msgType == "PAIR_REJECT") {
        val reason = ackObj.optString("reason", "Invalid code")
        runCatching { accepted.close() }
        return@coroutineScope HandshakeOutcome(rejectedReason = reason)
      }
      if (msgType != "PAIR_ACK") {
        runCatching { accepted.close() }
        return@coroutineScope HandshakeOutcome()
      }
      accepted.soTimeout = 0
      val remoteIp = accepted.inetAddress?.hostAddress ?: ""
      HandshakeOutcome(
        socket = accepted,
        reader = reader,
        writer = writer,
        peerName = ackObj.optString("deviceName", "Windows PC"),
        peerDisplayName = ackObj.optString("displayName", ""),
        resolvedIp = remoteIp
      )
    } catch (_: Exception) {
      HandshakeOutcome()
    } finally {
      runCatching { reverseServer?.close() }
      runCatching { knockSocket?.close() }
    }
  }

  private suspend fun scanSubnetForTcpPort(
    port: Int,
    alreadyTried: Set<String>
  ): List<String> = coroutineScope {
    val localIp = getLocalWifiIpAddress()
    val parts = localIp.split(".")
    if (parts.size != 4 || localIp == "127.0.0.1") return@coroutineScope emptyList()
    val prefix = "${parts[0]}.${parts[1]}.${parts[2]}."
    val candidates = (1..254)
      .map { "$prefix$it" }
      .filter { it != localIp && it !in alreadyTried }

    val found = mutableListOf<String>()
    for (batch in candidates.chunked(32)) {
      val hits = batch.map { ip ->
        async(Dispatchers.IO) {
          val ok = runCatching {
            Socket().use { s ->
              s.connect(InetSocketAddress(ip, port), 260)
              true
            }
          }.getOrDefault(false)
          if (ok) ip else null
        }
      }.awaitAll().filterNotNull()
      found.addAll(hits)
      if (found.isNotEmpty()) break
    }
    found
  }

  /**
   * Starts desktop/host server mode (retained for widescreen/desktop shell compatibility).
   */
  fun startHostMode(localIp: String = getLocalWifiIpAddress(), deviceName: String = "Todoery Desktop") {
    closeActiveConnectionOnly()
    serverJob?.cancel()
    udpBroadcastJob?.cancel()
    runCatching { hostServerSocket?.close() }
    hostServerSocket = null
    authFailures.set(0)
    authLockoutUntilMs = 0L

    val code = (100000 + secureRandom.nextInt(900000)).toString()
    val payload = DevicePairingPayload(
      serverIp = localIp,
      port = TCP_SYNC_PORT,
      pairingToken = code,
      deviceName = deviceName
    )
    _pairingPayload.value = payload
    _connectionState.value = SyncConnectionState.Listening(localIp, TCP_SYNC_PORT)

    serverJob = scope.launch {
      runCatching {
        val serverSocket = ServerSocket(TCP_SYNC_PORT)
        hostServerSocket = serverSocket
        while (isActive) {
          val socket = serverSocket.accept()
          handleAcceptedHostPeer(socket, code)
        }
      }.onFailure { e ->
        if (isActive) {
          Log.e(TAG, "TCP Server error: ${e.message}")
          _connectionState.value = SyncConnectionState.Error(e.message ?: "Server error")
        }
      }.also {
        runCatching { hostServerSocket?.close() }
        hostServerSocket = null
      }
    }
  }

  private fun handleAcceptedHostPeer(socket: Socket, expectedCode: String) {
    scope.launch {
      var acceptedAsActive = false
      try {
        socket.tcpNoDelay = true
        socket.keepAlive = true
        socket.soTimeout = 5000
        val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
        val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8))

        val now = System.currentTimeMillis()
        if (now < authLockoutUntilMs) {
          synchronized(writeLock) {
            writer.write(JSONObject().put("type", "PAIR_REJECT").put("reason", "Too many attempts").toString())
            writer.newLine()
            writer.flush()
          }
          return@launch
        }

        val firstLine = readLineBounded(reader, MAX_HANDSHAKE_CHARS) ?: return@launch
        val hello = JSONObject(firstLine)
        // Enforce PAIR_HELLO unconditionally before authorizing any socket
        if (hello.optString("type") != "PAIR_HELLO") {
          synchronized(writeLock) {
            writer.write(JSONObject().put("type", "PAIR_REJECT").put("reason", "Handshake required").toString())
            writer.newLine()
            writer.flush()
          }
          return@launch
        }

        val code = hello.optString("code", "").trim()
        if (!constantTimeCodeEquals(code, expectedCode)) {
          val failures = authFailures.incrementAndGet()
          if (failures >= MAX_AUTH_FAILURES) {
            authFailures.set(0)
            authLockoutUntilMs = System.currentTimeMillis() + AUTH_LOCKOUT_MS
          }
          synchronized(writeLock) {
            writer.write(JSONObject().put("type", "PAIR_REJECT").put("reason", "Invalid code").toString())
            writer.newLine()
            writer.flush()
          }
          return@launch
        }

        authFailures.set(0)
        authLockoutUntilMs = 0L
        socket.soTimeout = 0

        val profile = _localProfile.value
        synchronized(writeLock) {
          writer.write(
            JSONObject().apply {
              put("type", "PAIR_ACK")
              put("deviceId", profile.deviceId)
              put("deviceName", profile.deviceName)
              put("displayName", profile.displayName)
              put("protocol", 2)
            }.toString()
          )
          writer.newLine()
          writer.flush()
        }

        // Replace any stale active socket cleanly
        runCatching { activeSocket?.close() }
        activeSocket = socket
        activeWriter = writer
        acceptedAsActive = true
        val peerAddress = socket.inetAddress?.hostAddress ?: ""
        _connectionState.value = SyncConnectionState.Connected(
          peerName = hello.optString("deviceName", "Peer").trim().take(60).ifBlank { "Peer" },
          peerDisplayName = hello.optString("displayName", "").trim().take(60),
          peerIp = peerAddress,
          latencyMs = 4L
        )
        pushSnapshotNow(isInitialSync = true, requestReply = true)

        while (isActive && activeSocket === socket) {
          val line = readLineBounded(reader, MAX_PACKET_CHARS) ?: break
          processIncomingPacket(line)
        }
      } catch (e: Exception) {
        Log.w(TAG, "Host peer closed: ${e.message}")
      } finally {
        runCatching { socket.close() }
        if (acceptedAsActive && activeSocket === socket) {
          activeSocket = null
          activeWriter = null
          _connectionState.value = SyncConnectionState.Disconnected
        }
      }
    }
  }

  fun notifyLocalDataChanged() {
    if (isApplyingRemoteSnapshot) return
    if (_connectionState.value !is SyncConnectionState.Connected) return
    debouncePushJob?.cancel()
    debouncePushJob = scope.launch {
      delay(200)
      pushSnapshotNow()
    }
  }

  fun recordTaskDeletion(title: String, targetDate: String) {
    SyncDatabaseBridge.recordDeletedTask(title, targetDate)
    notifyLocalDataChanged()
  }

  private suspend fun pushSnapshotNow(
    isInitialSync: Boolean = false,
    requestReply: Boolean = false
  ) {
    val db = database ?: return
    if (activeWriter == null) return
    runCatching {
      val snapshotJson = SyncDatabaseBridge.buildSnapshotPacket(
        database = db,
        profile = _localProfile.value,
        requestReply = requestReply,
        isInitialSync = isInitialSync
      )
      sendRaw(snapshotJson)
    }.onFailure { e ->
      Log.w(TAG, "Failed sending snapshot: ${e.message}")
    }
  }

  fun dispatchTimerCommand(command: RemoteTimerCommand) {
    scope.launch {
      _remoteTimerEvents.emit(command)
      if (_connectionState.value !is SyncConnectionState.Connected) return@launch
      val json = JSONObject().apply {
        put("type", "TIMER_COMMAND")
        put("action", command.action.name)
        put("taskId", command.taskId)
        put("taskTitle", command.taskTitle)
        put("remainingSeconds", command.remainingSeconds)
        put("totalSeconds", command.totalSeconds)
        put("rhythmName", command.rhythmName)
        put("chapterId", command.chapterId)
        put("chapterTitle", command.chapterTitle)
        put("subjectName", command.subjectName)
        put("checkpointIndex", command.checkpointIndex)
        put("checkpointLabel", command.checkpointLabel)
        put("clientTimestamp", command.clientTimestamp)
      }
      sendRaw(json.toString())
    }
  }

  fun dispatchSyncDelta(delta: SyncDelta) {
    scope.launch {
      if (_connectionState.value !is SyncConnectionState.Connected) return@launch
      val json = JSONObject().apply {
        put("type", "SYNC_DELTA")
        put("deltaId", delta.deltaId)
        put("entityType", delta.entityType)
        put("entityId", delta.entityId)
        put("operation", delta.operation)
        put("fieldMapJson", delta.fieldMapJson)
        put("logicalTimestamp", delta.logicalTimestamp)
        put("originDeviceId", delta.originDeviceId)
      }
      sendRaw(json.toString())
    }
  }

  private fun sendRaw(message: String) {
    val writer = activeWriter ?: return
    runCatching {
      synchronized(writeLock) {
        writer.write(message)
        writer.newLine()
        writer.flush()
      }
    }.onFailure { e ->
      Log.w(TAG, "Socket write failure: ${e.message}")
    }
  }

  private suspend fun processIncomingPacket(rawJson: String) = packetMutex.withLock {
    if (rawJson.isBlank() || rawJson.length > MAX_PACKET_CHARS) return@withLock
    runCatching {
      val root = JSONObject(rawJson)
      when (root.optString("type")) {
        "SNAPSHOT" -> {
          val db = database ?: return@withLock
          isApplyingRemoteSnapshot = true
          try {
            val remoteDisplayName = root.optJSONObject("profile")?.optString("displayName", "")?.trim()?.take(60) ?: ""
            val remoteDeviceName = root.optJSONObject("profile")?.optString("deviceName", "")?.trim()?.take(60) ?: ""
            if (remoteDisplayName.isNotBlank() || remoteDeviceName.isNotBlank()) {
              val current = _connectionState.value
              if (current is SyncConnectionState.Connected) {
                _connectionState.value = current.copy(
                  peerName = remoteDeviceName.ifBlank { current.peerName },
                  peerDisplayName = remoteDisplayName.ifBlank { current.peerDisplayName }
                )
              }
            }
            if (_localProfile.value.displayName.isBlank() && remoteDisplayName.isNotBlank()) {
              val updated = _localProfile.value.copy(displayName = remoteDisplayName)
              _localProfile.value = updated
              appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                ?.edit()?.putString(KEY_DISPLAY_NAME, remoteDisplayName)?.apply()
            }
            val changedLocally = SyncDatabaseBridge.applyIncomingSnapshot(db, root)
            if (changedLocally && root.optBoolean("requestReply", false)) {
              val reply = SyncDatabaseBridge.buildSnapshotPacket(db, _localProfile.value, requestReply = false)
              sendRaw(reply)
            }
          } finally {
            isApplyingRemoteSnapshot = false
          }
        }
        "PROFILE_UPDATE" -> {
          val remoteDisplayName = root.optString("displayName", "").trim().take(60)
          val remoteDeviceName = root.optString("deviceName", "").trim().take(60)
          val current = _connectionState.value
          if (current is SyncConnectionState.Connected) {
            _connectionState.value = current.copy(
              peerName = remoteDeviceName.ifBlank { current.peerName },
              peerDisplayName = remoteDisplayName
            )
          }
        }
        "TIMER_COMMAND" -> {
          val actionStr = root.optString("action", "STATE_UPDATE")
          val action = runCatching { RemoteTimerCommand.Action.valueOf(actionStr) }
            .getOrDefault(RemoteTimerCommand.Action.STATE_UPDATE)

          val command = RemoteTimerCommand(
            action = action,
            taskId = root.optLong("taskId", 0L).coerceAtLeast(0L),
            taskTitle = root.optString("taskTitle", "").trim().take(200),
            remainingSeconds = root.optInt("remainingSeconds", 0).coerceIn(0, 86_400),
            totalSeconds = root.optInt("totalSeconds", 0).coerceIn(0, 86_400),
            rhythmName = root.optString("rhythmName", "Flow").trim().take(40),
            chapterId = root.optLong("chapterId", 0L).coerceAtLeast(0L),
            chapterTitle = root.optString("chapterTitle", "").trim().take(200),
            subjectName = root.optString("subjectName", "").trim().take(60),
            checkpointIndex = root.optInt("checkpointIndex", -1).coerceIn(-1, 500),
            checkpointLabel = root.optString("checkpointLabel", "").trim().take(120),
            clientTimestamp = root.optLong("clientTimestamp", System.currentTimeMillis()).coerceAtLeast(0L)
          )
          _remoteTimerEvents.emit(command)
          appContext?.let { SyncDatabaseBridge.applyRemoteTimerCommand(it, command) }
        }
        "SYNC_DELTA" -> {
          val delta = SyncDelta(
            deltaId = root.optString("deltaId", UUID.randomUUID().toString()).take(64),
            entityType = root.optString("entityType", "TASK").take(32),
            entityId = root.optLong("entityId", 0L).coerceAtLeast(0L),
            operation = root.optString("operation", "UPSERT").take(32),
            fieldMapJson = root.optString("fieldMapJson", "{}").take(16_384),
            logicalTimestamp = root.optLong("logicalTimestamp", System.currentTimeMillis()).coerceAtLeast(0L),
            originDeviceId = root.optString("originDeviceId", "remote").take(64)
          )
          _incomingDeltas.emit(delta)
        }
      }
    }.onFailure { e ->
      Log.w(TAG, "Ignored malformed packet: ${e.message}")
    }
  }

  private fun closeActiveConnectionOnly() {
    clientJob?.cancel()
    clientJob = null
    debouncePushJob?.cancel()
    debouncePushJob = null
    runCatching { activeSocket?.close() }
    activeSocket = null
    activeWriter = null
  }

  fun disconnectPeer() {
    connectionGeneration.incrementAndGet()
    closeActiveConnectionOnly()
    _connectionState.value = SyncConnectionState.Disconnected
  }

  fun stopAll() {
    udpBroadcastJob?.cancel()
    udpListenerJob?.cancel()
    serverJob?.cancel()
    runCatching { hostServerSocket?.close() }
    hostServerSocket = null
    closeActiveConnectionOnly()
    _connectionState.value = SyncConnectionState.Disconnected
  }

  private fun buildAndroidDeviceName(): String {
    val manufacturer = Build.MANUFACTURER?.trim()?.replaceFirstChar { it.uppercase() } ?: ""
    val model = Build.MODEL?.trim() ?: "Android"
    return if (model.startsWith(manufacturer, ignoreCase = true)) model else "$manufacturer $model".trim()
  }
}
