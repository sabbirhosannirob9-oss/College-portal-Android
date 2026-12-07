package com.college.portal

object Constants {
    // =========================================================================
    // REPLACE THESE PLACEHOLDERS WITH YOUR LIVE BACKEND CREDENTIALS
    // =========================================================================
    const val SUPABASE_URL = "https://YOUR_SUPABASE_PROJECT_ID.supabase.co"
    const val SUPABASE_ANON_KEY = "YOUR_SUPABASE_ANON_KEY"
    const val GOOGLE_SCRIPT_URL = "https://script.google.com/macros/s/YOUR_GOOGLE_SCRIPT_DEPLOYMENT_ID/exec"

    // SharedPreferences Keys
    const val PREFS_NAME = "college_portal_session"
    const val KEY_IS_LOGGED_IN = "is_logged_in"
    const val KEY_IS_GUEST = "is_guest"
    const val KEY_STUDENT_ID = "student_id"
    const val KEY_FULL_NAME = "full_name"
    const val KEY_GROUP_STREAM = "group_stream"
    const val KEY_SESSION_YEAR = "session_year"
    const val KEY_CLASS_YEAR = "class_year"
    const val KEY_PHONE = "phone"
    const val KEY_BLOOD_GROUP = "blood_group"
    const val KEY_PHOTO_URL = "photo_url"
}
