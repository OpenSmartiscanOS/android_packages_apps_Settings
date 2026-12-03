package com.android.settings.smartisan

import android.app.AlertDialog
import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import androidx.preference.SwitchPreferenceCompat
import com.android.settings.R
import com.google.android.material.materialswitch.MaterialSwitch

class SmartisanAirplanePreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.preference.R.attr.switchPreferenceCompatStyle,
    defStyleRes: Int = 0,
) : SwitchPreferenceCompat(context, attrs, defStyleAttr, defStyleRes) {

    init {
        layoutResource = R.layout.smartisan_homepage_airplane_preference
        widgetLayoutResource = R.layout.settingslib_expressive_preference_switch
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val infoBtn = holder.findViewById(R.id.smartisan_info_btn)
        infoBtn?.setOnClickListener {
            AlertDialog.Builder(context)
                .setTitle(R.string.smartisan_airplane_info_title)
                .setMessage(R.string.smartisan_airplane_info_message)
                .setPositiveButton(android.R.string.ok, null)
                .show()
        }
    }
}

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

    init {
        layoutResource = R.layout.smartisan_homepage_flags_preference
    }
}
