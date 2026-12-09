
package com.college.portal.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Button
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.college.portal.R
import com.college.portal.databinding.FragmentHomeBinding
import com.college.portal.data.SupabaseRepository
import com.college.portal.util.GlassEffectHelper
import com.college.portal.util.SessionManager
import com.college.portal.util.MediaUrlResolver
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
        addCampusLinks()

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
                .load(MediaUrlResolver.direct(student.photoUrl.orEmpty()))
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
        loadCollegeContent()
    }


    private fun addCampusLinks() {
        val container = (binding.root as? android.view.ViewGroup)?.getChildAt(0) as? LinearLayout ?: return
        if (container.findViewWithTag<View>("campus_links") != null) return
        val heading = TextView(requireContext()).apply {
            text = "Campus Updates"; textSize = 18f; setTextColor(0xFF17243A.toInt()); setTypeface(null, android.graphics.Typeface.BOLD)
            setPadding(20, 22, 20, 8)
        }
        container.addView(heading)
        val row = LinearLayout(requireContext()).apply { orientation = LinearLayout.HORIZONTAL; setPadding(12, 0, 12, 8); tag = "campus_links" }
        fun link(label: String, slug: String) {
            val b = Button(requireContext()).apply { text = label; isAllCaps = false; setOnClickListener { openActivityDetail(slug) } }
            row.addView(b, LinearLayout.LayoutParams(0, 48, 1f).apply { setMargins(5, 0, 5, 0) })
        }
        link("News", "news"); link("Events", "events")
        container.addView(row)
        val directory = Button(requireContext()).apply {
            text = "Campus Directory  •  Teachers / BNCC / Scouts"
            isAllCaps = false
            setTextColor(0xFFFFFFFF.toInt())
            backgroundTintList = android.content.res.ColorStateList.valueOf(0xFF173B62.toInt())
            setOnClickListener { startActivity(Intent(requireContext(), DirectoryActivity::class.java)) }
        }
        container.addView(directory, LinearLayout.LayoutParams(-1, 50).apply { setMargins(16, 4, 16, 8) })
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

    private fun loadCollegeContent() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val token = SessionManager(requireContext()).accessToken().takeIf { it.isNotBlank() }
                val rows = SupabaseRepository.getTableRows("site_settings", token)
                val settings = (0 until rows.length()).mapNotNull { i ->
                    val row = rows.optJSONObject(i) ?: return@mapNotNull null
                    row.optString("key").takeIf { it.isNotBlank() }?.let { it to row.optString("value").takeUnless { v -> v == "null" }.orEmpty() }
                }.toMap()
                settings["college_name"]?.takeIf { it.isNotBlank() }?.let { binding.tvCollegeName.text = it }
                settings["college_tagline"]?.takeIf { it.isNotBlank() }?.let { binding.tvCollegeTagline.text = it }
            } catch (_: Exception) {
                // Keep the bundled institutional text if public settings are unavailable.
            }
        }
    }

    private fun loadDashboardSummaries(groupStream: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val token = SessionManager(requireContext()).accessToken().takeIf { it.isNotBlank() }
                val routines = SupabaseRepository.getRoutines(groupStream.ifBlank { "Science" }, token)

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
                            "${it.timeSlot}: ${it.subjectName} (${it.roomNumber})"
                        }
                    }

                val notices = SupabaseRepository.getNotices(token)

                binding.tvLatestNoticeContent.text =
                    if (notices.isEmpty()) {
                        "No recent campus notices."
                    } else {
                        notices.take(2).joinToString("\n\n") {
                            "${it.title}\n${it.body.take(90)}"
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
