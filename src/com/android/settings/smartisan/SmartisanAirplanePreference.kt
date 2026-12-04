package com.android.settings.smartisan

import android.app.Dialog
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ReplacementSpan
import android.util.AttributeSet
import android.view.Gravity
import android.view.LayoutInflater
import android.view.Window
import android.view.WindowManager
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceViewHolder
import androidx.preference.SwitchPreferenceCompat
import com.android.settings.R

class SmartisanAirplanePreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.preference.R.attr.switchPreferenceCompatStyle,
    defStyleRes: Int = 0,
) : SwitchPreferenceCompat(context, attrs, defStyleAttr, defStyleRes) {

    init {
        layoutResource = R.layout.smartisan_homepage_airplane_preference
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val infoBtn = holder.findViewById(R.id.smartisan_info_btn)
        infoBtn?.setOnClickListener { showAirplaneInfoPopup() }
    }

    private fun showAirplaneInfoPopup() {
        val ctx = context
        val dialog = Dialog(ctx)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val content = LayoutInflater.from(ctx).inflate(R.layout.smartisan_airplane_popup, null)
        val tv = content.findViewById<TextView>(R.id.smartisan_airplane_popup_text)
        val raw = ctx.getString(R.string.smartisan_airplane_info_message)
        val ssb = SpannableStringBuilder(raw)
        val marker = "/airplane/"
        val idx = raw.indexOf(marker)
        if (idx >= 0) {
            val d = ContextCompat.getDrawable(ctx, R.drawable.smartisan_popup_info_airplane)
            if (d != null) {
                val sz = (tv.textSize * 1.12f).toInt()
                d.setBounds(0, 0, sz, sz)
                ssb.setSpan(
                    CenteredDrawableSpan(d),
                    idx,
                    idx + marker.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }
        tv.text = ssb
        dialog.setContentView(content)
        dialog.setCanceledOnTouchOutside(true)
        dialog.setCancelable(true)
        dialog.window?.let { w ->
            w.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            val dm = ctx.resources.displayMetrics
            val lp = w.attributes
            lp.width = (dm.widthPixels * 0.90f).toInt()
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT
            lp.gravity = Gravity.CENTER
            w.attributes = lp
        }
        dialog.show()
    }

    private class CenteredDrawableSpan(private val drawable: Drawable) : ReplacementSpan() {
        override fun getSize(
            paint: Paint,
            text: CharSequence?,
            start: Int,
            end: Int,
            fm: Paint.FontMetricsInt?,
        ): Int = drawable.bounds.width() + 8

        override fun draw(
            canvas: Canvas,
            text: CharSequence?,
            start: Int,
            end: Int,
            x: Float,
            top: Int,
            y: Int,
            bottom: Int,
            paint: Paint,
        ) {
            val fm = paint.fontMetricsInt
            val transY = y + (fm.descent + fm.ascent - drawable.bounds.height()) / 2f
            canvas.save()
            canvas.translate(x + 4f, transY)
            drawable.draw(canvas)
            canvas.restore()
        }
    }
}
