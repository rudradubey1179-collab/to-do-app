package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.data.model.Task

object TaskNotificationHelper {

  const val OVERDUE_CHANNEL_ID = "aura_overdue_tasks_channel"
  private const val OVERDUE_NOTIFICATION_ID = 2002

  fun createNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel = NotificationChannel(
        OVERDUE_CHANNEL_ID,
        "Study & Schedule Reminders",
        NotificationManager.IMPORTANCE_DEFAULT
      ).apply {
        description = "Rich notifications for scheduled tasks, JEE checkpoints, and pending reviews"
        enableVibration(true)
        setShowBadge(true)
      }
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      manager?.createNotificationChannel(channel)
    }
  }

  fun notifyOverdueTasks(context: Context, overdueTasks: List<Task>) {
    if (overdueTasks.isEmpty()) return

    // Verify notification permission on Android 13+
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }

    createNotificationChannel(context)

    val count = overdueTasks.size
    val firstTask = overdueTasks.first()
    val title = if (count == 1) {
      "Study Action Required • ${firstTask.title}"
    } else {
      "$count Study Tasks Ready for Review"
    }

    val content = if (count == 1) {
      "Scheduled for ${firstTask.targetDate} (${firstTask.estimatedMinutes}m session). Tap to start focus or reschedule."
    } else {
      "\"${firstTask.title}\" and ${count - 1} more items need attention."
    }

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    val pendingIntent = PendingIntent.getActivity(
      context,
      0,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val builder = NotificationCompat.Builder(context, OVERDUE_CHANNEL_ID)
      .setSmallIcon(android.R.drawable.ic_popup_reminder)
      .setColor(0xFF38BDF8.toInt())
      .setSubText("AURA STUDY PLANNER")
      .setContentTitle(title)
      .setContentText(content)
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setContentIntent(pendingIntent)
      .setAutoCancel(true)
      .addAction(
        android.R.drawable.ic_menu_my_calendar,
        "Review Schedule",
        pendingIntent
      )

    if (count == 1) {
      builder.setStyle(
        NotificationCompat.BigTextStyle()
          .setBigContentTitle(title)
          .bigText(content)
          .setSummaryText("${firstTask.category} • ${firstTask.estimatedMinutes} min")
      )
    } else {
      val inboxStyle = NotificationCompat.InboxStyle()
        .setBigContentTitle(title)
        .setSummaryText("$count pending tasks")
      overdueTasks.take(5).forEach { task ->
        inboxStyle.addLine("• ${task.title} (${task.estimatedMinutes}m)")
      }
      if (count > 5) {
        inboxStyle.addLine("+ ${count - 5} more scheduled tasks")
      }
      builder.setStyle(inboxStyle)
    }

    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    manager?.notify(OVERDUE_NOTIFICATION_ID, builder.build())
  }

  fun cancelOverdueNotification(context: Context) {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    manager?.cancel(OVERDUE_NOTIFICATION_ID)
  }
}
