package com.android.settings.smartisan

import android.content.Context
import android.util.AttributeSet
import android.widget.ImageView
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.android.settings.R
import com.google.android.material.materialswitch.MaterialSwitch
import java.util.Locale

class SmartisanGpsPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.preference.R.attr.preferenceStyle,
    defStyleRes: Int = 0,
) : Preference(context, attrs, defStyleAttr, defStyleRes) {

    private var checked: Boolean = false
    private var switchView: MaterialSwitch? = null
    var onSwitchToggled: ((Boolean) -> Unit)? = null

    init {
        layoutResource = R.layout.smartisan_homepage_gps_preference
    }

    fun setChecked(isChecked: Boolean) {
        if (checked == isChecked && switchView?.isChecked == isChecked) {
            return
        }
        checked = isChecked
        switchView?.let { sw ->
            sw.setOnCheckedChangeListener(null)
            sw.isChecked = isChecked
            bindSwitchListener(sw)
        }
    }

    fun isChecked(): Boolean = checked

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val sw = holder.findViewById(R.id.smartisan_gps_switch) as? MaterialSwitch
        switchView = sw
        if (sw != null) {
            sw.setOnCheckedChangeListener(null)
            sw.isChecked = checked
            sw.isEnabled = isEnabled
            bindSwitchListener(sw)
        }
    }

    private fun bindSwitchListener(sw: MaterialSwitch) {
        sw.setOnCheckedChangeListener { _, isChecked ->
            if (checked != isChecked) {
                checked = isChecked
                onSwitchToggled?.invoke(isChecked)
            }
        }
    }
}

class SmartisanLanguageFlagsPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.preference.R.attr.preferenceStyle,
    defStyleRes: Int = 0,
) : Preference(context, attrs, defStyleAttr, defStyleRes) {

    private data class FlagSpec(val country: String, val lang: String, val drawableRes: Int)

    private val defaultFlags = listOf(
        FlagSpec("CN", "zh", R.drawable.smartisan_flag_china),
        FlagSpec("DE", "de", R.drawable.smartisan_flag_germany),
        FlagSpec("US", "en", R.drawable.smartisan_flag_usa),
        FlagSpec("FR", "fr", R.drawable.smartisan_flag_france),
        FlagSpec("KR", "ko", R.drawable.smartisan_flag_korea),
        FlagSpec("JP", "ja", R.drawable.smartisan_flag_japan),
    )

    private val viewIds = intArrayOf(
        R.id.smartisan_flag_0,
        R.id.smartisan_flag_1,
        R.id.smartisan_flag_2,
        R.id.smartisan_flag_3,
        R.id.smartisan_flag_4,
        R.id.smartisan_flag_5,
    )

    init {
        layoutResource = R.layout.smartisan_homepage_flags_preference
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val current = Locale.getDefault()
        val matchIdx = defaultFlags.indexOfFirst {
            it.country.equals(current.country, ignoreCase = true) ||
                    it.lang.equals(current.language, ignoreCase = true)
        }
        val ordered = if (matchIdx > 0) {
            val mutable = defaultFlags.toMutableList()
            val hit = mutable.removeAt(matchIdx)
            mutable.add(0, hit)
            mutable
        } else {
            defaultFlags
        }
        for (i in viewIds.indices) {
            (holder.findViewById(viewIds[i]) as? ImageView)
                ?.setImageResource(ordered[i].drawableRes)
        }
    }
}
