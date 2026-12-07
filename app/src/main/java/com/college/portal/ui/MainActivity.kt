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
import com.college.portal.R
import com.college.portal.data.SupabaseRepository
import com.college.portal.databinding.ActivityMainBinding
import com.college.portal.util.SessionManager
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    lateinit var binding: ActivityMainBinding
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private var lastHomeBackAt = 0L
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
                        session.clearSession()
                        startActivity(android.content.Intent(this@MainActivity, LoginActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK))
                        finish(); return@launch
                    }
                }
                loadFragment(HomeFragment())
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
        supportFragmentManager.beginTransaction().replace(R.id.fragmentContainer, fragment).commit()
    }
}
