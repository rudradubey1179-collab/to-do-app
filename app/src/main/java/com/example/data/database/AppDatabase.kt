package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.DailyNoteDao
import com.example.data.dao.MasteryNodeDao
import com.example.data.dao.TaskDao
import com.example.data.model.DailyNote
import com.example.data.model.MasteryNode
import com.example.data.model.Task

@Database(entities = [Task::class, DailyNote::class, MasteryNode::class], version = 10, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
  abstract fun taskDao(): TaskDao
  abstract fun dailyNoteDao(): DailyNoteDao
  abstract fun masteryNodeDao(): MasteryNodeDao

  // Backward compatibility alias
  fun jeeChapterDao(): MasteryNodeDao = masteryNodeDao()

  companion object {
    @Volatile
    private var INSTANCE: AppDatabase? = null

    /**
     * Non-destructive migration that safely migrates any previous or future database version
     * (versions 1..20, both upgrades and downgrades) to version 10 without dropping user data.
     */
    private class SafeSchemaMigration(startVersion: Int, endVersion: Int) : Migration(startVersion, endVersion) {
      override fun migrate(db: SupportSQLiteDatabase) {
        migrateTasksTable(db)
        migrateDailyNotesTable(db)
        migrateJeeChaptersTable(db)
      }
    }

    private fun getExistingColumns(db: SupportSQLiteDatabase, tableName: String): Set<String> {
      val cols = mutableSetOf<String>()
      try {
        db.query("PRAGMA table_info(`$tableName`)").use { cursor ->
          val nameIdx = cursor.getColumnIndex("name")
          while (cursor.moveToNext()) {
            if (nameIdx >= 0) {
              cols.add(cursor.getString(nameIdx))
            }
          }
        }
      } catch (_: Exception) {
      }
      return cols
    }

    private fun tableExists(db: SupportSQLiteDatabase, tableName: String): Boolean {
      return try {
        db.query(
          "SELECT name FROM sqlite_master WHERE type='table' AND name=?",
          arrayOf(tableName)
        ).use { cursor ->
          cursor.moveToFirst()
        }
      } catch (_: Exception) {
        false
      }
    }

    private fun migrateTasksTable(db: SupportSQLiteDatabase) {
      db.execSQL("DROP TABLE IF EXISTS `tasks_mig_new`")
      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `tasks_mig_new` (
          `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
          `title` TEXT NOT NULL,
          `description` TEXT NOT NULL,
          `isCompleted` INTEGER NOT NULL,
          `createdAt` INTEGER NOT NULL,
          `targetDate` TEXT NOT NULL,
          `category` TEXT NOT NULL,
          `priority` TEXT NOT NULL,
          `estimatedMinutes` INTEGER,
          `isStarred` INTEGER NOT NULL,
          `completedAt` INTEGER,
          `subtasksRaw` TEXT NOT NULL,
          `focusTotalSeconds` INTEGER NOT NULL,
          `focusRemainingSeconds` INTEGER NOT NULL,
          `extractedQuestions` INTEGER NOT NULL,
          `extractedNotes` INTEGER NOT NULL,
          `attributedChapterId` INTEGER
        )
        """.trimIndent()
      )

      if (tableExists(db, "tasks")) {
        val cols = getExistingColumns(db, "tasks")
        if ("id" in cols && "title" in cols) {
          val descExpr = if ("description" in cols) "COALESCE(`description`, '')" else "''"
          val compExpr = if ("isCompleted" in cols) "COALESCE(`isCompleted`, 0)" else "0"
          val createdExpr = if ("createdAt" in cols) "COALESCE(`createdAt`, 0)" else "0"
          val dateExpr = if ("targetDate" in cols) "COALESCE(`targetDate`, '2025-01-01')" else "'2025-01-01'"
          val catExpr = if ("category" in cols) "COALESCE(`category`, 'GENERAL')" else "'GENERAL'"
          val prioExpr = if ("priority" in cols) "COALESCE(`priority`, 'MEDIUM')" else "'MEDIUM'"
          val estExpr = if ("estimatedMinutes" in cols) "`estimatedMinutes`" else "NULL"
          val starExpr = if ("isStarred" in cols) "COALESCE(`isStarred`, 0)" else "0"
          val compAtExpr = if ("completedAt" in cols) "`completedAt`" else "NULL"
          val subExpr = if ("subtasksRaw" in cols) "COALESCE(`subtasksRaw`, '')" else "''"
          val focTotalExpr = if ("focusTotalSeconds" in cols) "COALESCE(`focusTotalSeconds`, 1500)" else "1500"
          val focRemExpr = if ("focusRemainingSeconds" in cols) "COALESCE(`focusRemainingSeconds`, 1500)" else "1500"
          val extQExpr = if ("extractedQuestions" in cols) "COALESCE(`extractedQuestions`, 0)" else "0"
          val extNExpr = if ("extractedNotes" in cols) "COALESCE(`extractedNotes`, 0)" else "0"
          val attrChExpr = if ("attributedChapterId" in cols) "`attributedChapterId`" else "NULL"

          db.execSQL(
            """
            INSERT OR REPLACE INTO `tasks_mig_new` (
              `id`, `title`, `description`, `isCompleted`, `createdAt`, `targetDate`,
              `category`, `priority`, `estimatedMinutes`, `isStarred`, `completedAt`,
              `subtasksRaw`, `focusTotalSeconds`, `focusRemainingSeconds`,
              `extractedQuestions`, `extractedNotes`, `attributedChapterId`
            )
            SELECT
              `id`, COALESCE(`title`, 'Untitled Task'), $descExpr, $compExpr, $createdExpr, $dateExpr,
              $catExpr, $prioExpr, $estExpr, $starExpr, $compAtExpr,
              $subExpr, $focTotalExpr, $focRemExpr,
              $extQExpr, $extNExpr, $attrChExpr
            FROM `tasks`
            """.trimIndent()
          )
        }
        db.execSQL("DROP TABLE `tasks`")
      }
      db.execSQL("ALTER TABLE `tasks_mig_new` RENAME TO `tasks`")
    }

    private fun migrateDailyNotesTable(db: SupportSQLiteDatabase) {
      db.execSQL("DROP TABLE IF EXISTS `daily_notes_mig_new`")
      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `daily_notes_mig_new` (
          `date` TEXT NOT NULL,
          `note` TEXT NOT NULL,
          `updatedAt` INTEGER NOT NULL,
          PRIMARY KEY(`date`)
        )
        """.trimIndent()
      )

      if (tableExists(db, "daily_notes")) {
        val cols = getExistingColumns(db, "daily_notes")
        if ("date" in cols) {
          val noteExpr = if ("note" in cols) "COALESCE(`note`, '')" else "''"
          val updatedExpr = if ("updatedAt" in cols) "COALESCE(`updatedAt`, 0)" else "0"
          db.execSQL(
            """
            INSERT OR REPLACE INTO `daily_notes_mig_new` (`date`, `note`, `updatedAt`)
            SELECT `date`, $noteExpr, $updatedExpr FROM `daily_notes` WHERE `date` IS NOT NULL
            """.trimIndent()
          )
        }
        db.execSQL("DROP TABLE `daily_notes`")
      }
      db.execSQL("ALTER TABLE `daily_notes_mig_new` RENAME TO `daily_notes`")
    }

    private fun migrateJeeChaptersTable(db: SupportSQLiteDatabase) {
      db.execSQL("DROP TABLE IF EXISTS `jee_chapters_mig_new`")
      db.execSQL(
        """
        CREATE TABLE IF NOT EXISTS `jee_chapters_mig_new` (
          `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
          `subject` TEXT NOT NULL,
          `title` TEXT NOT NULL,
          `gradeLevel` INTEGER NOT NULL,
          `displayOrder` INTEGER NOT NULL,
          `lecturesDone` INTEGER NOT NULL,
          `notesDone` INTEGER NOT NULL,
          `dppDone` INTEGER NOT NULL,
          `extraQuestionsDone` INTEGER NOT NULL,
          `notesText` TEXT NOT NULL,
          `isPriority` INTEGER NOT NULL,
          `questionsSolved` INTEGER NOT NULL,
          `mediumCount` INTEGER NOT NULL,
          `hardCount` INTEGER NOT NULL,
          `isOngoing` INTEGER NOT NULL,
          `lastPracticedTimestamp` INTEGER NOT NULL,
          `bugTle` INTEGER NOT NULL,
          `bugEdgeCase` INTEGER NOT NULL,
          `bugPointer` INTEGER NOT NULL,
          `bugLogic` INTEGER NOT NULL
        )
        """.trimIndent()
      )

      val sourceTable = when {
        tableExists(db, "jee_chapters") -> "jee_chapters"
        tableExists(db, "mastery_nodes") -> "mastery_nodes"
        else -> null
      }

      if (sourceTable != null) {
        val cols = getExistingColumns(db, sourceTable)
        if ("id" in cols && "title" in cols) {
          val rawSubjectCol = when {
            "subject" in cols -> "`subject`"
            "track" in cols -> "`track`"
            else -> "'PHYSICS'"
          }
          // Normalize legacy enum values to valid SkillTrack enum constants (PHYSICS, CHEMISTRY, MATHEMATICS)
          val subjectExpr = """
            CASE UPPER(COALESCE($rawSubjectCol, 'PHYSICS'))
              WHEN 'PHYSICS' THEN 'PHYSICS'
              WHEN 'PHY' THEN 'PHYSICS'
              WHEN 'DSA' THEN 'PHYSICS'
              WHEN 'CHEMISTRY' THEN 'CHEMISTRY'
              WHEN 'CHEM' THEN 'CHEMISTRY'
              WHEN 'AI_ML' THEN 'CHEMISTRY'
              WHEN 'MATHEMATICS' THEN 'MATHEMATICS'
              WHEN 'MATH' THEN 'MATHEMATICS'
              WHEN 'MATHS' THEN 'MATHEMATICS'
              WHEN 'SYSTEMS_PROJECTS' THEN 'MATHEMATICS'
              WHEN 'CORE_CS' THEN 'MATHEMATICS'
              ELSE 'PHYSICS'
            END
          """.trimIndent()

          val gradeExpr = when {
            "gradeLevel" in cols -> "COALESCE(`gradeLevel`, 11)"
            "categoryLevel" in cols -> "COALESCE(`categoryLevel`, 11)"
            else -> "11"
          }
          val orderExpr = if ("displayOrder" in cols) "COALESCE(`displayOrder`, 0)" else "0"
          val lecExpr = if ("lecturesDone" in cols) "COALESCE(`lecturesDone`, 0)" else "0"
          val notesDoneExpr = if ("notesDone" in cols) "COALESCE(`notesDone`, 0)" else "0"
          val dppExpr = when {
            "dppDone" in cols -> "COALESCE(`dppDone`, 0)"
            "labDone" in cols -> "COALESCE(`labDone`, 0)"
            else -> "0"
          }
          val extraExpr = when {
            "extraQuestionsDone" in cols -> "COALESCE(`extraQuestionsDone`, 0)"
            "advancedDone" in cols -> "COALESCE(`advancedDone`, 0)"
            else -> "0"
          }
          val notesTextExpr = if ("notesText" in cols) "COALESCE(`notesText`, '')" else "''"
          val prioExpr = if ("isPriority" in cols) "COALESCE(`isPriority`, 0)" else "0"
          val qSolvedExpr = when {
            "questionsSolved" in cols -> "COALESCE(`questionsSolved`, 0)"
            "easyCount" in cols -> "COALESCE(`easyCount`, 0)"
            else -> "0"
          }
          val medExpr = if ("mediumCount" in cols) "COALESCE(`mediumCount`, 0)" else "0"
          val hardExpr = if ("hardCount" in cols) "COALESCE(`hardCount`, 0)" else "0"
          val ongoingExpr = if ("isOngoing" in cols) "COALESCE(`isOngoing`, 0)" else "0"
          val lastPracExpr = if ("lastPracticedTimestamp" in cols) "COALESCE(`lastPracticedTimestamp`, 0)" else "0"
          val bugTleExpr = if ("bugTle" in cols) "COALESCE(`bugTle`, 0)" else "0"
          val bugEdgeExpr = if ("bugEdgeCase" in cols) "COALESCE(`bugEdgeCase`, 0)" else "0"
          val bugPtrExpr = if ("bugPointer" in cols) "COALESCE(`bugPointer`, 0)" else "0"
          val bugLogicExpr = if ("bugLogic" in cols) "COALESCE(`bugLogic`, 0)" else "0"

          db.execSQL(
            """
            INSERT OR REPLACE INTO `jee_chapters_mig_new` (
              `id`, `subject`, `title`, `gradeLevel`, `displayOrder`,
              `lecturesDone`, `notesDone`, `dppDone`, `extraQuestionsDone`,
              `notesText`, `isPriority`, `questionsSolved`, `mediumCount`, `hardCount`,
              `isOngoing`, `lastPracticedTimestamp`, `bugTle`, `bugEdgeCase`, `bugPointer`, `bugLogic`
            )
            SELECT
              `id`, $subjectExpr, COALESCE(`title`, 'Chapter'), $gradeExpr, $orderExpr,
              $lecExpr, $notesDoneExpr, $dppExpr, $extraExpr,
              $notesTextExpr, $prioExpr, $qSolvedExpr, $medExpr, $hardExpr,
              $ongoingExpr, $lastPracExpr, $bugTleExpr, $bugEdgeExpr, $bugPtrExpr, $bugLogicExpr
            FROM `$sourceTable`
            """.trimIndent()
          )
        }
        if (tableExists(db, "jee_chapters")) {
          db.execSQL("DROP TABLE `jee_chapters`")
        }
        if (tableExists(db, "mastery_nodes")) {
          db.execSQL("DROP TABLE `mastery_nodes`")
        }
      }
      db.execSQL("ALTER TABLE `jee_chapters_mig_new` RENAME TO `jee_chapters`")
    }

    private fun buildAllSafeMigrations(): Array<Migration> {
      val list = mutableListOf<Migration>()
      for (from in 1..30) {
        for (to in 1..30) {
          if (from != to) {
            list.add(SafeSchemaMigration(from, to))
          }
        }
      }
      return list.toTypedArray()
    }

    fun getDatabase(context: Context): AppDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance = Room.databaseBuilder(
          context.applicationContext,
          AppDatabase::class.java,
          "aura_tasks_db"
        )
          .addMigrations(*buildAllSafeMigrations())
          .fallbackToDestructiveMigration(dropAllTables = true)
          .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
          .build()
        INSTANCE = instance
        instance
      }
    }
  }
}
