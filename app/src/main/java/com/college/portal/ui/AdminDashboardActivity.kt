package com.college.portal.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.college.portal.databinding.ActivityAdminDashboardBinding
import com.college.portal.model.NewNoticeRequest
import com.college.portal.model.NewRoutineRequest
import com.college.portal.model.NewStudentRequest
import com.college.portal.network.RetrofitClient
import kotlinx.coroutines.launch

class AdminDashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminDashboardBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAdminDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val adminName = intent.getStringExtra("ADMIN_NAME") ?: "Super Admin"
        binding.tvAdminWelcome.text = "Logged in as $adminName"

        binding.btnAdminLogout.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        binding.btnPublishNotice.setOnClickListener {
            val title = binding.etNoticeTitle.text.toString().trim()
            val category = binding.etNoticeCategory.text.toString().trim().ifEmpty { "Academic" }
            val body = binding.etNoticeBody.text.toString().trim()
            val url = binding.etNoticeAttachmentUrl.text.toString().trim().ifEmpty { null }

            if (title.isEmpty() || body.isEmpty()) {
                Toast.makeText(this, "Enter notice title & body", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                try {
                    if (!RetrofitClient.isSupabaseConfigured) {
                        Toast.makeText(this@AdminDashboardActivity, "Demo Mode: Notice Published!", Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                    val req = NewNoticeRequest(
                        title = title,
                        category = category,
                        body = body,
                        attachmentUrl = url,
                        attachmentType = if (url != null) "IMAGE" else "NONE"
                    )
                    val res = RetrofitClient.supabaseService.createNotice(req)
                    if (res.isSuccessful) {
                        Toast.makeText(this@AdminDashboardActivity, "Notice Published!", Toast.LENGTH_SHORT).show()
                        binding.etNoticeTitle.text.clear()
                        binding.etNoticeBody.text.clear()
                    } else {
                        Toast.makeText(this@AdminDashboardActivity, "Failed: ${res.code()}", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@AdminDashboardActivity, "Error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        binding.btnAddRoutine.setOnClickListener {
            val group = binding.etRoutineGroup.text.toString().trim()
            val day = binding.etRoutineDay.text.toString().trim()
            val time = binding.etRoutineTime.text.toString().trim()
            val subject = binding.etRoutineSubject.text.toString().trim()
            val teacherRoom = binding.etRoutineTeacherRoom.text.toString().split("|")
            val teacher = teacherRoom.getOrNull(0)?.trim().orEmpty()
            val room = teacherRoom.getOrNull(1)?.trim().orEmpty().ifEmpty { "Room 101" }

            if (group.isEmpty() || day.isEmpty() || subject.isEmpty()) {
                Toast.makeText(this, "Fill group, day, and subject", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                try {
                    if (!RetrofitClient.isSupabaseConfigured) {
                        Toast.makeText(this@AdminDashboardActivity, "Demo Mode: Routine Saved!", Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                    val req = NewRoutineRequest(
                        groupStream = group,
                        dayOfWeek = day,
                        periodNumber = 1,
                        timeSlot = time.ifEmpty { "10:00 AM - 10:45 AM" },
                        subjectName = subject,
                        teacherName = teacher.ifEmpty { "Faculty Member" },
                        roomNumber = room
                    )
                    val res = RetrofitClient.supabaseService.createRoutine(req)
                    if (res.isSuccessful) {
                        Toast.makeText(this@AdminDashboardActivity, "Routine Added!", Toast.LENGTH_SHORT).show()
                        binding.etRoutineSubject.text.clear()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@AdminDashboardActivity, "Error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            }
        }

        binding.btnRegisterStudent.setOnClickListener {
            val roll = binding.etNewStudentRoll.text.toString().trim()
            val pass = binding.etNewStudentPass.text.toString().trim()
            val name = binding.etNewStudentName.text.toString().trim()
            val group = binding.etNewStudentGroup.text.toString().trim()
            val photo = binding.etNewStudentPhoto.text.toString().trim()

            if (roll.isEmpty() || pass.isEmpty() || name.isEmpty() || group.isEmpty()) {
                Toast.makeText(this, "Fill Roll, Password, Name & Group", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                try {
                    if (!RetrofitClient.isSupabaseConfigured) {
                        Toast.makeText(this@AdminDashboardActivity, "Demo Mode: Student Registered!", Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                    val req = NewStudentRequest(
                        studentId = roll,
                        passwordHash = pass,
                        fullName = name,
                        groupStream = group,
                        sessionYear = "2025-2026",
                        photoUrl = photo
                    )
                    val res = RetrofitClient.supabaseService.registerStudent(req)
                    if (res.isSuccessful) {
                        Toast.makeText(this@AdminDashboardActivity, "Student Added Successfully!", Toast.LENGTH_SHORT).show()
                        binding.etNewStudentRoll.text.clear()
                        binding.etNewStudentName.text.clear()
                    }
                } catch (e: Exception) {
                    Toast.makeText(this@AdminDashboardActivity, "Error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
