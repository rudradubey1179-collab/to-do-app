package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AiGeneratedTask
import com.example.data.ai.AiPlanResult
import com.example.data.ai.GeminiTaskPlannerService
import com.example.data.model.DailyRecord
import com.example.data.model.MonthlyRecord
import com.example.data.model.SubtaskItem
import com.example.data.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Todoery", appName)
  }

  @Test
  fun `verify Task entity foundational fields and options`() {
    val now = System.currentTimeMillis()
    val task = Task(
      id = 1L,
      title = "Design Glassmorphism Dashboard",
      description = "Include performance card and stats",
      isCompleted = false,
      createdAt = now,
      targetDate = "2026-10-02",
      estimatedMinutes = 30,
      isStarred = true
    )

    assertEquals(1L, task.id)
    assertEquals("Design Glassmorphism Dashboard", task.title)
    assertEquals("Include performance card and stats", task.description)
    assertFalse(task.isCompleted)
    assertEquals(now, task.createdAt)
    assertEquals("2026-10-02", task.targetDate)
    assertEquals(30, task.estimatedMinutes)
    assertTrue(task.isStarred)
    assertEquals(25 * 60, task.focusTotalSeconds)
    assertEquals(25 * 60, task.focusRemainingSeconds)
  }

  @Test
  fun `verify persistent focus session duration and remaining time preservation`() {
    val task = Task(
      id = 3L,
      title = "Focused Coding",
      targetDate = "2026-10-02",
      focusTotalSeconds = 24 * 60,
      focusRemainingSeconds = 18 * 60 // 18 minutes remaining preserved
    )

    assertEquals(1440, task.focusTotalSeconds)
    assertEquals(1080, task.focusRemainingSeconds)
  }

  @Test
  fun `verify subtasks parsing and serialization`() {
    val task = Task(
      id = 2L,
      title = "Project milestone",
      targetDate = "2026-10-02"
    )

    val subtasks = listOf(
      SubtaskItem(id = "1", title = "Step 1", isCompleted = true),
      SubtaskItem(id = "2", title = "Step 2", isCompleted = false)
    )

    val updated = task.withUpdatedSubtasks(subtasks)
    val parsed = updated.parseSubtasks()

    assertEquals(2, parsed.size)
    assertEquals("Step 1", parsed[0].title)
    assertTrue(parsed[0].isCompleted)
    assertEquals("Step 2", parsed[1].title)
    assertFalse(parsed[1].isCompleted)
  }

  @Test
  fun `calculate completion rate and daily target 100 percent completion`() {
    val record = DailyRecord(
      date = "2026-10-01",
      totalTasks = 4,
      completedTasks = 3,
      remainingTasks = 1,
      completionRate = 75,
      estimatedRemainingMinutes = 45,
      totalEstimatedMinutes = 120
    )
    assertEquals(75, record.completionRate)
    assertEquals(1, record.remainingTasks)
    assertEquals(3, record.completedTasks)
    assertEquals(45, record.estimatedRemainingMinutes)

    // Complete final remaining task
    val completedRecord = record.copy(
      completedTasks = 4,
      remainingTasks = 0,
      completionRate = 100,
      estimatedRemainingMinutes = 0
    )
    assertEquals(100, completedRecord.completionRate)
    assertEquals(0, completedRecord.remainingTasks)
    assertTrue(completedRecord.totalTasks > 0 && completedRecord.remainingTasks == 0)
  }

  @Test
  fun `verify AI generated task model conversion to task entity`() {
    val aiTask = AiGeneratedTask(
      title = "Chemistry Organic Synthesis",
      description = "Deep study of reaction mechanisms",
      category = "Study",
      priority = "HIGH",
      targetDate = "2026-10-03",
      estimatedMinutes = 120,
      subtasks = listOf("Review carbonyls", "Practice problems", "Summary flashcards"),
      isSelected = true
    )

    val taskEntity = aiTask.toTask()
    assertEquals("Chemistry Organic Synthesis", taskEntity.title)
    assertEquals("2026-10-03", taskEntity.targetDate)
    assertEquals(120, taskEntity.estimatedMinutes)
    assertEquals(120 * 60, taskEntity.focusTotalSeconds)
    assertEquals(120 * 60, taskEntity.focusRemainingSeconds)

    val parsedSubs = taskEntity.parseSubtasks()
    assertEquals(3, parsedSubs.size)
    assertEquals("Review carbonyls", parsedSubs[0].title)
    assertFalse(parsedSubs[0].isCompleted)
  }

  @Test
  fun `verify MonthlyRecord aggregation and completion rate preservation`() {
    val monthly = MonthlyRecord(
      monthKey = "2026-09",
      displayMonth = "September 2026",
      isCurrentMonth = false,
      totalTasks = 50,
      completedTasks = 44,
      remainingTasks = 6,
      completionRate = 88,
      totalFocusMinutes = 1320
    )

    assertEquals("2026-09", monthly.monthKey)
    assertEquals("September 2026", monthly.displayMonth)
    assertFalse(monthly.isCurrentMonth)
    assertEquals(50, monthly.totalTasks)
    assertEquals(44, monthly.completedTasks)
    assertEquals(6, monthly.remainingTasks)
    assertEquals(88, monthly.completionRate)
    assertEquals(1320, monthly.totalFocusMinutes)
  }

  @Test
  fun `verify multi-model Gemini tier roster prioritizes high-intelligence fast endpoints`() {
    val models = GeminiTaskPlannerService.SUPPORTED_GEMINI_MODELS
    assertEquals(9, models.size)
    assertEquals("gemini-3-flash-preview", models[0].modelId)
    assertEquals("gemini-3.1-flash-lite", models[1].modelId)
    assertEquals("gemini-4-hydrogen", models[2].modelId)
    assertTrue(models[0].isRecommended)

    val modelIds = models.map { it.modelId }
    assertTrue(modelIds.contains("gemini-3-flash-preview"))
    assertTrue(modelIds.contains("gemini-3.1-flash-lite"))
    assertTrue(modelIds.contains("gemini-4-hydrogen"))
    assertTrue(modelIds.contains("gemini-3.1-flash-lite-preview"))
    assertTrue(modelIds.contains("gemini-3.5-flash-lite"))
    assertTrue(modelIds.contains("gemini-flash-lite-latest"))
    assertTrue(modelIds.contains("gemini-3.8-flash"))
    assertTrue(modelIds.contains("gemini-3.7-flash"))
    assertTrue(modelIds.contains("gemini-3.1-pro-preview"))
  }

  @Test
  fun `verify parseAiJsonResponse handles complete and truncated trailing JSON arrays`() {
    val completeJson = """
      [
        {
          "title": "Rotational Mechanics Practice",
          "description": "Solve torque and moment of inertia PYQs",
          "category": "Physics",
          "priority": "HIGH",
          "targetDate": "2026-10-05",
          "estimatedMinutes": 90,
          "subtasks": ["Revise formulas", "Solve 15 PYQs"]
        }
      ]
    """.trimIndent()

    val parsedComplete = GeminiTaskPlannerService.parseAiJsonResponse(completeJson, "2026-10-05")
    assertEquals(1, parsedComplete.size)
    assertEquals("Rotational Mechanics Practice", parsedComplete[0].title)
    assertEquals("Physics", parsedComplete[0].category)
    assertEquals(2, parsedComplete[0].subtasks.size)

    val truncatedJson = """
      [{"title":"Electrostatics Revision","description":"Gauss law problems","category":"Physics","priority":"HIGH","targetDate":"2026-10-05","estimatedMinutes":60,"subtasks":["Notes review","10 numericals"]},{"title":"Organic Chemistry
    """.trimIndent()

    val parsedTruncated = GeminiTaskPlannerService.parseAiJsonResponse(truncatedJson, "2026-10-05")
    assertEquals(1, parsedTruncated.size)
    assertEquals("Electrostatics Revision", parsedTruncated[0].title)
    assertEquals(60, parsedTruncated[0].estimatedMinutes)
  }

  @Test
  fun `verify AiPlanResult failover tracking and latency`() {
    val result = AiPlanResult(
      tasks = emptyList(),
      isAiPowered = true,
      explanation = "Schedule generated with Gemini 3.6 Flash (Auto-transferred after rate limit on Gemini 3.8 Flash [Demand Spike])",
      modelUsed = "Gemini 3.6 Flash",
      modelsAttempted = listOf("Gemini 3.8 Flash [Demand Spike]", "Gemini 3.6 Flash"),
      failoverOccurred = true,
      latencyMs = 850L
    )

    assertTrue(result.isAiPowered)
    assertTrue(result.failoverOccurred)
    assertEquals("Gemini 3.6 Flash", result.modelUsed)
    assertEquals(2, result.modelsAttempted.size)
    assertEquals(850L, result.latencyMs)
  }

  @Test
  fun `verify Room database non-destructive persistence and task operations`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val db = com.example.data.database.AppDatabase.getDatabase(context)
    val taskDao = db.taskDao()

    val testTask = Task(
      id = 9999L,
      title = "Clean Architecture Review",
      description = "Verify persistence and haptics",
      targetDate = "2026-10-20",
      estimatedMinutes = 45,
      isStarred = true
    )
    taskDao.insertTask(testTask)

    val loadedTask = taskDao.getTaskById(9999L)
    assertTrue("Task should be persisted and retrieved", loadedTask != null)
    assertEquals("Clean Architecture Review", loadedTask?.title)
    assertTrue(loadedTask?.isStarred == true)
  }
}
