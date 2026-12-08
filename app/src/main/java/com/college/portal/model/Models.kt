package com.college.portal.model

data class Student(
    val id: String? = null,
    val studentId: String,
    val fullName: String,
    val groupStream: String,
    val sessionYear: String,
    val classYear: String? = "",
    val phone: String? = "",
    val bloodGroup: String? = "",
    val photoUrl: String? = ""
)

data class RoutineItem(
    val id: String? = null,
    val groupStream: String,
    val dayOfWeek: String,
    val periodNumber: Int,
    val timeSlot: String,
    val subjectName: String,
    val teacherName: String,
    val roomNumber: String
)

data class NoticeItem(
    val id: String? = null,
    val title: String,
    val category: String? = "Academic",
    val body: String,
    val targetGroup: String? = "ALL",
    val attachmentUrl: String? = null,
    val attachmentType: String? = "NONE",
    val publishedAt: String? = ""
)

data class StudentResultData(
    val examSheet: String? = "",
    val roll: String,
    val name: String,
    val group: String,
    val session: String? = "",
    val total: String,
    val gpaWithout4th: String? = "",
    val gpa: String,
    val status: String,
    val subjects: List<SubjectMark> = emptyList()
)

data class SubjectMark(
    val name: String,
    val mark: String,
    val grade: String,
    val isOptional: Boolean = false,
    val paperOne: String = "",
    val paperTwo: String = "",
    val gradePoint: String = ""
)


data class TeacherProfile(
    val id: Long,
    val fullName: String,
    val designation: String,
    val department: String,
    val qualification: String,
    val subject: String,
    val phone: String,
    val email: String,
    val imageUrl: String,
    val sortOrder: Int = 0
)
