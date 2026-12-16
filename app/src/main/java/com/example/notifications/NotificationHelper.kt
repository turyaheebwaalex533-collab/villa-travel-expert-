package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {
  const val CHANNEL_VISA_STATUS = "visa_status_updates"
  const val CHANNEL_INTERVIEW_SCHEDULES = "interview_schedules"
  const val TOPIC_VISA_UPDATES = "visa_updates"

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    val statusChannel = NotificationChannel(
      CHANNEL_VISA_STATUS,
      "Visa Application Status Updates",
      NotificationManager.IMPORTANCE_HIGH,
    ).apply {
      description = "Real-time updates when your visa sponsorship moves through document review, embassy filing, or approval."
    }

    val interviewChannel = NotificationChannel(
      CHANNEL_INTERVIEW_SCHEDULES,
      "Embassy & Employer Interview Schedules",
      NotificationManager.IMPORTANCE_HIGH,
    ).apply {
      description = "Alerts for upcoming embassy biometrics appointments and employer interview schedules."
    }

    manager.createNotificationChannel(statusChannel)
    manager.createNotificationChannel(interviewChannel)
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
  }

  @SuppressLint("MissingPermission")
  fun showStatusOrInterviewNotification(
    context: Context,
    title: String,
    message: String,
    isInterview: Boolean,
    notificationId: Int = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
  ) {
    ensureChannels(context)
    if (!hasNotificationPermission(context)) return

    val launchIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      notificationId,
      launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val channelId = if (isInterview) CHANNEL_INTERVIEW_SCHEDULES else CHANNEL_VISA_STATUS
    val notification = NotificationCompat.Builder(context, channelId)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(title)
      .setContentText(message)
      .setStyle(NotificationCompat.BigTextStyle().bigText(message))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .build()

    NotificationManagerCompat.from(context).notify(notificationId, notification)
  }
}
