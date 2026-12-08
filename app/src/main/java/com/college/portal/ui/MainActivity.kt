package com.college.portal.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.graphics.Color
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.activity.OnBackPressedCallback
import android.widget.Toast
import android.widget.Button
import android.view.ViewGroup
import android.content.res.ColorStateList
import com.college.portal.R
import com.college.portal.data.SupabaseRepository
import com.college.portal.databinding.ActivityMainBinding
import com.college.portal.util.SessionManager
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    lateinit var binding: ActivityMainBinding
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private var lastHomeBackAt = 0L
    private var themeBackgroundColor: Int = 0xFFF5F7FA.toInt()
    private var themeButtonColor: Int = 0xFFE65100.toInt()
    private var themeButtonTextColor: Int = Color.WHITE
    private var themeCardColor: Int = Color.WHITE
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= 29) window.isNavigationBarContrastEnforced = false
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            // Keep the navigation surface visually attached to the screen bottom.
            // The system-bar inset is absorbed inside the nav view, not by the whole root.
            view.setPadding(0, bars.top, 0, 0)
            binding.bottomNavigation.setPadding(
                binding.bottomNavigation.paddingLeft,
                binding.bottomNavigation.paddingTop,
                binding.bottomNavigation.paddingRight,
                bars.bottom
            )
            binding.bottomNavigation.clipToPadding = false
            insets
        }
        val session = SessionManager(this)
        if (!session.isLoggedIn()) { finish(); return }
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PermissionChecker.PERMISSION_GRANTED) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.bottomNavigation.selectedItemId != R.id.nav_home) {
                    binding.bottomNavigation.selectedItemId = R.id.nav_home
                    lastHomeBackAt = 0L
                    return
                }
                val now = System.currentTimeMillis()
                if (now - lastHomeBackAt <= 2000L) {
                    finishAffinity()
                } else {
                    lastHomeBackAt = now
                    Toast.makeText(this@MainActivity, "Press back again to exit", Toast.LENGTH_SHORT).show()
                }
            }
        })
        binding.bottomNavigation.setOnItemSelectedListener { item ->
            val fragment: Fragment = when (item.itemId) {
                R.id.nav_home -> HomeFragment()
                R.id.nav_schedule -> ScheduleFragment()
                R.id.nav_results -> ResultsFragment()
                R.id.nav_notices -> NoticesFragment()
                R.id.nav_profile -> ProfileFragment()
                else -> HomeFragment()
            }
            loadFragment(fragment); true
        }
        if (savedInstanceState == null) {
            lifecycleScope.launch {
                if (!session.isGuest()) {
                    try {
                        val refreshed = SupabaseRepository.refreshSession(session.refreshToken())
                        session.updateTokens(refreshed.accessToken, refreshed.refreshToken)
                        FcmRegistrar.register(this@MainActivity, refreshed.accessToken)
                    } catch (e: Exception) {
                        val message = e.message.orEmpty()
                        val authExpired = message.contains("401") ||
                            message.contains("invalid refresh token", true) ||
                            message.contains("refresh token not found", true) ||
                            message.contains("invalid grant", true)
                        if (authExpired) {
                            session.clearSession()
                            startActivity(android.content.Intent(this@MainActivity, LoginActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK))
                            finish()
                            return@launch
                        } else {
                            // Keep the locally cached session during temporary network outages.
                            Toast.makeText(this@MainActivity, "Offline mode: session refresh হয়নি। ইন্টারনেট পেলে আবার চেষ্টা হবে।", Toast.LENGTH_LONG).show()
                        }
                    }
                }
                try {
                    val settings = SupabaseRepository.getSiteSettings(if (session.isGuest()) null else session.accessToken())
                    themeBackgroundColor = parseColor(settings["theme_background"], themeBackgroundColor)
                    themeButtonColor = parseColor(settings["theme_button"].orEmpty().ifBlank { settings["theme_primary"].orEmpty() }, themeButtonColor)
                    themeButtonTextColor = parseColor(settings["theme_button_text"], themeButtonTextColor)
                    themeCardColor = parseColor(settings["theme_card"], themeCardColor)
                    binding.root.setBackgroundColor(themeBackgroundColor)
                    binding.bottomNavigation.itemIconTintList = ColorStateList.valueOf(themeButtonColor)
                } catch (_: Exception) { /* Local theme remains available offline. */ }
                loadFragment(HomeFragment())
                PrincipalMessageDialog.loadAndShow(this@MainActivity)
            }
        }
    }
    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra("return_to_home", false)) {
            binding.bottomNavigation.selectedItemId = R.id.nav_home
            lastHomeBackAt = 0L
        }
    }

    fun selectTab(menuItemId: Int) { binding.bottomNavigation.selectedItemId = menuItemId }
    private fun loadFragment(fragment: Fragment) {
        if (isFinishing || isDestroyed || supportFragmentManager.isStateSaved) return
        try {
            supportFragmentManager.beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.fragmentContainer, fragment)
                .commitNow()
            val fragmentRoot = supportFragmentManager.findFragmentById(R.id.fragmentContainer)?.view
            fragmentRoot?.setBackgroundColor(themeBackgroundColor)
            fragmentRoot?.let { applyThemeButtons(it) }
        } catch (_: IllegalStateException) {
            // A late UI event after state save should be ignored rather than crash the activity.
        }
    }

    private fun applyThemeButtons(view: android.view.View) {
        if (view is com.google.android.material.card.MaterialCardView) {
            val profileWhiteCards = setOf(R.id.cardGuestPrompt, R.id.cardDigitalId, R.id.cardAppInformation)
            if (view.id !in profileWhiteCards) view.setCardBackgroundColor(themeCardColor)
        }
        if (view is Button) {
            val profileInfoButtons = setOf(
                R.id.btnAboutCollege, R.id.btnTerms, R.id.btnPrivacy, R.id.btnHelp,
                R.id.btnFaq, R.id.btnContact, R.id.btnReportProblem, R.id.btnDeveloperInfo,
                R.id.btnAppVersion
            )
            if (view.id !in profileInfoButtons) {
                view.backgroundTintList = ColorStateList.valueOf(themeButtonColor)
                view.setTextColor(themeButtonTextColor)
            }
        }
        if (view is ViewGroup) for (i in 0 until view.childCount) applyThemeButtons(view.getChildAt(i))
    }

    private fun parseColor(value: String?, fallback: Int): Int = try {
        if (value.isNullOrBlank()) fallback else Color.parseColor(value)
    } catch (_: Exception) { fallback }
}
