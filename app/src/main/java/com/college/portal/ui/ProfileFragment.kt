package com.college.portal.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.appcompat.app.AppCompatDelegate
import com.google.android.material.switchmaterial.SwitchMaterial
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color
import android.view.Gravity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.college.portal.R
import com.college.portal.databinding.FragmentProfileBinding
import com.college.portal.data.SupabaseRepository
import com.college.portal.util.QrCodeGenerator
import com.college.portal.util.SessionManager
import kotlinx.coroutines.launch

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        addAppearanceControl()

        val sessionManager = SessionManager(requireContext())
        if (sessionManager.isGuest()) {
            binding.cardGuestPrompt.visibility = View.VISIBLE
            binding.cardDigitalId.visibility = View.GONE
            binding.btnLogout.text = "Exit Guest Mode"
        } else {
            binding.cardGuestPrompt.visibility = View.GONE
            binding.cardDigitalId.visibility = View.VISIBLE
            binding.btnLogout.text = "Sign Out"

            val student = sessionManager.getStudent()
            binding.tvIdCardName.text = student.fullName
            binding.tvIdCardGroupBadge.text = "${student.groupStream} Group/Trade"
            binding.tvIdCardRoll.text = "Student ID / Roll: ${student.studentId}"
            binding.tvIdCardSession.text = "Session: ${student.sessionYear} • ${student.classYear}"
            binding.tvIdCardBloodPhone.text =
                "Blood: ${student.bloodGroup} • Phone: ${student.phone}"

            if (!student.photoUrl.isNullOrBlank()) {
                Glide.with(this)
                    .load(student.photoUrl)
                    .placeholder(R.drawable.ic_profile)
                    .circleCrop()
                    .into(binding.ivIdCardPhoto)
            } else {
                binding.ivIdCardPhoto.setImageResource(R.drawable.ic_profile)
            }

            val qrPayload =
                "STUDENT_ID:${student.studentId}|NAME:${student.fullName}|GROUP:${student.groupStream}"
            val qrBitmap = QrCodeGenerator.generateQrBitmap(qrPayload, 512)
            if (qrBitmap != null) {
                binding.ivQrCode.setImageBitmap(qrBitmap)
            }
        }

        fun openInfo(page: String) {
            startActivity(Intent(requireContext(), InformationActivity::class.java).putExtra("page", page))
        }
        binding.btnAboutCollege.setOnClickListener { openInfo("about") }
        binding.btnTerms.setOnClickListener { openInfo("terms") }
        binding.btnPrivacy.setOnClickListener { openInfo("privacy") }
        binding.btnHelp.setOnClickListener { openInfo("help") }
        binding.btnFaq.setOnClickListener { openInfo("faq") }
        binding.btnContact.setOnClickListener { openInfo("contact") }
        binding.btnAppVersion.setOnClickListener { openInfo("version") }
        binding.btnReportProblem.setOnClickListener { openInfo("report") }
        binding.btnDeveloperInfo.setOnClickListener { openInfo("developer") }

        binding.btnGuestGoLogin.setOnClickListener {
            sessionManager.clearSession()
            val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
        }

        binding.btnLogout.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                try { if (!sessionManager.isGuest()) SupabaseRepository.signOut(sessionManager.accessToken()) } catch (_: Exception) { }
                sessionManager.clearSession()
                val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                }
                startActivity(intent)
            }
        }
    }


    private fun addAppearanceControl() {
        val scroll = binding.root as? android.view.ViewGroup ?: return
        val content = scroll.getChildAt(0) as? LinearLayout ?: return
        if (content.findViewWithTag<View>("appearance_control") != null) return
        val prefs = requireContext().getSharedPreferences("portal_appearance", android.content.Context.MODE_PRIVATE)
        val dark = prefs.getBoolean("dark_mode", false)
        val row = LinearLayout(requireContext()).apply {
            tag = "appearance_control"
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(14))
            setBackgroundColor(resources.getColor(com.college.portal.R.color.card_surface, null))
        }
        val label = TextView(requireContext()).apply {
            text = "Appearance  •  Light / Dark mode"
            textSize = 14f
            setTextColor(resources.getColor(com.college.portal.R.color.text_primary, null))
            layoutParams = LinearLayout.LayoutParams(0, -2, 1f)
        }
        val toggle = SwitchMaterial(requireContext()).apply {
            isChecked = dark
            contentDescription = "Enable dark mode"
            setOnCheckedChangeListener { _, checked ->
                prefs.edit().putBoolean("dark_mode", checked).apply()
                AppCompatDelegate.setDefaultNightMode(if (checked) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
            }
        }
        row.addView(label)
        row.addView(toggle)
        content.addView(row, 1, LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(dp(16), dp(12), dp(16), dp(8))
        })
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
