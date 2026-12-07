package com.college.portal.util

import android.content.Context
import android.content.SharedPreferences
import com.college.portal.Constants
import com.college.portal.model.Student

class SessionManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)

    fun saveStudentSession(student: Student) {
        prefs.edit().apply {
            putBoolean(Constants.KEY_IS_LOGGED_IN, true)
            putBoolean(Constants.KEY_IS_GUEST, false)
            putString(Constants.KEY_STUDENT_ID, student.studentId)
            putString(Constants.KEY_FULL_NAME, student.fullName)
            putString(Constants.KEY_GROUP_STREAM, student.groupStream)
            putString(Constants.KEY_SESSION_YEAR, student.sessionYear)
            putString(Constants.KEY_CLASS_YEAR, student.classYear ?: "HSC 2nd Year")
            putString(Constants.KEY_PHONE, student.phone ?: "")
            putString(Constants.KEY_BLOOD_GROUP, student.bloodGroup ?: "")
            putString(Constants.KEY_PHOTO_URL, student.photoUrl ?: "")
            apply()
        }
    }

    fun saveGuestSession() {
        prefs.edit().apply {
            putBoolean(Constants.KEY_IS_LOGGED_IN, true)
            putBoolean(Constants.KEY_IS_GUEST, true)
            putString(Constants.KEY_STUDENT_ID, "GUEST")
            putString(Constants.KEY_FULL_NAME, "Guest Visitor")
            putString(Constants.KEY_GROUP_STREAM, "Science")
            putString(Constants.KEY_SESSION_YEAR, "2025-2026")
            putString(Constants.KEY_CLASS_YEAR, "Visitor")
            putString(Constants.KEY_PHONE, "")
            putString(Constants.KEY_BLOOD_GROUP, "")
            putString(Constants.KEY_PHOTO_URL, "")
            apply()
        }
    }

    fun isGuest(): Boolean = prefs.getBoolean(Constants.KEY_IS_GUEST, false)

    fun isLoggedIn(): Boolean = prefs.getBoolean(Constants.KEY_IS_LOGGED_IN, false)

    fun getStudent(): Student {
        return Student(
            studentId = prefs.getString(Constants.KEY_STUDENT_ID, "2026101") ?: "2026101",
            fullName = prefs.getString(Constants.KEY_FULL_NAME, "Tanvir Ahmed") ?: "Tanvir Ahmed",
            groupStream = prefs.getString(Constants.KEY_GROUP_STREAM, "Science") ?: "Science",
            sessionYear = prefs.getString(Constants.KEY_SESSION_YEAR, "2025-2026") ?: "2025-2026",
            classYear = prefs.getString(Constants.KEY_CLASS_YEAR, "HSC 2nd Year") ?: "HSC 2nd Year",
            phone = prefs.getString(Constants.KEY_PHONE, "+8801711000001") ?: "",
            bloodGroup = prefs.getString(Constants.KEY_BLOOD_GROUP, "O+") ?: "O+",
            photoUrl = prefs.getString(Constants.KEY_PHOTO_URL, "") ?: ""
        )
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }
}
