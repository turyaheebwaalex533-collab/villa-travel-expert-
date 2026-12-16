package com.example.notifications

import android.util.Log
import com.example.data.ApplicationRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class VillaMessagingService : FirebaseMessagingService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onNewToken(token: String) {
    super.onNewToken(token)
    Log.d(TAG, "Refreshed FCM registration token")
    if (Firebase.auth.currentUser != null) {
      serviceScope.launch {
        ApplicationRepository(applicationContext).updateFcmToken(token = token)
      }
    }
  }

  override fun onMessageReceived(remoteMessage: RemoteMessage) {
    super.onMessageReceived(remoteMessage)
    val data = remoteMessage.data
    val type = data["type"].orEmpty().lowercase()
    val isInterview = type.contains("interview") || data.containsKey("interviewSchedule")

    val jobTitle = data["jobTitle"].orEmpty()
    val status = data["status"].orEmpty()
    val interviewSchedule = data["interviewSchedule"].orEmpty()

    val title = data["title"]
      ?: remoteMessage.notification?.title
      ?: if (isInterview) {
        "Interview Scheduled • Villa Travel Expert"
      } else {
        "Visa Application Status Update"
      }

    val body = data["body"]
      ?: remoteMessage.notification?.body
      ?: buildString {
        if (jobTitle.isNotBlank()) append("$jobTitle: ")
        if (isInterview && interviewSchedule.isNotBlank()) {
          append("Interview scheduled for $interviewSchedule.")
        } else if (status.isNotBlank()) {
          append("Status updated to $status.")
        } else {
          append("Open Villa Travel Expert to view your latest visa processing update.")
        }
      }

    val notifId = (data["applicationId"] ?: remoteMessage.messageId ?: title).hashCode()
    NotificationHelper.showStatusOrInterviewNotification(
      context = applicationContext,
      title = title,
      message = body,
      isInterview = isInterview,
      notificationId = notifId,
    )
  }

  override fun onDestroy() {
    serviceScope.cancel()
    super.onDestroy()
  }

  private companion object {
    const val TAG = "VillaMessagingService"
  }
}
