package com.android.settings.smartisan

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.View
import androidx.core.content.ContextCompat
import com.android.settings.R

class SmartisanCardDrawable(
    context: Context,
    private val cardType: Int,
) : Drawable(), Drawable.Callback {

    companion object {
        const val TYPE_SINGLE = 1
        const val TYPE_TOP = 2
        const val TYPE_MID = 3
        const val TYPE_BOTTOM = 4

        @JvmStatic
        fun captureOriginalPadding(view: View): IntArray {
            val existing = view.getTag(R.id.smartisan_orig_padding) as? IntArray
            if (existing != null) return existing
            val captured = intArrayOf(
                view.paddingLeft,
                view.paddingTop,
                view.paddingRight,
                view.paddingBottom
            )
            view.setTag(R.id.smartisan_orig_padding, captured)
            return captured
        }

        @JvmStatic
        fun apply(view: View, cardType: Int) {
            val orig = captureOriginalPadding(view)
            val existing = view.background
            if (!(existing is SmartisanCardDrawable && existing.cardType == cardType)) {
                if (cardType in TYPE_SINGLE..TYPE_BOTTOM) {
                    view.background = SmartisanCardDrawable(view.context, cardType)
                } else {
                    view.background = null
                }
            }
            view.setPadding(orig[0], orig[1], orig[2], orig[3])
        }
    }

    private val marginH: Int =
        context.resources.getDimensionPixelSize(R.dimen.smartisan_card_margin_horizontal)

    private val shadow: Drawable = ContextCompat.getDrawable(
        context,
        when (cardType) {
            TYPE_SINGLE -> R.drawable.smartisan_card_shadow_single
            TYPE_TOP -> R.drawable.smartisan_card_shadow_top
            TYPE_MID -> R.drawable.smartisan_card_shadow_mid
            else -> R.drawable.smartisan_card_shadow_bottom
        }
    )!!.mutate()

    private val face: Drawable = ContextCompat.getDrawable(
        context,
        when (cardType) {
            TYPE_SINGLE -> R.drawable.smartisan_card_face_single
            TYPE_TOP -> R.drawable.smartisan_card_face_top
            TYPE_MID -> R.drawable.smartisan_card_face_mid
            else -> R.drawable.smartisan_card_face_bottom
        }
    )!!.mutate()

    private val shadowPad = Rect()
    private val faceRect = Rect()
    private val shadowRect = Rect()
    private var activeHighlight = false

    private val dividerPaint = Paint().apply {
        color = 0xFFE6E6E6.toInt()
        style = Paint.Style.FILL
        isAntiAlias = false
    }

    init {
        face.callback = this
        shadow.callback = this
        shadow.getPadding(shadowPad)
    }

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        faceRect.set(
            bounds.left + marginH,
            bounds.top,
            bounds.right - marginH,
            bounds.bottom
        )
        face.bounds = faceRect
        shadowRect.set(
            faceRect.left - shadowPad.left,
            faceRect.top - shadowPad.top,
            faceRect.right + shadowPad.right,
            faceRect.bottom + shadowPad.bottom
        )
        shadow.bounds = shadowRect
    }

    override fun draw(canvas: Canvas) {
        shadow.draw(canvas)
        face.draw(canvas)
        if (!activeHighlight && (cardType == TYPE_TOP || cardType == TYPE_MID)) {
            val y = (faceRect.bottom - 1).toFloat()
            canvas.drawRect(
                (faceRect.left + 1).toFloat(),
                y,
                (faceRect.right - 1).toFloat(),
                faceRect.bottom.toFloat(),
                dividerPaint
            )
        }
    }

    override fun isStateful(): Boolean = true

    override fun onStateChange(state: IntArray): Boolean {
        var pressed = false
        for (s in state) {
            if (s == android.R.attr.state_pressed ||
                s == android.R.attr.state_focused ||
                s == android.R.attr.state_selected
            ) {
                pressed = true
                break
            }
        }
        val highlightChanged = activeHighlight != pressed
        activeHighlight = pressed
        val faceChanged = face.setState(state)
        val shadowChanged = if (shadow.isStateful) shadow.setState(state) else false
        if (highlightChanged || faceChanged || shadowChanged) {
            invalidateSelf()
            return true
        }
        return false
    }

    override fun getPadding(padding: Rect): Boolean {
        padding.set(0, 0, 0, 0)
        return false
    }

    override fun setAlpha(alpha: Int) {
        shadow.alpha = alpha
        face.alpha = alpha
        dividerPaint.alpha = (alpha * 0xE6) / 255
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        face.colorFilter = colorFilter
        shadow.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun invalidateDrawable(who: Drawable) {
        invalidateSelf()
    }

    override fun scheduleDrawable(who: Drawable, what: Runnable, `when`: Long) {
        scheduleSelf(what, `when`)
    }

    override fun unscheduleDrawable(who: Drawable, what: Runnable) {
        unscheduleSelf(what)
    }
}
