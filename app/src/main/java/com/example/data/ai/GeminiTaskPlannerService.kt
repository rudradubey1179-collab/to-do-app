package com.example.data.ai

import android.util.Log
import com.example.BuildConfig
import com.example.data.model.SubtaskItem
import com.example.data.model.Task
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class GeminiModelTier(
  val modelId: String,
  val displayName: String,
  val badge: String,
  val description: String,
  val isRecommended: Boolean = false,
  val thinkingLevel: String? = null
)

data class AiGeneratedTask(
  val title: String,
  val description: String,
  val category: String,
  val priority: String,
  val targetDate: String,
  val estimatedMinutes: Int,
  val subtasks: List<String>,
  var isSelected: Boolean = true
) {
  fun toTask(): Task {
    val subtaskList = subtasks.mapIndexed { idx, sub ->
      SubtaskItem(id = "${System.currentTimeMillis()}_$idx", title = sub, isCompleted = false)
    }
    val rawSubtasks = subtaskList.joinToString("###") { "${it.id};;;${it.title};;;${it.isCompleted}" }
    return Task(
      title = title,
      description = description,
      category = category,
      priority = priority,
      targetDate = targetDate,
      estimatedMinutes = estimatedMinutes,
      isCompleted = false,
      focusTotalSeconds = estimatedMinutes * 60,
      focusRemainingSeconds = estimatedMinutes * 60,
      subtasksRaw = rawSubtasks
    )
  }
}

data class AiPlanResult(
  val tasks: List<AiGeneratedTask>,
  val isAiPowered: Boolean,
  val explanation: String,
  val modelUsed: String = "Smart Scheduler",
  val modelsAttempted: List<String> = emptyList(),
  val failoverOccurred: Boolean = false,
  val latencyMs: Long = 0L
)

/**
 * Low-latency Gemini AI Task Planner with sticky fast-model routing,
 * staggered hedged backup requests, and multi-model rate-limit failover.
 */
object GeminiTaskPlannerService {

  private const val TAG = "GeminiTaskPlanner"
  private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
  private const val HEDGE_DELAY_MS = 3000L
  private const val STICKY_MODEL_TTL_MS = 3 * 60 * 1000L
  private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
  private val ISO_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

  @Volatile
  private var lastFastModelId: String? = null

  @Volatile
  private var lastFastModelExpiresAtMs: Long = 0L

  val SUPPORTED_GEMINI_MODELS: List<GeminiModelTier> = listOf(
    GeminiModelTier(
      modelId = "gemini-3-flash-preview",
      displayName = "Gemini 3 Flash Preview",
      badge = "Primary ⚡",
      description = "High-intelligence Gemini 3 Flash tuned with minimal thinking latency",
      isRecommended = true,
      thinkingLevel = "minimal"
    ),
    GeminiModelTier(
      modelId = "gemini-3.1-flash-lite",
      displayName = "Gemini 3.1 Flash Lite",
      badge = "Ultra-Fast ⚡",
      description = "Sub-2s reliable Flash-Lite engine for instant structured scheduling"
    ),
    GeminiModelTier(
      modelId = "gemini-4-hydrogen",
      displayName = "Gemini 4 Hydrogen",
      badge = "Next-Gen 🧠",
      description = "Gemini 4 planning intelligence with low-latency reasoning",
      thinkingLevel = "low"
    ),
    GeminiModelTier(
      modelId = "gemini-3.1-flash-lite-preview",
      displayName = "Gemini 3.1 Flash Lite Preview",
      badge = "Burst Parallel ⚡",
      description = "High-concurrency flash-lite preview for rapid requests"
    ),
    GeminiModelTier(
      modelId = "gemini-3.5-flash-lite",
      displayName = "Gemini 3.5 Flash Lite",
      badge = "High Quota 💡",
      description = "Lightweight flash-lite model with elevated rate limits"
    ),
    GeminiModelTier(
      modelId = "gemini-flash-lite-latest",
      displayName = "Gemini Flash Lite (Latest)",
      badge = "Dynamic Lite 🌐",
      description = "Latest lightweight flash model alias"
    ),
    GeminiModelTier(
      modelId = "gemini-3.8-flash",
      displayName = "Gemini 3.8 Flash",
      badge = "Flagship 🚀",
      description = "High-capacity flagship flash model when demand is light"
    ),
    GeminiModelTier(
      modelId = "gemini-3.7-flash",
      displayName = "Gemini 3.7 Flash",
      badge = "Reasoning Flash 🧠",
      description = "Nuanced multi-step task breakdown and schedule synthesis"
    ),
    GeminiModelTier(
      modelId = "gemini-3.1-pro-preview",
      displayName = "Gemini 3.1 Pro",
      badge = "Deep Reasoning 🔬",
      description = "Deep analytical model for intricate multi-day schedules",
      thinkingLevel = "low"
    )
  )

  private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
    .dispatcher(
      Dispatcher().apply {
        maxRequests = 16
        maxRequestsPerHost = 6
      }
    )
    .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
    .connectTimeout(8, TimeUnit.SECONDS)
    .writeTimeout(10, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .callTimeout(22, TimeUnit.SECONDS)
    .retryOnConnectionFailure(true)
    .build()

  private sealed class ModelCallResult {
    data class Success(val tasks: List<AiGeneratedTask>) : ModelCallResult()
    data class RateLimited(val code: Int, val message: String) : ModelCallResult()
    data class InvalidApiKey(val code: Int, val message: String) : ModelCallResult()
    data class Error(val code: Int, val message: String) : ModelCallResult()
  }

  /**
   * Retrieves the effective Gemini API key from BuildConfig or environment variables.
   */
  fun getEffectiveApiKey(): String {
    val buildKey = try {
      BuildConfig.GEMINI_API_KEY.trim()
    } catch (_: Exception) {
      ""
    }
    if (buildKey.isNotBlank() && buildKey != "MY_GEMINI_API_KEY") {
      return buildKey
    }
    val envKey = (System.getenv("GEMINI_API_KEY") ?: "").trim()
    if (envKey.isNotBlank() && envKey != "MY_GEMINI_API_KEY") {
      return envKey
    }
    return ""
  }

  /**
   * Pre-warms DNS and TLS connection to generativelanguage.googleapis.com when the AI sheet opens
   * so the first generation call avoids cold handshake overhead.
   */
  fun warmupConnection() {
    val apiKey = getEffectiveApiKey()
    if (apiKey.isBlank()) return
    try {
      val request = Request.Builder()
        .url("$BASE_URL/${SUPPORTED_GEMINI_MODELS.first().modelId}")
        .header("x-goog-api-key", apiKey)
        .get()
        .build()
      okHttpClient.newCall(request).enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) {
          // Best-effort pre-warm; ignore errors
        }

        override fun onResponse(call: Call, response: Response) {
          response.close()
        }
      })
    } catch (_: Exception) {
      // Best-effort pre-warm
    }
  }

  /**
   * Generates a structured to-do list schedule using high-intelligence fast Gemini endpoints.
   * Uses a 3.0s staggered hedge to prevent slow spikes while keeping full Cloud AI generation
   * intact (never bypassing AI with local templates when online).
   */
  suspend fun generateSchedule(
    userDescription: String,
    todayDate: String = LocalDate.now().format(ISO_FORMATTER),
    availableHours: String? = null,
    preferredModelId: String? = null
  ): AiPlanResult = withContext(Dispatchers.IO) {
    val startTime = System.currentTimeMillis()
    val apiKey = getEffectiveApiKey()

    if (apiKey.isBlank()) {
      Log.w(TAG, "No valid Gemini API key found, using local smart scheduler fallback")
      return@withContext fallbackLocalSmartPlan(userDescription, todayDate)
    }

    val modelCandidates = resolveCandidateOrder(preferredModelId)
    val prompt = buildPrompt(userDescription, todayDate, availableHours)
    val attemptedModels = mutableListOf<String>()

    // Staggered hedge on top 2 models: zero extra request if primary finishes < 3.0s
    val remainingStartIndex: Int
    if (modelCandidates.size >= 2) {
      val primary = modelCandidates[0]
      val secondary = modelCandidates[1]

      val hedgedOutcome = coroutineScope {
        val primaryDeferred = async {
          callGeminiModel(apiKey = apiKey, model = primary, prompt = prompt, todayDate = todayDate)
        }
        val fastPrimaryResult = withTimeoutOrNull(HEDGE_DELAY_MS) {
          primaryDeferred.await()
        }

        if (fastPrimaryResult != null) {
          when (fastPrimaryResult) {
            is ModelCallResult.Success -> return@coroutineScope Pair(primary, fastPrimaryResult)
            is ModelCallResult.InvalidApiKey -> return@coroutineScope Pair(primary, fastPrimaryResult)
            is ModelCallResult.RateLimited, is ModelCallResult.Error -> {
              recordFailure(primary, fastPrimaryResult, attemptedModels)
              return@coroutineScope null
            }
          }
        }

        // Primary is taking > 3.0s: launch fast secondary concurrently and take first valid AI response
        val secondaryDeferred = async {
          callGeminiModel(apiKey = apiKey, model = secondary, prompt = prompt, todayDate = todayDate)
        }

        val firstWinner = select<Pair<GeminiModelTier, ModelCallResult>> {
          primaryDeferred.onAwait { res -> primary to res }
          secondaryDeferred.onAwait { res -> secondary to res }
        }

        when (firstWinner.second) {
          is ModelCallResult.Success, is ModelCallResult.InvalidApiKey -> {
            if (firstWinner.first == primary) secondaryDeferred.cancel() else primaryDeferred.cancel()
            return@coroutineScope firstWinner
          }
          is ModelCallResult.RateLimited, is ModelCallResult.Error -> {
            recordFailure(firstWinner.first, firstWinner.second, attemptedModels)
            val otherTier = if (firstWinner.first == primary) secondary else primary
            val secondResult = if (firstWinner.first == primary) {
              secondaryDeferred.await()
            } else {
              primaryDeferred.await()
            }
            when (secondResult) {
              is ModelCallResult.Success, is ModelCallResult.InvalidApiKey -> {
                return@coroutineScope Pair(otherTier, secondResult)
              }
              is ModelCallResult.RateLimited, is ModelCallResult.Error -> {
                recordFailure(otherTier, secondResult, attemptedModels)
                return@coroutineScope null
              }
            }
          }
        }
      }

      if (hedgedOutcome != null) {
        val (tier, result) = hedgedOutcome
        when (result) {
          is ModelCallResult.Success -> {
            rememberFastModel(tier.modelId)
            return@withContext buildSuccessResult(tier, result.tasks, attemptedModels, startTime)
          }
          is ModelCallResult.InvalidApiKey -> {
            val totalLatency = System.currentTimeMillis() - startTime
            Log.e(TAG, "Gemini API key rejected (HTTP ${result.code}): ${result.message}")
            return@withContext fallbackLocalSmartPlan(userDescription, todayDate).copy(
              explanation = "API key rejected or expired. Update GEMINI_API_KEY in Secrets panel (local schedule generated).",
              modelsAttempted = listOf("${tier.displayName} [Auth ${result.code}]"),
              latencyMs = totalLatency
            )
          }
          else -> Unit
        }
        remainingStartIndex = 2
      } else {
        remainingStartIndex = if (attemptedModels.size >= 2) 2 else 1
      }
    } else {
      remainingStartIndex = 0
    }

    for (index in remainingStartIndex until modelCandidates.size) {
      val model = modelCandidates[index]
      val result = callGeminiModel(
        apiKey = apiKey,
        model = model,
        prompt = prompt,
        todayDate = todayDate
      )

      when (result) {
        is ModelCallResult.Success -> {
          rememberFastModel(model.modelId)
          return@withContext buildSuccessResult(model, result.tasks, attemptedModels, startTime)
        }

        is ModelCallResult.InvalidApiKey -> {
          val totalLatency = System.currentTimeMillis() - startTime
          Log.e(TAG, "Gemini API key rejected (HTTP ${result.code}): ${result.message}")
          return@withContext fallbackLocalSmartPlan(userDescription, todayDate).copy(
            explanation = "API key rejected or expired. Update GEMINI_API_KEY in Secrets panel (local schedule generated).",
            modelsAttempted = attemptedModels + "${model.displayName} [Auth ${result.code}]",
            latencyMs = totalLatency
          )
        }

        is ModelCallResult.RateLimited, is ModelCallResult.Error -> {
          recordFailure(model, result, attemptedModels)
          delay(25)
        }
      }
    }

    val totalLatency = System.currentTimeMillis() - startTime
    Log.e(TAG, "All models exhausted (${attemptedModels.joinToString(", ")}). Using offline smart scheduler.")
    return@withContext fallbackLocalSmartPlan(userDescription, todayDate).copy(
      explanation = "Offline schedule generated (Cloud endpoints unavailable: ${attemptedModels.joinToString(", ")})",
      modelsAttempted = attemptedModels,
      latencyMs = totalLatency
    )
  }

  private fun rememberFastModel(modelId: String) {
    lastFastModelId = modelId
    lastFastModelExpiresAtMs = System.currentTimeMillis() + STICKY_MODEL_TTL_MS
  }

  private fun resolveCandidateOrder(preferredModelId: String?): List<GeminiModelTier> {
    if (!preferredModelId.isNullOrBlank() && preferredModelId != "auto") {
      val selected = SUPPORTED_GEMINI_MODELS.find { it.modelId == preferredModelId }
      if (selected != null) {
        return listOf(selected) + SUPPORTED_GEMINI_MODELS.filter { it.modelId != preferredModelId }
      }
    }
    val stickyId = lastFastModelId
    if (!stickyId.isNullOrBlank() && System.currentTimeMillis() < lastFastModelExpiresAtMs) {
      val sticky = SUPPORTED_GEMINI_MODELS.find { it.modelId == stickyId }
      if (sticky != null) {
        return listOf(sticky) + SUPPORTED_GEMINI_MODELS.filter { it.modelId != stickyId }
      }
    }
    return SUPPORTED_GEMINI_MODELS
  }

  private fun recordFailure(
    model: GeminiModelTier,
    result: ModelCallResult,
    attemptedModels: MutableList<String>
  ) {
    when (result) {
      is ModelCallResult.RateLimited -> {
        val reasonTag = when (result.code) {
          429 -> "Quota/Rate Limit"
          503 -> "Demand Spike"
          500, 502, 504 -> "Server Busy"
          else -> "Resource Exhausted"
        }
        Log.w(TAG, "${model.displayName} hit $reasonTag (HTTP ${result.code}). Switching...")
        attemptedModels.add("${model.displayName} [$reasonTag]")
      }
      is ModelCallResult.Error -> {
        Log.w(TAG, "${model.displayName} failed (HTTP ${result.code}: ${result.message}). Switching...")
        attemptedModels.add("${model.displayName} [HTTP ${result.code}]")
      }
      else -> Unit
    }
  }

  private fun buildSuccessResult(
    model: GeminiModelTier,
    tasks: List<AiGeneratedTask>,
    attemptedModels: List<String>,
    startTime: Long
  ): AiPlanResult {
    val latencyMs = System.currentTimeMillis() - startTime
    val failoverOccurred = attemptedModels.isNotEmpty()
    val explanation = if (failoverOccurred) {
      "Generated with ${model.displayName} in ${latencyMs}ms (after ${attemptedModels.joinToString(", ")})"
    } else {
      "Generated with ${model.displayName} in ${latencyMs}ms"
    }
    Log.i(TAG, "Schedule generated via ${model.displayName} in ${latencyMs}ms (failover=$failoverOccurred)")
    return AiPlanResult(
      tasks = tasks,
      isAiPowered = true,
      explanation = explanation,
      modelUsed = model.displayName,
      modelsAttempted = attemptedModels + model.displayName,
      failoverOccurred = failoverOccurred,
      latencyMs = latencyMs
    )
  }

  private suspend fun callGeminiModel(
    apiKey: String,
    model: GeminiModelTier,
    prompt: String,
    todayDate: String
  ): ModelCallResult {
    val requestBodyJson = JSONObject().apply {
      val contentsArray = JSONArray().apply {
        put(
          JSONObject().apply {
            put("parts", JSONArray().apply { put(JSONObject().put("text", prompt)) })
          }
        )
      }
      put("contents", contentsArray)

      val generationConfig = JSONObject().apply {
        put("temperature", 0.25)
        put("topP", 0.9)
        put("maxOutputTokens", 4096)
        put("responseMimeType", "application/json")
        if (!model.thinkingLevel.isNullOrBlank()) {
          put("thinkingConfig", JSONObject().put("thinkingLevel", model.thinkingLevel))
        }
      }
      put("generationConfig", generationConfig)
    }

    val requestUrl = "$BASE_URL/${model.modelId}:generateContent"
    val request = Request.Builder()
      .url(requestUrl)
      .header("x-goog-api-key", apiKey)
      .post(requestBodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
      .build()

    return executeCancellableCall(request, model, todayDate)
  }

  private suspend fun executeCancellableCall(
    request: Request,
    model: GeminiModelTier,
    todayDate: String
  ): ModelCallResult = suspendCancellableCoroutine { continuation ->
    val call = okHttpClient.newCall(request)
    continuation.invokeOnCancellation {
      call.cancel()
    }

    call.enqueue(object : Callback {
      override fun onFailure(call: Call, e: IOException) {
        if (!continuation.isActive) return
        Log.w(TAG, "Network failure on ${model.modelId}: ${e.message}")
        continuation.resume(ModelCallResult.Error(-1, e.message ?: "Network timeout"))
      }

      override fun onResponse(call: Call, response: Response) {
        val result = response.use { res ->
          val code = res.code
          val responseString = res.body?.string() ?: ""

          val isAuthError = code == 401 || code == 403 ||
            responseString.contains("API_KEY_INVALID", ignoreCase = true) ||
            responseString.contains("API key not valid", ignoreCase = true)
          if (isAuthError) {
            return@use ModelCallResult.InvalidApiKey(code, responseString.take(150))
          }

          val isRateLimited = code == 429 ||
            code == 503 ||
            code == 500 || code == 502 || code == 504 ||
            responseString.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ||
            responseString.contains("rate limit", ignoreCase = true) ||
            responseString.contains("quota exceeded", ignoreCase = true) ||
            responseString.contains("temporarily overloaded", ignoreCase = true) ||
            responseString.contains("spikes in demand", ignoreCase = true) ||
            responseString.contains("high demand", ignoreCase = true) ||
            responseString.contains("try again later", ignoreCase = true)

          if (isRateLimited) {
            return@use ModelCallResult.RateLimited(code, responseString.take(150))
          }

          if (!res.isSuccessful || responseString.isBlank()) {
            return@use ModelCallResult.Error(code, responseString.take(150))
          }

          try {
            val rootObj = JSONObject(responseString)
            val textResponse = rootObj
              .optJSONArray("candidates")
              ?.optJSONObject(0)
              ?.optJSONObject("content")
              ?.optJSONArray("parts")
              ?.optJSONObject(0)
              ?.optString("text")

            if (textResponse.isNullOrBlank()) {
              return@use ModelCallResult.Error(200, "Empty response text from model")
            }

            val parsedTasks = parseAiJsonResponse(textResponse, todayDate)
            if (parsedTasks.isNotEmpty()) {
              ModelCallResult.Success(parsedTasks)
            } else {
              ModelCallResult.Error(200, "Could not parse JSON tasks from model output")
            }
          } catch (e: Exception) {
            ModelCallResult.Error(200, e.message ?: "JSON parse error")
          }
        }

        if (continuation.isActive) {
          continuation.resume(result)
        }
      }
    })
  }

  private fun buildPrompt(userDescription: String, todayDate: String, availableHours: String?): String {
    val today = LocalDate.parse(todayDate)
    val calendarMapping = (0..6).joinToString(", ") { offset ->
      val d = today.plusDays(offset.toLong())
      val dayLabel = when (offset) {
        0 -> "Today"
        1 -> "Tomorrow"
        else -> d.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }
      }
      "$dayLabel=$d (${d.dayOfWeek.name})"
    }
    val hoursClause = if (!availableHours.isNullOrBlank()) "\nAvailable time budget: $availableHours" else ""

    return """
      You are an intelligent IIT-JEE & productivity schedule planner.
      Calendar (Next 7 days): $calendarMapping. Default date: $todayDate.$hoursClause
      User goal: "$userDescription"
      Instructions:
      - Map any mentioned day ("today", "tomorrow", weekday, weekend) to the exact YYYY-MM-DD from the calendar above.
      - Break complex requests into focused, well-paced study or action blocks (estimatedMinutes: integer 15..180).
      - Write a concise title, helpful topic-specific description, and 2-4 concrete actionable subtasks tailored to the subject.
      - category must be strictly one of: ["Physics","Chemistry","Mathematics","Mock Test","Revision","General"].
      - priority must be strictly one of: ["HIGH","MEDIUM","LOW"].
      Return ONLY a JSON array:
      [{"title":"...","description":"...","category":"Physics","priority":"HIGH","targetDate":"YYYY-MM-DD","estimatedMinutes":60,"subtasks":["Step 1","Step 2","Step 3"]}]
    """.trimIndent()
  }

  private fun tryParseJsonArray(candidate: String): JSONArray? {
    return try {
      JSONArray(candidate)
    } catch (_: Exception) {
      null
    }
  }

  private fun parseArrayWithTruncationRecovery(slice: String): JSONArray? {
    val trimmed = slice.trim()
    if (!trimmed.startsWith("[")) return null

    val endIdx = trimmed.lastIndexOf(']')
    if (endIdx > 0) {
      tryParseJsonArray(trimmed.substring(0, endIdx + 1))?.let { return it }
    }

    // Recover complete leading objects if output was truncated mid-stream
    // (including when lastIndexOf(']') matched a nested subtasks array).
    var searchFrom = trimmed.length - 1
    while (searchFrom > 0) {
      val objEnd = trimmed.lastIndexOf('}', searchFrom)
      if (objEnd <= 0) break
      tryParseJsonArray(trimmed.substring(0, objEnd + 1) + "]")?.let { return it }
      searchFrom = objEnd - 1
    }
    return null
  }

  /**
   * Resilient JSON parser supporting raw arrays, object-wrapped arrays,
   * markdown code blocks, truncated trailing arrays, and field defaults.
   */
  internal fun parseAiJsonResponse(rawText: String, defaultDate: String): List<AiGeneratedTask> {
    val results = mutableListOf<AiGeneratedTask>()
    try {
      var clean = rawText.trim()
      if (clean.startsWith("```json")) clean = clean.removePrefix("```json")
      if (clean.startsWith("```")) clean = clean.removePrefix("```")
      if (clean.endsWith("```")) clean = clean.removeSuffix("```")
      clean = clean.trim()

      var jsonArray: JSONArray? = null

      if (clean.startsWith("[")) {
        jsonArray = parseArrayWithTruncationRecovery(clean)
      } else if (clean.startsWith("{")) {
        try {
          val rootObj = JSONObject(clean)
          jsonArray = rootObj.optJSONArray("tasks")
            ?: rootObj.optJSONArray("schedule")
            ?: rootObj.optJSONArray("items")
            ?: rootObj.optJSONArray("plan")
        } catch (_: Exception) {
          // Fall through to bracket search below
        }
      }

      if (jsonArray == null) {
        val startIdx = clean.indexOf('[')
        if (startIdx != -1) {
          jsonArray = parseArrayWithTruncationRecovery(clean.substring(startIdx))
        }
      }

      if (jsonArray == null) return emptyList()

      for (i in 0 until jsonArray.length()) {
        val obj = jsonArray.optJSONObject(i) ?: continue
        val title = obj.optString("title").trim()
        if (title.isBlank()) continue

        val description = obj.optString("description", "")
        val rawCategory = obj.optString("category", "General")
        val category = when (rawCategory.lowercase()) {
          "physics", "phy", "dsa", "leetcode" -> "Physics"
          "chemistry", "chem", "ai", "ml" -> "Chemistry"
          "mathematics", "math", "maths", "project" -> "Mathematics"
          "mock test", "test", "mock", "exam" -> "Mock Test"
          "revision", "notes", "review", "core cs" -> "Revision"
          else -> "General"
        }

        val rawPriority = obj.optString("priority", "MEDIUM").uppercase()
        val priority = when (rawPriority) {
          "HIGH", "URGENT" -> "HIGH"
          "LOW" -> "LOW"
          else -> "MEDIUM"
        }

        val targetDate = obj.optString("targetDate", defaultDate).ifBlank { defaultDate }
        val estimatedMinutes = obj.optInt("estimatedMinutes", 30).coerceIn(5, 360)

        val subtasksList = mutableListOf<String>()
        val subArr = obj.optJSONArray("subtasks")
        if (subArr != null) {
          for (j in 0 until subArr.length()) {
            val sub = subArr.optString(j).trim()
            if (sub.isNotBlank()) subtasksList.add(sub)
          }
        }

        if (subtasksList.isEmpty()) {
          subtasksList.add("Preparation & workspace setup")
          subtasksList.add("Execution & completion review")
        }

        results.add(
          AiGeneratedTask(
            title = title,
            description = description,
            category = category,
            priority = priority,
            targetDate = targetDate,
            estimatedMinutes = estimatedMinutes,
            subtasks = subtasksList,
            isSelected = true
          )
        )
      }
    } catch (e: Exception) {
      Log.e(TAG, "Failed to parse AI JSON response", e)
    }
    return results
  }

  /**
   * Smart fallback rule engine that generates structured tasks
   * for today and future days when offline or network services are unavailable.
   */
  private fun fallbackLocalSmartPlan(description: String, todayDate: String): AiPlanResult {
    val today = LocalDate.parse(todayDate)
    val tomorrow = today.plusDays(1).toString()
    val dayAfter = today.plusDays(2).toString()

    val rawItems = description.split(Regex("(?i)(\\band\\b|\\bplus\\b|\\balso\\b|\\n|,|;|\\bthen\\b)"))
      .map { it.trim() }
      .filter { it.length > 2 }

    val tasks = mutableListOf<AiGeneratedTask>()
    val items = if (rawItems.isNotEmpty()) rawItems else listOf(description.trim())

    for (item in items) {
      val lower = item.lowercase()

      val targetDate = when {
        lower.contains("tomorrow") -> tomorrow
        lower.contains("day after") || lower.contains("later") -> dayAfter
        lower.contains("sunday") || lower.contains("weekend") || lower.contains("next week") -> dayAfter
        else -> todayDate
      }

      val mins = when {
        lower.contains("2h") || lower.contains("2 hours") || lower.contains("2 hr") -> 120
        lower.contains("1.5h") || lower.contains("90m") -> 90
        lower.contains("1h") || lower.contains("1 hour") || lower.contains("1 hr") -> 60
        lower.contains("45m") || lower.contains("45 min") -> 45
        lower.contains("15m") || lower.contains("15 min") -> 15
        lower.contains("study") || lower.contains("code") || lower.contains("project") -> 60
        lower.contains("workout") || lower.contains("gym") || lower.contains("run") -> 45
        lower.contains("read") || lower.contains("plan") || lower.contains("review") -> 30
        else -> 30
      }

      val category = when {
        lower.contains("physics") || lower.contains("mechanics") || lower.contains("electro") || lower.contains("optics") || lower.contains("dsa") -> "Physics"
        lower.contains("chem") || lower.contains("organic") || lower.contains("inorganic") || lower.contains("mole") -> "Chemistry"
        lower.contains("math") || lower.contains("calc") || lower.contains("algebra") || lower.contains("geometry") || lower.contains("project") -> "Mathematics"
        lower.contains("mock") || lower.contains("test") || lower.contains("exam") || lower.contains("pyq") -> "Mock Test"
        lower.contains("rev") || lower.contains("notes") || lower.contains("formula") || lower.contains("review") -> "Revision"
        else -> "General"
      }

      val priority = when {
        lower.contains("urgent") || lower.contains("important") || lower.contains("must") || mins >= 90 -> "HIGH"
        lower.contains("quick") || lower.contains("minor") || mins <= 20 -> "LOW"
        else -> "MEDIUM"
      }

      val title = item
        .replace(Regex("(?i)^(i need to|i want to|i have to|please|todo:|task:)\\s*"), "")
        .replace(Regex("(?i)\\b(today|tomorrow|yesterday|this weekend)\\b"), "")
        .replace(Regex("(?i)\\b(\\d+\\s*(h|hours|hr|mins|minutes|m))\\b"), "")
        .trim()
        .replaceFirstChar { it.uppercase() }
        .take(50)

      val subtasks = listOf(
        "Initial setup & preparation",
        "Deep focus execution session",
        "Final review & check off"
      )

      if (title.isNotBlank()) {
        tasks.add(
          AiGeneratedTask(
            title = title,
            description = "Generated schedule for $title ($mins min focus)",
            category = category,
            priority = priority,
            targetDate = targetDate,
            estimatedMinutes = mins,
            subtasks = subtasks,
            isSelected = true
          )
        )
      }
    }

    return AiPlanResult(
      tasks = tasks,
      isAiPowered = false,
      explanation = "Local schedule generated from natural language description",
      modelUsed = "Smart Scheduler (Offline)",
      modelsAttempted = listOf("Smart Scheduler")
    )
  }
}


