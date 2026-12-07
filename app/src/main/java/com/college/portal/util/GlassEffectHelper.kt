package com.college.portal.util

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.View

object GlassEffectHelper {
    fun applyGlassBlur(targetView: View, radiusX: Float = 24f, radiusY: Float = 24f) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val blurEffect = RenderEffect.createBlurEffect(
                radiusX,
                radiusY,
                Shader.TileMode.CLAMP
            )
            targetView.setRenderEffect(blurEffect)
        }
    }
}
