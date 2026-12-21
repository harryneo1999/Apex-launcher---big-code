package com.apex.primehome.desktop

import android.view.View
import androidx.viewpager2.widget.ViewPager2
import kotlin.math.abs

class WorkspaceScrollTransformer(
    @Volatile var effect: ScrollEffect = ScrollEffect.SIMPLE
) : ViewPager2.PageTransformer {

    override fun transformPage(page: View, position: Float) {
        resetTransforms(page)
        val w = page.width.toFloat().coerceAtLeast(1f)
        val h = page.height.toFloat().coerceAtLeast(1f)
        page.cameraDistance = w * 18f

        when (effect) {
            ScrollEffect.SIMPLE -> Unit

            ScrollEffect.CUBE_IN -> {
                page.pivotX = if (position < 0f) w else 0f
                page.pivotY = h * 0.5f
                page.rotationY = -60f * position
            }

            ScrollEffect.CUBE_OUT -> {
                page.pivotX = if (position < 0f) w else 0f
                page.pivotY = h * 0.5f
                page.rotationY = 60f * position
            }

            ScrollEffect.CARD_STACK -> {
                if (position > 0f) {
                    val scale = (1f - 0.12f * position).coerceAtLeast(0.85f)
                    page.alpha = (1f - position * 0.4f).coerceIn(0f, 1f)
                    page.translationX = -w * position
                    page.scaleX = scale
                    page.scaleY = scale
                }
            }

            ScrollEffect.ACCORDION -> {
                page.pivotX = if (position < 0f) w else 0f
                page.scaleX = (1f - abs(position)).coerceIn(0f, 1f)
            }

            ScrollEffect.REVOLVE -> {
                page.pivotX = w * 0.5f
                page.pivotY = h * 1.4f
                page.rotation = 18f * position
            }

            ScrollEffect.ZOOM_OUT -> {
                val scale = (1f - abs(position) * 0.16f).coerceAtLeast(0.84f)
                page.scaleX = scale
                page.scaleY = scale
                page.alpha = (1f - abs(position) * 0.35f).coerceIn(0.4f, 1f)
            }

            ScrollEffect.DEPTH -> {
                if (position > 0f) {
                    val scale = (1f - 0.25f * position).coerceAtLeast(0.75f)
                    page.alpha = (1f - position).coerceIn(0f, 1f)
                    page.translationX = -w * position
                    page.scaleX = scale
                    page.scaleY = scale
                }
            }
        }
    }

    private fun resetTransforms(view: View) {
        view.alpha = 1f
        view.translationX = 0f
        view.translationY = 0f
        view.scaleX = 1f
        view.scaleY = 1f
        view.rotation = 0f
        view.rotationX = 0f
        view.rotationY = 0f
        view.pivotX = view.width * 0.5f
        view.pivotY = view.height * 0.5f
    }
}
