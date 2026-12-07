package com.college.portal.util

import android.content.Context
import android.content.SharedPreferences
import com.college.portal.Constants
import com.college.portal.model.Student

class SessionManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)

    fun saveStudentSession(student: Student, userId: String, accessToken: String, refreshToken: String) {
        prefs.edit().apply {
            putBoolean(Constants.KEY_IS_LOGGED_IN, true)
            putBoolean(Constants.KEY_IS_GUEST, false)
            putString(Constants.KEY_STUDENT_ID, student.studentId)
            putString(Constants.KEY_FULL_NAME, student.fullName)
            putString(Constants.KEY_GROUP_STREAM, student.groupStream)
            putString(Constants.KEY_SESSION_YEAR, student.sessionYear)
            putString(Constants.KEY_CLASS_YEAR, student.classYear ?: "HSC")
            putString(Constants.KEY_PHONE, student.phone ?: "")
            putString(Constants.KEY_BLOOD_GROUP, student.bloodGroup ?: "")
            putString(Constants.KEY_PHOTO_URL, student.photoUrl ?: "")
            putString(Constants.KEY_AUTH_USER_ID, userId)
            putString(Constants.KEY_ACCESS_TOKEN, accessToken)
            putString(Constants.KEY_REFRESH_TOKEN, refreshToken)
            putString(Constants.KEY_ROLE, "student")
            apply()
        }
    }

    fun saveAdminSession(name: String, userId: String, role: String, accessToken: String, refreshToken: String) {
        prefs.edit().apply {
            putBoolean(Constants.KEY_IS_LOGGED_IN, true)
            putBoolean(Constants.KEY_IS_GUEST, false)
            putString(Constants.KEY_FULL_NAME, name)
            putString(Constants.KEY_AUTH_USER_ID, userId)
            putString(Constants.KEY_ACCESS_TOKEN, accessToken)
            putString(Constants.KEY_REFRESH_TOKEN, refreshToken)
            putString(Constants.KEY_ROLE, role)
            apply()
        }
    }

    fun saveGuestSession() {
        prefs.edit().apply {
            putBoolean(Constants.KEY_IS_LOGGED_IN, true)
            putBoolean(Constants.KEY_IS_GUEST, true)
            putString(Constants.KEY_STUDENT_ID, "GUEST")
            putString(Constants.KEY_FULL_NAME, "Guest Visitor")
            putString(Constants.KEY_GROUP_STREAM, "")
            putString(Constants.KEY_SESSION_YEAR, "")
            putString(Constants.KEY_CLASS_YEAR, "Visitor")
            putString(Constants.KEY_PHONE, "")
            putString(Constants.KEY_BLOOD_GROUP, "")
            putString(Constants.KEY_PHOTO_URL, "")
            putString(Constants.KEY_ROLE, "guest")
            apply()
        }
    }

    fun isGuest() = prefs.getBoolean(Constants.KEY_IS_GUEST, false)
    fun isLoggedIn() = prefs.getBoolean(Constants.KEY_IS_LOGGED_IN, false)
    fun role() = prefs.getString(Constants.KEY_ROLE, "guest") ?: "guest"
    fun userId() = prefs.getString(Constants.KEY_AUTH_USER_ID, "") ?: ""
    fun accessToken() = prefs.getString(Constants.KEY_ACCESS_TOKEN, "") ?: ""
    fun refreshToken() = prefs.getString(Constants.KEY_REFRESH_TOKEN, "") ?: ""
    fun updateTokens(accessToken: String, refreshToken: String) { prefs.edit().putString(Constants.KEY_ACCESS_TOKEN, accessToken).putString(Constants.KEY_REFRESH_TOKEN, refreshToken).apply() }
    fun getStudent() = Student(
        studentId = prefs.getString(Constants.KEY_STUDENT_ID, "") ?: "",
        fullName = prefs.getString(Constants.KEY_FULL_NAME, "Guest Visitor") ?: "Guest Visitor",
        groupStream = prefs.getString(Constants.KEY_GROUP_STREAM, "") ?: "",
        sessionYear = prefs.getString(Constants.KEY_SESSION_YEAR, "") ?: "",
        classYear = prefs.getString(Constants.KEY_CLASS_YEAR, "") ?: "Visitor",
        phone = prefs.getString(Constants.KEY_PHONE, "") ?: "",
        bloodGroup = prefs.getString(Constants.KEY_BLOOD_GROUP, "") ?: "",
        photoUrl = prefs.getString(Constants.KEY_PHOTO_URL, "") ?: ""
    )
    fun savePendingRegistration(email: String, json: String) { prefs.edit().putString("pending_registration_email", email).putString("pending_registration_json", json).apply() }
    fun pendingRegistration(email: String): String? = if (prefs.getString("pending_registration_email", "") == email) prefs.getString("pending_registration_json", null) else null
    fun clearPendingRegistration() { prefs.edit().remove("pending_registration_email").remove("pending_registration_json").apply() }
    fun onboardingDone() = prefs.getBoolean(Constants.KEY_ONBOARDING_DONE, false)
    fun setOnboardingDone() { prefs.edit().putBoolean(Constants.KEY_ONBOARDING_DONE, true).apply() }
    fun clearSession() {
        prefs.edit().remove(Constants.KEY_IS_LOGGED_IN).remove(Constants.KEY_IS_GUEST)
            .remove(Constants.KEY_STUDENT_ID).remove(Constants.KEY_FULL_NAME).remove(Constants.KEY_GROUP_STREAM)
            .remove(Constants.KEY_SESSION_YEAR).remove(Constants.KEY_CLASS_YEAR).remove(Constants.KEY_PHONE)
            .remove(Constants.KEY_BLOOD_GROUP).remove(Constants.KEY_PHOTO_URL).remove(Constants.KEY_ACCESS_TOKEN)
            .remove(Constants.KEY_REFRESH_TOKEN).remove(Constants.KEY_AUTH_USER_ID).remove(Constants.KEY_ROLE).apply()
    }
}
