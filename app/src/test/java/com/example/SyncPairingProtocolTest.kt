package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.model.Task
import com.example.data.sync.AuraSyncEngine
import com.example.data.sync.SyncConnectionState
import com.example.data.sync.SyncDatabaseBridge
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.ServerSocket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SyncPairingProtocolTest {

  private val syncEngine = AuraSyncEngine.getInstance()

  @After
  fun tearDown() {
    syncEngine.disconnectPeer()
  }

  @Test
  fun `connectWithPairingCode accepts valid PAIR_ACK and transitions to Connected`() {
    val server = ServerSocket(0)
    val port = server.localPort
    val receivedHello = CountDownLatch(1)
    var codeFromPhone = ""

    val serverThread = thread {
      server.soTimeout = 6000
      val client = server.accept()
      client.use { s ->
        val reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8))
        val writer = BufferedWriter(OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8))
        val line = reader.readLine()
        val obj = JSONObject(line!!)
        if (obj.optString("type") == "PAIR_HELLO") {
          codeFromPhone = obj.optString("code")
          receivedHello.countDown()
          val ack = JSONObject().apply {
            put("type", "PAIR_ACK")
            put("deviceId", "win-test")
            put("deviceName", "DESKTOP-TEST")
            put("displayName", "Lab PC")
            put("protocol", 2)
          }
          writer.write(ack.toString())
          writer.newLine()
          writer.flush()
          Thread.sleep(600)
        }
      }
    }

    syncEngine.connectWithPairingCode("127.0.0.1:$port", AuraSyncEngine.TCP_SYNC_PORT, "654321")

    assertTrue("Expected PAIR_HELLO to arrive", receivedHello.await(5, TimeUnit.SECONDS))
    assertEquals("654321", codeFromPhone)

    val deadline = System.currentTimeMillis() + 5000
    while (System.currentTimeMillis() < deadline && syncEngine.connectionState.value !is SyncConnectionState.Connected) {
      Thread.sleep(50)
    }

    val state = syncEngine.connectionState.value
    assertTrue("Expected Connected state but got $state", state is SyncConnectionState.Connected)
    val connected = state as SyncConnectionState.Connected
    assertEquals("Lab PC", connected.peerDisplayName)

    syncEngine.disconnectPeer()
    server.close()
    serverThread.join(1000)
  }

  @Test
  fun `connectWithPairingCode surfaces Invalid code error on PAIR_REJECT`() {
    val server = ServerSocket(0)
    val port = server.localPort

    val serverThread = thread {
      server.soTimeout = 6000
      val client = server.accept()
      client.use { s ->
        val reader = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8))
        val writer = BufferedWriter(OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8))
        reader.readLine()
        val reject = JSONObject().apply {
          put("type", "PAIR_REJECT")
          put("reason", "Invalid code")
        }
        writer.write(reject.toString())
        writer.newLine()
        writer.flush()
      }
    }

    syncEngine.connectWithPairingCode("127.0.0.1", port, "111222")

    val deadline = System.currentTimeMillis() + 5000
    while (System.currentTimeMillis() < deadline && syncEngine.connectionState.value !is SyncConnectionState.Error) {
      Thread.sleep(50)
    }

    val state = syncEngine.connectionState.value
    assertTrue("Expected Error state but got $state", state is SyncConnectionState.Error)
    assertEquals("Invalid code", (state as SyncConnectionState.Error).message)

    server.close()
    serverThread.join(1000)
  }

  @Test
  fun `taskSyncKey normalizes case and extra whitespace`() {
    assertEquals(
      SyncDatabaseBridge.taskSyncKey("Solve   Kinematics   DPP", "2026-12-19"),
      SyncDatabaseBridge.taskSyncKey(" solve kinematics dpp ", "2026-12-19")
    )
    assertEquals(
      SyncDatabaseBridge.nodeSyncKey("physics", "  Electrostatics   Basics "),
      SyncDatabaseBridge.nodeSyncKey("PHYSICS", "electrostatics basics")
    )
  }

  @Test
  fun `applyIncomingSnapshot collapses duplicates and stays idempotent`() = runBlocking {
    val db = Room.inMemoryDatabaseBuilder(
      ApplicationProvider.getApplicationContext(),
      AppDatabase::class.java
    ).allowMainThreadQueries().build()

    try {
      // Seed two duplicate local rows with different whitespace/casing
      db.taskDao().insertTask(
        Task(
          title = "Revise  Optics",
          targetDate = "2026-12-19",
          createdAt = 1000L,
          isCompleted = false
        )
      )
      db.taskDao().insertTask(
        Task(
          title = "revise optics",
          targetDate = "2026-12-19",
          createdAt = 2000L,
          isCompleted = true,
          completedAt = 2000L
        )
      )

      val snapshot = JSONObject().apply {
        put("type", "SNAPSHOT")
        put(
          "tasks",
          JSONArray()
            .put(
              JSONObject()
                .put("title", "Revise Optics")
                .put("targetDate", "2026-12-19")
                .put("syncKey", "forged-bad-key|2026-12-19")
                .put("createdAt", 1500L)
                .put("updatedAt", 1500L)
                .put("isCompleted", false)
            )
            .put(
              JSONObject()
                .put("title", "REVISE   OPTICS")
                .put("targetDate", "2026-12-19")
                .put("createdAt", 1600L)
                .put("updatedAt", 1600L)
                .put("isCompleted", false)
            )
            .put(
              JSONObject()
                .put("title", "Math Mock Test")
                .put("targetDate", "2026-12-20")
                .put("createdAt", 3000L)
                .put("updatedAt", 3000L)
                .put("priority", "INVALID_PRIO")
                .put("focusTotalSeconds", 999999)
                .put("focusRemainingSeconds", -50)
            )
            .put(
              JSONObject()
                .put("title", "Math   Mock Test")
                .put("targetDate", "2026-12-20")
                .put("createdAt", 3500L)
                .put("updatedAt", 3500L)
                .put("priority", "HIGH")
                .put("isCompleted", true)
            )
        )
      }

      // Apply twice to guarantee idempotency
      SyncDatabaseBridge.applyIncomingSnapshot(db, snapshot)
      SyncDatabaseBridge.applyIncomingSnapshot(db, snapshot)

      val tasks = db.taskDao().getAllTasksList()
      assertEquals("Expected exactly 2 unique tasks, got $tasks", 2, tasks.size)

      val optics = tasks.first { it.targetDate == "2026-12-19" }
      assertTrue("Local newer completed state should win", optics.isCompleted)

      val mock = tasks.first { it.targetDate == "2026-12-20" }
      assertTrue("Newer duplicate inside packet should win", mock.isCompleted)
      assertEquals("HIGH", mock.priority)
      assertTrue(mock.focusTotalSeconds in 60..86400)
      assertTrue(mock.focusRemainingSeconds in 0..mock.focusTotalSeconds)
    } finally {
      db.close()
    }
  }
}
