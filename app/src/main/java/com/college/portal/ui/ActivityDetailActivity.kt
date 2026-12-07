package com.college.portal.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.view.ViewGroup
import android.widget.TextView
import com.college.portal.adapter.ImageSliderAdapter
import com.college.portal.adapter.TeacherProfileAdapter
import com.college.portal.model.TeacherProfile
import com.college.portal.R
import com.college.portal.data.SupabaseRepository
import com.college.portal.databinding.ActivityDetailBinding
import com.college.portal.util.SessionManager
import kotlinx.coroutines.launch

class ActivityDetailActivity : AppCompatActivity() {
    companion object { const val EXTRA_SLUG = "extra_activity_slug" }
    private lateinit var binding: ActivityDetailBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.btnBackDetail.setOnClickListener { goHome() }
        load(intent.getStringExtra(EXTRA_SLUG) ?: "about_college")
    }
    private fun goHome() {
        startActivity(android.content.Intent(this, MainActivity::class.java)
            .putExtra("return_to_home", true)
            .addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP))
        finish()
    }

    override fun onBackPressed() { goHome() }

    private fun load(slug: String) {
        val title = when (slug) { "bncc" -> "BNCC"; "rover_scout" -> "Scouts"; "campus_gallery" -> "Campus Gallery"; "news" -> "Campus News"; "events" -> "Events"; else -> "About Fulbariya College" }
        binding.tvDetailTitle.text = title
        binding.tvDetailSubtitle.text = "Fulbaria College, Mymensingh • EIIN 111516"
        binding.tvDetailDescription.text = when (slug) {
            "about_college" -> "ফুলবাড়ীয়া কলেজ, ময়মনসিংহ। প্রতিষ্ঠাকাল: ১৯৭২। EIIN: 111516 • কলেজ কোড: 5215 • অধিভুক্তি: বাংলাদেশ জাতীয় বিশ্ববিদ্যালয়।"
            "bncc" -> "বাংলাদেশ ন্যাশনাল ক্যাডেট কোর—শৃঙ্খলা, নেতৃত্ব ও দেশসেবার চর্চা।"
            "rover_scout" -> "রোভার স্কাউট—সেবা, নেতৃত্ব ও দক্ষতা বিকাশের সহশিক্ষা কার্যক্রম।"
            "campus_gallery" -> "কলেজ ক্যাম্পাসের ছবি ও কার্যক্রম।"
            "news" -> "কলেজের সাম্প্রতিক সংবাদ।"
            else -> "কলেজের অনুষ্ঠান ও একাডেমিক ক্যালেন্ডার।"
        }
        binding.tvDetailHistory.text = ""
        binding.tvDetailAchievements.text = ""
        val table = when (slug) { "bncc" -> "bncc_members"; "rover_scout" -> "scouts_members"; "campus_gallery" -> "gallery"; "news" -> "news"; "events" -> "calendar_events"; "about_college" -> "departments"; else -> "departments" }
        lifecycleScope.launch {
            try {
                val token = SessionManager(this@ActivityDetailActivity).accessToken().takeIf { it.isNotBlank() }
                val rows = SupabaseRepository.getTableRows(table, token)
                val texts = (0 until rows.length()).map { i ->
                    val row = rows.getJSONObject(i)
                    val name = listOf("name", "title", "full_name", "department_name", "event_name").firstNotNullOfOrNull { k -> row.optString(k).takeIf { it.isNotBlank() && it != "null" } }.orEmpty()
                    val detail = listOf("description", "designation", "position", "details", "date", "summary", "content", "batch").firstNotNullOfOrNull { k -> row.optString(k).takeIf { it.isNotBlank() && it != "null" } }.orEmpty()
                    listOf(name, detail).filter { it.isNotBlank() }.joinToString("\n")
                }.filter { it.isNotBlank() }
                var content = texts.joinToString("\n\n")
                if (slug == "about_college") {
                    val heads = SupabaseRepository.getTableRows("department_heads", token)
                    val settings = SupabaseRepository.getTableRows("site_settings", token)
                    val principal = (0 until settings.length()).map { settings.getJSONObject(it) }.associate { it.optString("key") to it.optString("value") }
                    val principalText = listOf(principal["principal_name"], principal["principal_designation"]).filter { !it.isNullOrBlank() }.joinToString(" • ")
                    val headText = (0 until heads.length()).map { i -> val h = heads.getJSONObject(i); "${h.optString("department_name")}: ${h.optString("head_name")} ${h.optString("designation")}" }.joinToString("\n")
                    val collegeMeta = listOf(
                        principal["college_address"], principal["college_phone"], principal["college_email"],
                        principal["college_eiin"]?.let { "EIIN: $it" }, principal["college_code"]?.let { "College Code: $it" },
                        principal["college_established"]?.let { "Established: $it" }, principal["college_affiliation"]
                    ).filter { !it.isNullOrBlank() }.joinToString("\n")
                    content = listOf(content, principalText, headText, collegeMeta).filter { it.isNotBlank() }.joinToString("\n\n")
                }
                when (slug) {
                    "about_college" -> binding.tvDetailHistory.text = if (content.isBlank()) "Department information is not available." else content
                    "bncc", "rover_scout" -> binding.tvDetailHistory.text = if (content.isBlank()) "Member information is not currently available." else content
                    "campus_gallery" -> binding.tvDetailHistory.text = if (content.isBlank()) "No gallery items are currently available." else content
                    "news", "events" -> binding.tvDetailHistory.text = if (content.isBlank()) "No published items are currently available." else content
                }
                if (slug == "about_college") {
                    try {
                        val settingRows = SupabaseRepository.getTableRows("site_settings", token)
                        val settingMap = (0 until settingRows.length()).mapNotNull { i ->
                            val r = settingRows.optJSONObject(i) ?: return@mapNotNull null
                            r.optString("key").takeIf { it.isNotBlank() }?.let { it to r.optString("value").takeUnless { v -> v == "null" }.orEmpty() }
                        }.toMap()
                        settingMap["college_about"]?.takeIf { it.isNotBlank() }?.let { binding.tvDetailDescription.text = it }
                        val teacherRows = SupabaseRepository.getTableRows("teacher_profiles", token)
                        val teachers = (0 until teacherRows.length()).mapNotNull { i ->
                            val t = teacherRows.optJSONObject(i) ?: return@mapNotNull null
                            if (t.has("is_active") && !t.optBoolean("is_active", true)) return@mapNotNull null
                            val name = t.optString("full_name").takeIf { it.isNotBlank() && it != "null" } ?: return@mapNotNull null
                            TeacherProfile(
                                id = t.optLong("id"), fullName = name,
                                designation = t.optString("designation").takeUnless { it == "null" }.orEmpty(),
                                department = t.optString("department").takeUnless { it == "null" }.orEmpty(),
                                qualification = t.optString("qualification").takeUnless { it == "null" }.orEmpty(),
                                subject = t.optString("subject").takeUnless { it == "null" }.orEmpty(),
                                phone = t.optString("phone").takeUnless { it == "null" }.orEmpty(),
                                email = t.optString("email").takeUnless { it == "null" }.orEmpty(),
                                imageUrl = t.optString("image_url").takeUnless { it == "null" }.orEmpty(),
                                sortOrder = t.optInt("sort_order", 0)
                            )
                        }.sortedWith(compareBy<TeacherProfile> { it.sortOrder }.thenBy { it.fullName }).toMutableList()
                        // Existing department-head records are also shown until the full teacher directory is populated.
                        val headRows = SupabaseRepository.getTableRows("department_heads", token)
                        for (i in 0 until headRows.length()) {
                            val h = headRows.optJSONObject(i) ?: continue
                            if (!h.optBoolean("is_active", true)) continue
                            val name = h.optString("head_name").takeIf { it.isNotBlank() && it != "null" } ?: continue
                            if (teachers.any { it.fullName.equals(name, ignoreCase = true) }) continue
                            teachers.add(TeacherProfile(
                                id = -h.optLong("id", i.toLong() + 1), fullName = name,
                                designation = h.optString("designation").takeUnless { it == "null" }.orEmpty(),
                                department = h.optString("department_name").takeUnless { it == "null" }.orEmpty(),
                                qualification = "", subject = "",
                                phone = h.optString("phone").takeUnless { it == "null" }.orEmpty(),
                                email = h.optString("email").takeUnless { it == "null" }.orEmpty(),
                                imageUrl = h.optString("image_url").takeUnless { it == "null" }.orEmpty(),
                                sortOrder = h.optInt("sort_order", 0)
                            ))
                        }
                        val principalName = settingMap["principal_name"].orEmpty()
                        val principalPhoto = settingMap["principal_photo_url"].orEmpty()
                        if (principalName.isNotBlank() && principalPhoto.startsWith("https://")) {
                            teachers.add(0, TeacherProfile(
                                id = -1L, fullName = principalName,
                                designation = settingMap["principal_designation"].orEmpty().ifBlank { "অধ্যক্ষ" },
                                department = "কলেজ প্রশাসন", qualification = "", subject = "",
                                phone = settingMap["principal_phone"].orEmpty(), email = settingMap["principal_email"].orEmpty(),
                                imageUrl = principalPhoto, sortOrder = -1
                            ))
                        }
                        if (teachers.isNotEmpty()) {
                            binding.layoutTeacherProfiles.visibility = android.view.View.VISIBLE
                            binding.tvProfileCarouselTitle.text = "Our Teachers & Department Heads"
                            binding.vpTeacherProfiles.adapter = TeacherProfileAdapter(teachers)
                            binding.vpTeacherProfiles.offscreenPageLimit = 1
                        } else {
                            binding.layoutTeacherProfiles.visibility = android.view.View.GONE
                        }
                    } catch (_: Exception) {
                        binding.layoutTeacherProfiles.visibility = android.view.View.GONE
                    }
                } else if (slug == "bncc" || slug == "rover_scout") {
                    val profiles = (0 until rows.length()).mapNotNull { i ->
                        val r = rows.optJSONObject(i) ?: return@mapNotNull null
                        if (!r.optBoolean("is_active", true)) return@mapNotNull null
                        val name = r.optString("name").takeIf { it.isNotBlank() && it != "null" } ?: return@mapNotNull null
                        TeacherProfile(
                            id = r.optLong("id"), fullName = name,
                            designation = r.optString("designation").takeUnless { it == "null" }.orEmpty(),
                            department = if (slug == "bncc") "BNCC" else "Rover Scouts",
                            qualification = "", subject = r.optString("batch").takeUnless { it == "null" }.orEmpty(),
                            phone = r.optString("phone").takeUnless { it == "null" }.orEmpty(), email = "",
                            imageUrl = r.optString("image_url").takeUnless { it == "null" }.orEmpty(),
                            sortOrder = r.optInt("sort_order", 0)
                        )
                    }.sortedWith(compareBy<TeacherProfile> { it.sortOrder }.thenBy { it.fullName })
                    if (profiles.isNotEmpty()) {
                        binding.layoutTeacherProfiles.visibility = android.view.View.VISIBLE
                        binding.tvProfileCarouselTitle.text = if (slug == "bncc") "BNCC Members" else "Rover Scouts Members"
                        binding.vpTeacherProfiles.adapter = TeacherProfileAdapter(profiles)
                        binding.vpTeacherProfiles.offscreenPageLimit = 1
                    } else binding.layoutTeacherProfiles.visibility = android.view.View.GONE
                }
                val images = mutableListOf<String>()
                for (i in 0 until rows.length()) {
                    val row = rows.optJSONObject(i) ?: continue
                    var imageUrl: String? = null
                    for (key in arrayOf("image_url", "photo_url", "url", "media_url")) {
                        val candidate: String = row.optString(key)
                        if (candidate.startsWith("https://")) { imageUrl = candidate; break }
                    }
                    if (imageUrl != null) images.add(imageUrl)
                }
                if (images.isNotEmpty()) binding.vpActivityImages.adapter = ImageSliderAdapter(images)
            } catch (e: Exception) {
                binding.tvDetailHistory.text = "তথ্য লোড করা যায়নি: ${e.message ?: "Backend unavailable"}"
            }
        }
    }
}
