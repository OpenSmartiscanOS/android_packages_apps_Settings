package com.android.settings.smartisan

import android.animation.ValueAnimator
import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import com.android.settings.R
import com.google.android.material.materialswitch.MaterialSwitch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pixel-faithful reproduction of A11 smartisanos.widget.SwitchEx using the original 6 PNG layers
 * (bottom, unpressed knob, pressed knob, frame, pressed frame, mask) with PorterDuff.Mode.SRC_IN
 * masking, smooth slide animation, 200ms pressed shadow fade, drag gesture, and haptic tick.
 */
class SmartisanSwitchCompat @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = com.google.android.material.R.attr.materialSwitchStyle,
) : MaterialSwitch(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val maskRect = RectF()
    private val bottomRect = RectF()
    private val frameRect = RectF()
    private val knobRect = RectF()

    private var slideFraction = 0f // 0f = OFF, 1f = ON
    private var pressedShadowAlpha = 0
    private var slideAnimator: ValueAnimator? = null
    private var shadowAnimator: ValueAnimator? = null

    private var maskW = 0f
    private var maskH = 0f
    private var bottomW = 0f
    private var bottomH = 0f
    private var extendOffsetY = 0f

    private var touchSlop = 0
    private var downX = 0f
    private var downY = 0f
    private var startFraction = 0f
    private var dragging = false
    private var touching = false
    private var initialized = false

    init {
        isSaveEnabled = true
        background = null
        touchSlop = ViewConfiguration.get(context).scaledTouchSlop
        ensureAssets(resources)
        slideFraction = if (isChecked) 1f else 0f
        initialized = true
    }

    private fun ensureAssets(res: Resources) {
        val dpi = res.configuration.densityDpi
        val scale = dpi / 480f
        maskW = 198f * scale
        maskH = 144f * scale
        bottomW = 286f * scale
        bottomH = 144f * scale
        extendOffsetY = (2f * res.displayMetrics.density).roundToInt().toFloat()
        Assets.ensureLoaded(res)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        if (maskW <= 0f) ensureAssets(resources)
        setMeasuredDimension(maskW.roundToInt(), (maskH + extendOffsetY * 2f).roundToInt())
    }

    override fun setChecked(checked: Boolean) {
        val changed = isChecked != checked
        super.setChecked(checked)
        if (!initialized) {
            slideFraction = if (checked) 1f else 0f
            return
        }
        val target = if (checked) 1f else 0f
        if (isAttachedToWindow && isLaidOut && (changed || abs(slideFraction - target) > 0.001f)) {
            animateSlideTo(target)
        } else {
            slideAnimator?.cancel()
            slideFraction = target
            invalidate()
        }
    }

    private fun animateSlideTo(target: Float) {
        slideAnimator?.cancel()
        slideAnimator = ValueAnimator.ofFloat(slideFraction, target).apply {
            duration = 200L
            interpolator = DecelerateInterpolator(1.5f)
            addUpdateListener { anim ->
                slideFraction = anim.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun startShadowFadeOut() {
        shadowAnimator?.cancel()
        shadowAnimator = ValueAnimator.ofInt(pressedShadowAlpha, 0).apply {
            duration = 200L
            addUpdateListener { anim ->
                pressedShadowAlpha = anim.animatedValue as Int
                invalidate()
            }
            start()
        }
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (!isEnabled || !isClickable) {
            return false
        }
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                touching = true
                dragging = false
                downX = ev.x
                downY = ev.y
                startFraction = slideFraction
                shadowAnimator?.cancel()
                pressedShadowAlpha = 255
                parent?.requestDisallowInterceptTouchEvent(true)
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = ev.x - downX
                if (!dragging && abs(dx) > touchSlop) {
                    dragging = true
                    slideAnimator?.cancel()
                }
                if (dragging) {
                    val travel = (bottomW - maskW).coerceAtLeast(1f)
                    slideFraction = (startFraction + dx / travel).coerceIn(0f, 1f)
                    invalidate()
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                touching = false
                startShadowFadeOut()
                if (ev.actionMasked == MotionEvent.ACTION_UP) {
                    val targetChecked = if (dragging) slideFraction >= 0.5f else !isChecked
                    performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    if (targetChecked != isChecked) {
                        isChecked = targetChecked
                    } else {
                        animateSlideTo(if (isChecked) 1f else 0f)
                    }
                } else {
                    animateSlideTo(if (isChecked) 1f else 0f)
                }
                dragging = false
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(ev)
    }

    override fun onDraw(canvas: Canvas) {
        val a = Assets
        val mask = a.mask ?: return
        val bottom = a.bottom ?: return
        val frame = a.frame ?: return
        val framePressed = a.framePressed ?: frame
        val btnNormal = a.btnNormal ?: return
        val btnPressed = a.btnPressed ?: btnNormal

        val viewAlpha = if (isEnabled) 255 else 191
        val pos = -(bottomW - maskW) * (1f - slideFraction)

        val saveCount = canvas.saveLayer(0f, extendOffsetY, maskW, extendOffsetY + maskH, null)
        canvas.translate(0f, extendOffsetY)

        paint.reset()
        paint.isAntiAlias = true
        paint.isFilterBitmap = true
        paint.alpha = viewAlpha

        maskRect.set(0f, 0f, maskW, maskH)
        canvas.drawBitmap(mask, null, maskRect, paint)

        paint.xfermode = SRC_IN
        bottomRect.set(pos, 0f, pos + bottomW, bottomH)
        canvas.drawBitmap(bottom, null, bottomRect, paint)
        paint.xfermode = null

        frameRect.set(0f, 0f, maskW, maskH)
        canvas.drawBitmap(frame, null, frameRect, paint)

        if (pressedShadowAlpha > 0) {
            paint.alpha = (pressedShadowAlpha * viewAlpha) / 255
            canvas.drawBitmap(framePressed, null, frameRect, paint)
            paint.alpha = viewAlpha
        }

        knobRect.set(pos, 0f, pos + bottomW, bottomH)
        val knobBmp = if (touching || pressedShadowAlpha >= 200) btnPressed else btnNormal
        canvas.drawBitmap(knobBmp, null, knobRect, paint)

        canvas.restoreToCount(saveCount)
    }

    override fun onDetachedFromWindow() {
        slideAnimator?.cancel()
        shadowAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    private object Assets {
        @Volatile var bottom: Bitmap? = null
        @Volatile var btnNormal: Bitmap? = null
        @Volatile var btnPressed: Bitmap? = null
        @Volatile var frame: Bitmap? = null
        @Volatile var framePressed: Bitmap? = null
        @Volatile var mask: Bitmap? = null

        fun ensureLoaded(res: Resources) {
            if (bottom != null && mask != null) return
            synchronized(this) {
                if (bottom != null && mask != null) return
                val opts = BitmapFactory.Options().apply { inScaled = false }
                bottom = BitmapFactory.decodeResource(res, R.drawable.smartisan_switch_ex_bottom, opts)
                btnNormal = BitmapFactory.decodeResource(res, R.drawable.smartisan_switch_ex_unpressed, opts)
                btnPressed = BitmapFactory.decodeResource(res, R.drawable.smartisan_switch_ex_pressed, opts)
                frame = BitmapFactory.decodeResource(res, R.drawable.smartisan_switch_ex_frame, opts)
                framePressed = BitmapFactory.decodeResource(res, R.drawable.smartisan_switch_ex_frame_pressed, opts)
                mask = BitmapFactory.decodeResource(res, R.drawable.smartisan_switch_ex_mask, opts)
            }
        }
    }

    companion object {
        private val SRC_IN = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
    }
}
