package com.college.portal.ui

import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.widget.ViewPager2
import com.college.portal.R
import com.college.portal.adapter.ImageSliderAdapter
import com.college.portal.databinding.ActivityDetailBinding
import com.college.portal.model.CollegeActivity
import com.college.portal.network.RetrofitClient
import com.college.portal.util.DemoDataProvider
import kotlinx.coroutines.launch

class ActivityDetailActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_SLUG = "extra_activity_slug"
    }

    private lateinit var binding: ActivityDetailBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBackDetail.setOnClickListener { finish() }

        val slug = intent.getStringExtra(EXTRA_SLUG) ?: "about_college"
        loadActivityData(slug)
    }

    private fun loadActivityData(slug: String) {
        lifecycleScope.launch {
            val activityData: CollegeActivity = try {
                if (RetrofitClient.isSupabaseConfigured) {
                    val list = RetrofitClient.supabaseService.getActivityBySlug("eq.$slug")
                    list.firstOrNull() ?: DemoDataProvider.getDemoActivity(slug)
                } else {
                    DemoDataProvider.getDemoActivity(slug)
                }
            } catch (e: Exception) {
                DemoDataProvider.getDemoActivity(slug)
            }

            binding.tvDetailTitle.text = activityData.title
            binding.tvDetailSubtitle.text = activityData.subtitle
            binding.tvDetailDescription.text = activityData.description
            binding.tvDetailHistory.text = activityData.history ?: ""
            binding.tvDetailAchievements.text = activityData.achievements ?: ""

            val images = activityData.imageUrls.orEmpty().ifEmpty {
                listOf("https://res.cloudinary.com/demo/image/upload/sample.jpg")
            }
            setupImageSlider(images)
        }
    }

    private fun setupImageSlider(imageUrls: List<String>) {
        binding.vpActivityImages.adapter = ImageSliderAdapter(imageUrls)
        setupDotIndicators(imageUrls.size, 0)

        binding.vpActivityImages.registerOnPageChangeCallback(
            object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    setupDotIndicators(imageUrls.size, position)
                }
            }
        )
    }

    private fun setupDotIndicators(count: Int, activeIndex: Int) {
        binding.layoutDotsIndicator.removeAllViews()
        for (i in 0 until count) {
            val dot = ImageView(this)
            val drawableId = if (i == activeIndex) R.drawable.dot_active else R.drawable.dot_inactive
            dot.setImageDrawable(ContextCompat.getDrawable(this, drawableId))
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(6, 0, 6, 0)
            }
            binding.layoutDotsIndicator.addView(dot, params)
        }
    }
}
