
package com.college.portal.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.college.portal.R
import com.college.portal.databinding.FragmentHomeBinding
import com.college.portal.network.RetrofitClient
import com.college.portal.util.DemoDataProvider
import com.college.portal.util.GlassEffectHelper
import com.college.portal.util.SessionManager
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        GlassEffectHelper.applyGlassBlur(binding.glassBlurLayer, 28f, 28f)

        val sessionManager = SessionManager(requireContext())
        val isGuest = sessionManager.isGuest()
        val student = sessionManager.getStudent()

        if (isGuest) {
            binding.tvWelcomeName.text = "Welcome, Guest Visitor"
            binding.tvHeaderMeta.text =
                "Public Access • Schedule & Results Enabled"
            binding.tvHeaderInitials.text = "GV"
        } else {
            binding.tvWelcomeName.text = "Welcome, ${student.fullName}"
            binding.tvHeaderMeta.text =
                "ID: ${student.studentId} • ${student.groupStream}"

            val initials = student.fullName.split(" ")
                .mapNotNull { it.firstOrNull()?.toString() }
                .take(2)
                .joinToString("")
                .uppercase()

            binding.tvHeaderInitials.text = initials.ifEmpty { "ST" }
        }

        val dateFormat = SimpleDateFormat(
            "EEEE, MMM dd, yyyy",
            Locale.getDefault()
        )
        binding.tvHeaderDate.text = dateFormat.format(Date())

        if (!student.photoUrl.isNullOrBlank()) {
            Glide.with(this)
                .load(student.photoUrl)
                .circleCrop()
                .into(binding.ivHeaderAvatar)
        }

        binding.cardAboutCollege.setOnClickListener {
            openActivityDetail("about_college")
        }

        binding.cardBncc.setOnClickListener {
            openActivityDetail("bncc")
        }

        binding.cardRoverScout.setOnClickListener {
            openActivityDetail("rover_scout")
        }

        binding.cardCampusGallery.setOnClickListener {
            openActivityDetail("campus_gallery")
        }

        binding.tvViewAllSchedule.setOnClickListener {
            (activity as? MainActivity)?.selectTab(R.id.nav_schedule)
        }

        binding.tvViewAllNotices.setOnClickListener {
            (activity as? MainActivity)?.selectTab(R.id.nav_notices)
        }

        loadDashboardSummaries(student.groupStream)
    }

    private fun openActivityDetail(slug: String) {
        val intent = Intent(
            requireContext(),
            ActivityDetailActivity::class.java
        ).apply {
            putExtra(ActivityDetailActivity.EXTRA_SLUG, slug)
        }

        startActivity(intent)
    }

    private fun loadDashboardSummaries(groupStream: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val routines = if (RetrofitClient.isSupabaseConfigured) {
                    RetrofitClient.supabaseService.getRoutines("eq.$groupStream")
                } else {
                    DemoDataProvider.getDemoRoutines(groupStream)
                }

                val todayName = SimpleDateFormat(
                    "EEEE",
                    Locale.ENGLISH
                ).format(Date())

                val todayClasses = routines.filter {
                    it.dayOfWeek.equals(todayName, ignoreCase = true)
                }.ifEmpty {
                    routines.take(3)
                }

                binding.tvTodayScheduleContent.text =
                    if (todayClasses.isEmpty()) {
                        "No classes scheduled for today."
                    } else {
                        todayClasses.joinToString("\n") {
                            "• ${it.timeSlot}: ${it.subjectName} (${it.roomNumber})"
                        }
                    }

                val notices = if (RetrofitClient.isSupabaseConfigured) {
                    RetrofitClient.supabaseService.getNotices()
                } else {
                    DemoDataProvider.getDemoNotices()
                }

                binding.tvLatestNoticeContent.text =
                    if (notices.isEmpty()) {
                        "No recent campus notices."
                    } else {
                        notices.take(2).joinToString("\n\n") {
                            "📌 ${it.title}\n${it.body.take(90)}..."
                        }
                    }

            } catch (e: Exception) {
                binding.tvTodayScheduleContent.text =
                    "Unable to sync schedule right now."

                binding.tvLatestNoticeContent.text =
                    "Unable to sync notices right now."
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
