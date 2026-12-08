package com.college.portal.ui

import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.college.portal.data.SupabaseRepository
import com.college.portal.util.MediaUrlResolver
import kotlinx.coroutines.launch

/** Displays the principal's image-only announcement. It is dismissed only by the X control. */
object PrincipalMessageDialog {
    fun loadAndShow(activity: Activity) {
        val owner = activity as? androidx.lifecycle.LifecycleOwner ?: return
        (owner as? androidx.lifecycle.LifecycleOwner)?.lifecycleScope?.launch {
            try {
                if (activity.isFinishing || activity.isDestroyed) return@launch
                val settings = SupabaseRepository.getSiteSettings()
                val url = settings["principal_message_image_url"].orEmpty()
                val active = settings["principal_message_active"]?.toBooleanStrictOrNull() ?: true
                if (!active || !url.startsWith("https://")) return@launch
                val dialog = Dialog(activity)
                val frame = FrameLayout(activity).apply {
                    background = GradientDrawable().apply {
                        setColor(Color.WHITE)
                        cornerRadius = dp(activity, 18).toFloat()
                    }
                    clipToOutline = true
                }
                val image = ImageView(activity).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    adjustViewBounds = true
                    contentDescription = "Principal's message"
                }
                frame.addView(image, FrameLayout.LayoutParams(-1, -1))
                val close = TextView(activity).apply {
                    text = "×"
                    textSize = 28f
                    gravity = Gravity.CENTER
                    setTextColor(Color.WHITE)
                    background = GradientDrawable().apply {
                        setColor(0xCC17243A.toInt())
                        shape = GradientDrawable.OVAL
                    }
                    contentDescription = "Close principal message"
                    setOnClickListener { dialog.dismiss() }
                }
                val closeSize = dp(activity, 38)
                frame.addView(close, FrameLayout.LayoutParams(closeSize, closeSize, Gravity.TOP or Gravity.END).apply {
                    topMargin = dp(activity, 8); marginEnd = dp(activity, 8)
                })
                dialog.setContentView(frame)
                dialog.setCancelable(false)
                dialog.setCanceledOnTouchOutside(false)
                dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
                val maxW = activity.resources.displayMetrics.widthPixels - dp(activity, 44)
                val maxH = (activity.resources.displayMetrics.heightPixels * 0.66f).toInt()
                dialog.window?.setLayout(maxW, maxH)
                Glide.with(activity).load(MediaUrlResolver.direct(url)).fitCenter().into(image)
                dialog.show()
                dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
                dialog.window?.setLayout(maxW, maxH)
            } catch (_: Exception) { /* Optional announcement must never crash app startup. */ }
        }
    }
    private fun dp(activity: Activity, value: Int) = (value * activity.resources.displayMetrics.density + .5f).toInt()
}
