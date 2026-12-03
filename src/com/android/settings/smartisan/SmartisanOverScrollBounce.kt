package com.android.settings.smartisan

import android.animation.ObjectAnimator
import android.view.animation.DecelerateInterpolator
import android.widget.EdgeEffect
import androidx.recyclerview.widget.RecyclerView

/**
 * Replaces Android 16 stretch EdgeEffect with Smartisan OS elastic vertical rubber-band bounce.
 */
class SmartisanOverScrollEdgeEffectFactory : RecyclerView.EdgeEffectFactory() {

    override fun createEdgeEffect(view: RecyclerView, direction: Int): EdgeEffect {
        return object : EdgeEffect(view.context) {
            private var bounceAnim: ObjectAnimator? = null
            private val isVertical = direction == DIRECTION_TOP || direction == DIRECTION_BOTTOM
            private val sign = if (direction == DIRECTION_TOP) 1f else -1f

            override fun onPull(deltaDistance: Float) {
                super.onPull(deltaDistance)
                handlePull(deltaDistance)
            }

            override fun onPull(deltaDistance: Float, displacement: Float) {
                super.onPull(deltaDistance, displacement)
                handlePull(deltaDistance)
            }

            override fun onPullDistance(deltaDistance: Float, displacement: Float): Float {
                handlePull(deltaDistance)
                return deltaDistance
            }

            private fun handlePull(deltaDistance: Float) {
                if (!isVertical) return
                bounceAnim?.cancel()
                val maxShift = view.height * 0.22f
                val deltaPx = sign * view.height * deltaDistance * 0.38f
                val damped = (view.translationY + deltaPx).coerceIn(-maxShift, maxShift)
                view.translationY = damped
            }

            override fun onRelease() {
                super.onRelease()
                if (!isVertical || view.translationY == 0f) return
                animateBack()
            }

            override fun onAbsorb(velocity: Int) {
                super.onAbsorb(velocity)
                if (!isVertical) return
                val impulse = (sign * (velocity * 0.015f)).coerceIn(-96f, 96f)
                bounceAnim?.cancel()
                bounceAnim = ObjectAnimator.ofFloat(view, "translationY", view.translationY, impulse, 0f).apply {
                    duration = 360L
                    interpolator = DecelerateInterpolator(2.0f)
                    start()
                }
            }

            override fun draw(canvas: android.graphics.Canvas): Boolean = false

            override fun isFinished(): Boolean =
                (bounceAnim == null || !bounceAnim!!.isRunning) && view.translationY == 0f

            private fun animateBack() {
                bounceAnim?.cancel()
                bounceAnim = ObjectAnimator.ofFloat(view, "translationY", view.translationY, 0f).apply {
                    duration = 300L
                    interpolator = DecelerateInterpolator(2.2f)
                    start()
                }
            }
        }
    }
}
