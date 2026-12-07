package com.college.portal.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.college.portal.R
import com.college.portal.ui.LoginActivity
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.college.portal.data.SupabaseRepository
import com.college.portal.util.SessionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject
import android.util.Log

class CollegeMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val access = SessionManager(this).accessToken()
        if (access.isNotBlank()) CoroutineScope(Dispatchers.IO).launch {
            try { SupabaseRepository.invokeFunction("register-device", access, JSONObject().put("fcm_token", token).put("platform", "android")) }
            catch (e: Exception) { Log.w("CollegeMessaging", "Token refresh registration failed", e) }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: "Fulbariya College"
        val body = message.notification?.body ?: message.data["body"] ?: "You have a new update."
        val channelId = "college_updates"
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "College Updates", NotificationManager.IMPORTANCE_HIGH).apply { description = "Official college notices and updates" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val intent = Intent(this, LoginActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP }
        val pending = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_college_logo).setContentTitle(title).setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body)).setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH).setContentIntent(pending).build()
        try { NotificationManagerCompat.from(this).notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification) }
        catch (e: SecurityException) { Log.w("CollegeMessaging", "Notification permission is not granted", e) }
    }
}
