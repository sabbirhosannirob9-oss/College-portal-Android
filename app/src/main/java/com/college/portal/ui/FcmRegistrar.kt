package com.college.portal.ui

import android.content.Context
import android.util.Log
import com.college.portal.data.SupabaseRepository
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject

object FcmRegistrar {
    fun register(context: Context, accessToken: String) {
        if (accessToken.isBlank()) return
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            CoroutineScope(Dispatchers.IO).launch {
                try { SupabaseRepository.invokeFunction("register-device", accessToken, JSONObject().put("fcm_token", token).put("platform", "android")) }
                catch (e: Exception) { Log.w("FcmRegistrar", "Device token registration failed", e) }
            }
        }.addOnFailureListener { Log.w("FcmRegistrar", "Could not get FCM token", it) }
    }
}
