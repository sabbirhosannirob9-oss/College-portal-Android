package com.college.portal.ui

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*
import android.util.TypedValue
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.college.portal.util.SessionManager
import com.college.portal.notifications.CollegeMessagingService

class OnboardingActivity : AppCompatActivity() {
    private val titles = listOf("শিক্ষার আলোয় গড়ে উঠুক আগামীর সম্ভাবনা।", "জ্ঞান, শৃঙ্খলা ও মানবিকতার সমন্বয়ে এগিয়ে চলা।", "তোমার শিক্ষাজীবনের নতুন যাত্রা শুরু হোক এখান থেকেই।")
    private val descriptions = listOf(
        "ফুলবাড়ীয়া কলেজ, ময়মনসিংহ\nপ্রতিষ্ঠিত: ১৫ আগস্ট ১৯৭২",
        "পাঠদান, সহশিক্ষা কার্যক্রম ও নেতৃত্ব বিকাশে একসঙ্গে এগিয়ে চলি।",
        "নোটিশ, ক্লাস রুটিন, ফলাফল ও ক্যাম্পাসের গুরুত্বপূর্ণ তথ্য—এক জায়গায়।"
    )
    private var index = 0
    private lateinit var background: ImageView
    private lateinit var title: TextView
    private lateinit var description: TextView
    private lateinit var indicator: TextView
    private lateinit var next: Button
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Create the custom-sound channel on first app launch, before FCM can show notifications.
        CollegeMessagingService.createCollegeNotificationChannel(this)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
        if (SessionManager(this).onboardingDone()) { openLogin(); return }
        val frame = FrameLayout(this)
        background = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
        frame.addView(background, FrameLayout.LayoutParams(-1, -1))
        val overlay = View(this).apply { background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0x22101D30, 0xDD071321.toInt(), 0xFF071321.toInt())) }
        frame.addView(overlay, FrameLayout.LayoutParams(-1, -1))

        // Scrollable content keeps Skip / Get Started reachable on short screens
        // and when Android's system navigation area consumes extra height.
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM
            setPadding(dp(28), dp(24), dp(28), dp(24))
        }
        val logo = ImageView(this).apply { setImageResource(com.college.portal.R.drawable.ic_college_logo); setColorFilter(Color.WHITE); scaleType = ImageView.ScaleType.FIT_CENTER }
        try { assets.open("logo/logo1.png").use { logo.setImageBitmap(BitmapFactory.decodeStream(it)); logo.clearColorFilter() } } catch (_: Exception) { }
        content.addView(logo, LinearLayout.LayoutParams(dp(76), dp(76)).apply { bottomMargin = dp(14) })
        content.addView(TextView(this).apply { text = "ফুলবাড়ীয়া কলেজ, ময়মনসিংহ"; textSize = 23f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD })
        title = TextView(this).apply { textSize = 25f; setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; setPadding(0, dp(22), 0, dp(10)) }
        content.addView(title)
        description = TextView(this).apply { textSize = 16f; setTextColor(0xFFE0E8F2.toInt()); setLineSpacing(dp(4).toFloat(), 1f) }
        content.addView(description)
        indicator = TextView(this).apply { textSize = 14f; setTextColor(0xFFB8C9DA.toInt()); setPadding(0, dp(20), 0, dp(16)) }
        content.addView(indicator)
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val skip = Button(this).apply { text = "Skip"; isAllCaps = false; setTextColor(Color.WHITE); minHeight = dp(52); background = GradientDrawable().apply { setColor(0x334A6079); cornerRadius = dp(18).toFloat() } }
        actions.addView(skip, LinearLayout.LayoutParams(0, dp(52), 1f).apply { rightMargin = dp(10) })
        next = Button(this).apply { isAllCaps = false; setTextColor(Color.WHITE); minHeight = dp(52); background = GradientDrawable().apply { setColor(0xFFB46A36.toInt()); cornerRadius = dp(18).toFloat() } }
        actions.addView(next, LinearLayout.LayoutParams(0, dp(52), 2f))
        content.addView(actions)
        scroll.addView(content, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        frame.addView(scroll, FrameLayout.LayoutParams(-1, -1))
        ViewCompat.setOnApplyWindowInsetsListener(scroll) { view, insets ->
            val safe = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(0, safe.top + dp(12), 0, safe.bottom + dp(12))
            insets
        }
        setContentView(frame)
        skip.setOnClickListener { finishOnboarding() }
        next.setOnClickListener { if (index < 2) { index++; render() } else finishOnboarding() }
        render()
    }
    private fun render() {
        val number = index + 1
        val loaded = try {
            val stream = try { assets.open("onboarding/image$number.png") } catch (_: Exception) { assets.open("onboarding/image$number.jpg") }
            stream.use { background.setImageBitmap(BitmapFactory.decodeStream(it)) }
            true
        } catch (_: Exception) { false }
        if (!loaded) background.setImageDrawable(GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFF153957.toInt(), 0xFF101B2C.toInt(), 0xFF4A3429.toInt())))
        title.text = titles[index]
        description.text = descriptions[index]
        indicator.text = "●  ".repeat(index + 1) + "○  ".repeat(2 - index)
        next.text = if (index == 2) "Start Journey" else "Continue"
    }
    private fun dp(value: Int): Int = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()
    private fun finishOnboarding() { SessionManager(this).setOnboardingDone(); openLogin() }
    private fun openLogin() { startActivity(Intent(this, LoginActivity::class.java)); finish() }
}
