package com.college.portal.model

import com.google.gson.annotations.SerializedName

data class Student(
    val id: String? = null,
    @SerializedName("student_id") val studentId: String,
    @SerializedName("password_hash") val passwordHash: String? = null,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("group_stream") val groupStream: String,
    @SerializedName("session_year") val sessionYear: String,
    @SerializedName("class_year") val classYear: String? = "HSC 2nd Year",
    val phone: String? = "",
    @SerializedName("blood_group") val bloodGroup: String? = "",
    @SerializedName("photo_url") val photoUrl: String? = ""
)

data class AdminUser(
    val id: String? = null,
    @SerializedName("admin_username") val adminUsername: String,
    @SerializedName("password_hash") val passwordHash: String? = null,
    @SerializedName("full_name") val fullName: String,
    val role: String? = "Super Admin"
)

data class NewNoticeRequest(
    val title: String,
    val category: String,
    val body: String,
    @SerializedName("target_group") val targetGroup: String = "ALL",
    @SerializedName("attachment_url") val attachmentUrl: String? = null,
    @SerializedName("attachment_type") val attachmentType: String = "NONE"
)

data class NewRoutineRequest(
    @SerializedName("group_stream") val groupStream: String,
    @SerializedName("day_of_week") val dayOfWeek: String,
    @SerializedName("period_number") val periodNumber: Int,
    @SerializedName("time_slot") val timeSlot: String,
    @SerializedName("subject_name") val subjectName: String,
    @SerializedName("teacher_name") val teacherName: String,
    @SerializedName("room_number") val roomNumber: String
)

data class NewStudentRequest(
    @SerializedName("student_id") val studentId: String,
    @SerializedName("password_hash") val passwordHash: String,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("group_stream") val groupStream: String,
    @SerializedName("session_year") val sessionYear: String,
    @SerializedName("class_year") val classYear: String = "HSC 2nd Year",
    val phone: String = "",
    @SerializedName("blood_group") val bloodGroup: String = "",
    @SerializedName("photo_url") val photoUrl: String = ""
)

data class RoutineItem(
    val id: String? = null,
    @SerializedName("group_stream") val groupStream: String,
    @SerializedName("day_of_week") val dayOfWeek: String,
    @SerializedName("period_number") val periodNumber: Int,
    @SerializedName("time_slot") val timeSlot: String,
    @SerializedName("subject_name") val subjectName: String,
    @SerializedName("teacher_name") val teacherName: String,
    @SerializedName("room_number") val roomNumber: String
)

data class NoticeItem(
    val id: String? = null,
    val title: String,
    val category: String? = "Academic",
    val body: String,
    @SerializedName("target_group") val targetGroup: String? = "ALL",
    @SerializedName("attachment_url") val attachmentUrl: String? = null,
    @SerializedName("attachment_type") val attachmentType: String? = "NONE",
    @SerializedName("published_at") val publishedAt: String? = ""
)

data class CollegeActivity(
    val id: String? = null,
    val slug: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val history: String? = "",
    val achievements: String? = "",
    @SerializedName("image_urls") val imageUrls: List<String>? = emptyList()
)

// Google Apps Script Dynamic Result Models
data class ResultApiResponse(
    val success: Boolean,
    val message: String? = null,
    val data: StudentResultData? = null
)

data class SheetListResponse(
    val success: Boolean,
    val sheets: List<String>? = emptyList()
)

data class StudentResultData(
    @SerializedName("exam_sheet") val examSheet: String? = "",
    val roll: String,
    val name: String,
    val group: String,
    val session: String? = "",
    val total: String,
    @SerializedName("gpa_without_4th") val gpaWithout4th: String? = "",
    val gpa: String,
    val status: String,
    val subjects: List<SubjectMark> = emptyList()
)

data class SubjectMark(
    val name: String,
    val mark: String,
    val grade: String,
    @SerializedName("is_optional") val isOptional: Boolean = false
)
