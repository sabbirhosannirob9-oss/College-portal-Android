package com.college.portal.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import android.graphics.Color
import android.content.res.ColorStateList
import com.college.portal.R
import com.college.portal.data.SupabaseRepository
import com.college.portal.databinding.ActivityLoginBinding
import com.college.portal.util.SessionManager
import com.college.portal.util.MediaUrlResolver
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding
    private lateinit var sessions: SessionManager
    private var adminMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessions = SessionManager(this)
        if (sessions.isLoggedIn()) {
            if (sessions.role() == "admin" || sessions.role() == "super_admin") openAdmin() else openMain()
            return
        }
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.etStudentId.hint = "Student email address (registered account)"
        binding.etStudentId.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        binding.toggleLoginRole.addOnButtonCheckedListener { _, checkedId, checked ->
            if (checked) {
                adminMode = checkedId == R.id.btnRoleAdmin
                binding.etStudentId.hint = if (adminMode) "Admin email address" else "Student email address (registered account)"
                binding.etStudentId.setText("")
                binding.btnLogin.text = if (adminMode) "Admin Sign In" else "Student Sign In"
                binding.btnStudentRegister.visibility = if (adminMode) View.GONE else View.VISIBLE
                binding.btnGuestAccess.visibility = if (adminMode) View.GONE else View.VISIBLE
                binding.etStudentId.contentDescription = if (adminMode) "Admin email" else "Student registered email"
            }
        }
        loadLoginAppearance()
        binding.btnGuestAccess.setOnClickListener {
            sessions.saveGuestSession()
            openMain()
        }
        binding.btnLogin.setOnClickListener {
            val email = binding.etStudentId.text?.toString()?.trim().orEmpty()
            val password = binding.etPassword.text?.toString().orEmpty()
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() || password.length < 6) {
                toast("সঠিক ইমেইল ও কমপক্ষে ৬ অক্ষরের পাসওয়ার্ড দিন")
                return@setOnClickListener
            }
            authenticate(email, password)
        }
        binding.btnStudentRegister.setOnClickListener {
            startActivity(Intent(this, StudentRegistrationActivity::class.java))
        }
    }

    private fun loadLoginAppearance() {
        lifecycleScope.launch {
            try {
                val settings = SupabaseRepository.getSiteSettings()
                binding.tvBackendStatus.text = "College server connected"
                binding.tvBackendStatus.setTextColor(0xFF26734D.toInt())
                val header = settings["login_header_image_url"].orEmpty()
                if (header.startsWith("https://")) Glide.with(this@LoginActivity).load(MediaUrlResolver.direct(header)).centerCrop().into(binding.loginHeaderImage)
                val primary = settings["theme_button"].orEmpty().ifBlank { settings["theme_primary"].orEmpty() }
                if (primary.matches(Regex("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$"))) {
                    binding.btnLogin.backgroundTintList = ColorStateList.valueOf(Color.parseColor(primary))
                }
                val buttonText = settings["theme_button_text"].orEmpty()
                if (buttonText.matches(Regex("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$"))) binding.btnLogin.setTextColor(Color.parseColor(buttonText))
                val cardColor = settings["theme_card"].orEmpty()
                if (cardColor.matches(Regex("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$"))) binding.loginFormCard.setCardBackgroundColor(Color.parseColor(cardColor))
            } catch (e: Exception) {
                binding.tvBackendStatus.text = e.message ?: "Unable to connect to college server. Check your connection."
                binding.tvBackendStatus.setTextColor(0xFFB3261E.toInt())
            }
        }
    }

    private fun authenticate(email: String, password: String) {
        binding.progressLogin.visibility = View.VISIBLE
        binding.btnLogin.isEnabled = false
        lifecycleScope.launch {
            try {
                val auth = SupabaseRepository.signIn(email, password)
                if (adminMode) {
                    val admin = SupabaseRepository.verifyAdmin(auth)
                    sessions.saveAdminSession(admin.name, auth.userId, admin.role, auth.accessToken, auth.refreshToken)
                    openAdmin()
                } else {
                    val pending = sessions.pendingRegistration(email)
                    if (pending != null) {
                        SupabaseRepository.submitRegistration(auth, org.json.JSONObject(pending))
                        sessions.clearPendingRegistration()
                        sessions.clearSession()
                        toast("Registration আবেদন জমা হয়েছে। কলেজ কর্তৃপক্ষ অনুমোদন করলে Student Account সক্রিয় হবে।")
                        return@launch
                    }
                    val student = SupabaseRepository.verifyStudent(auth)
                    sessions.saveStudentSession(student, auth.userId, auth.accessToken, auth.refreshToken)
                    FcmRegistrar.register(this@LoginActivity, auth.accessToken)
                    openMain()
                }
            } catch (e: Exception) {
                toast(e.message ?: "Login failed. আবার চেষ্টা করুন।")
            } finally {
                binding.progressLogin.visibility = View.GONE
                binding.btnLogin.isEnabled = true
            }
        }
    }

    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
    }
    private fun openAdmin() {
        startActivity(Intent(this, AdminDashboardActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
    }
    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()
}
