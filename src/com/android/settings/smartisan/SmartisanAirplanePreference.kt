package com.android.settings.smartisan

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ImageSpan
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
                val sz = (tv.textSize * 1.15f).toInt()
                d.setBounds(0, 0, sz, sz)
                ssb.setSpan(ImageSpan(d, ImageSpan.ALIGN_BOTTOM), idx, idx + marker.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        tv.text = ssb
        SmartisanUiHelper.applySmartisanFont(content)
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
}
