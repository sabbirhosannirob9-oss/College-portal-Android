package com.college.portal.ui

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.college.portal.R
import com.college.portal.util.SessionManager

/** Lightweight native splash screen. No network or heavyweight animation dependencies. */
class SplashActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private val continueRunnable = Runnable {
        if (isFinishing || isDestroyed) return@Runnable
        val next = if (SessionManager(this).onboardingDone()) {
            LoginActivity::class.java
        } else {
            OnboardingActivity::class.java
        }
        startActivity(Intent(this, next))
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val darkMode = getSharedPreferences("portal_appearance", MODE_PRIVATE).getBoolean("dark_mode", false)
        AppCompatDelegate.setDefaultNightMode(if (darkMode) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO)
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val root = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF071321.toInt(), 0xFF102A43.toInt(), 0xFF173B55.toInt())
            )
        }

        val center = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(28), dp(24), dp(28), dp(24))
            alpha = 0f
            scaleX = 0.94f
            scaleY = 0.94f
        }

        val logo = ImageView(this).apply {
            setImageResource(R.drawable.ic_college_logo)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Fulbariya College logo"
        }
        try {
            assets.open("logo/logo1.png").use { stream ->
                BitmapFactory.decodeStream(stream)?.let { logo.setImageBitmap(it) }
            }
        } catch (_: Exception) { }
        center.addView(logo, LinearLayout.LayoutParams(dp(116), dp(116)))

        val name = TextView(this).apply {
            text = "ফুলবাড়ীয়া কলেজ"
            setTextColor(Color.WHITE)
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dp(20), 0, dp(4))
        }
        center.addView(name)

        val location = TextView(this).apply {
            text = "ময়মনসিংহ"
            setTextColor(0xFFD6E2ED.toInt())
            textSize = 15f
            gravity = Gravity.CENTER
        }
        center.addView(location)

        val line = View(this).apply {
            background = GradientDrawable().apply {
                setColor(0xFFDAA36B.toInt())
                cornerRadius = dp(3).toFloat()
            }
        }
        center.addView(line, LinearLayout.LayoutParams(dp(42), dp(3)).apply {
            topMargin = dp(22)
        })

        val footer = TextView(this).apply {
            text = "EST. 1972  •  EIIN 111516"
            setTextColor(0xFFB8C9D8.toInt())
            textSize = 10f
            letterSpacing = 0.12f
            gravity = Gravity.CENTER
        }
        val footerParams = FrameLayout.LayoutParams(-1, dp(36), Gravity.BOTTOM)
        footerParams.bottomMargin = dp(22)

        root.addView(center, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER))
        root.addView(footer, footerParams)
        setContentView(root)

        center.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(650)
            .setInterpolator(DecelerateInterpolator())
            .start()

        handler.postDelayed(continueRunnable, 1050L)
    }

    override fun onDestroy() {
        handler.removeCallbacks(continueRunnable)
        super.onDestroy()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()
}
