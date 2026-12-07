package com.college.portal.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.college.portal.R
import com.college.portal.databinding.ActivityLoginBinding
import com.college.portal.network.RetrofitClient
import com.college.portal.util.DemoDataProvider
import com.college.portal.util.GlassEffectHelper
import com.college.portal.util.SessionManager
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var sessionManager: SessionManager
    private var isAdminMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessionManager = SessionManager(this)

        if (sessionManager.isLoggedIn()) {
            navigateToMain()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        GlassEffectHelper.applyGlassBlur(binding.loginGlassContainer, 18f, 18f)

        binding.toggleLoginRole.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (isChecked) {
                isAdminMode = (checkedId == R.id.btnRoleAdmin)
                if (isAdminMode) {
                    binding.etStudentId.hint = "Admin Username"
                    binding.btnLogin.text = "Login as Admin"
                    binding.tvDemoLogin.text = "Tap to Auto-Fill Demo Admin (admin / admin123)"
                } else {
                    binding.etStudentId.hint = "Student ID / College Roll"
                    binding.btnLogin.text = "Login to Portal"
                    binding.tvDemoLogin.text = "Tap to Auto-Fill Demo Student (2026101 / 123456)"
                }
            }
        }

        binding.tvDemoLogin.setOnClickListener {
            if (isAdminMode) {
                binding.etStudentId.setText("admin")
                binding.etPassword.setText("admin123")
            } else {
                binding.etStudentId.setText("2026101")
                binding.etPassword.setText("123456")
            }
        }

        binding.btnGuestAccess.setOnClickListener {
            sessionManager.saveGuestSession()
            Toast.makeText(
                this,
                "Browsing as Guest (Schedule & Results enabled)",
                Toast.LENGTH_SHORT
            ).show()
            navigateToMain()
        }

        binding.btnLogin.setOnClickListener {
            val idOrUser = binding.etStudentId.text?.toString()?.trim().orEmpty()
            val password = binding.etPassword.text?.toString()?.trim().orEmpty()

            if (idOrUser.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Please enter credentials", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (isAdminMode) {
                performAdminLogin(idOrUser, password)
            } else {
                performStudentLogin(idOrUser, password)
            }
        }
    }

    private fun performAdminLogin(username: String, password: String) {
        binding.progressLogin.visibility = View.VISIBLE
        binding.btnLogin.isEnabled = false

        lifecycleScope.launch {
            try {
                if (RetrofitClient.isSupabaseConfigured) {
                    val admins = RetrofitClient.supabaseService.loginAdmin(
                        usernameFilter = "eq.$username",
                        passwordFilter = "eq.$password"
                    )
                    if (admins.isNotEmpty()) {
                        val intent = Intent(this@LoginActivity, AdminDashboardActivity::class.java).apply {
                            putExtra("ADMIN_NAME", admins.first().fullName)
                        }
                        startActivity(intent)
                        finish()
                    } else {
                        Toast.makeText(
                            this@LoginActivity,
                            "Invalid Admin Username or Password",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    if (username == "admin" && password == "admin123") {
                        val intent = Intent(this@LoginActivity, AdminDashboardActivity::class.java).apply {
                            putExtra("ADMIN_NAME", "Principal / IT Admin (Demo)")
                        }
                        startActivity(intent)
                        finish()
                    } else {
                        Toast.makeText(
                            this@LoginActivity,
                            "Demo Admin credentials: admin / admin123",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@LoginActivity,
                    "Connection error: ${e.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                binding.progressLogin.visibility = View.GONE
                binding.btnLogin.isEnabled = true
            }
        }
    }

    private fun performStudentLogin(roll: String, password: String) {
        binding.progressLogin.visibility = View.VISIBLE
        binding.btnLogin.isEnabled = false

        lifecycleScope.launch {
            try {
                if (RetrofitClient.isSupabaseConfigured) {
                    val matches = RetrofitClient.supabaseService.loginStudent(
                        studentIdFilter = "eq.$roll",
                        passwordFilter = "eq.$password"
                    )
                    if (matches.isNotEmpty()) {
                        sessionManager.saveStudentSession(matches.first())
                        navigateToMain()
                    } else {
                        Toast.makeText(
                            this@LoginActivity,
                            "Invalid Student ID or Password",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    val demoStudent = DemoDataProvider.getDemoStudent(roll)
                    sessionManager.saveStudentSession(demoStudent)
                    navigateToMain()
                }
            } catch (e: Exception) {
                Toast.makeText(
                    this@LoginActivity,
                    "Connection error: ${e.localizedMessage}",
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                binding.progressLogin.visibility = View.GONE
                binding.btnLogin.isEnabled = true
            }
        }
    }

    private fun navigateToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
