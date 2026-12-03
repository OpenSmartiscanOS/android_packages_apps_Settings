package com.android.settings.smartisan

import android.app.settings.SettingsEnums
import android.os.Bundle
import android.os.SystemProperties
import android.provider.Settings
import androidx.preference.SwitchPreferenceCompat
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.accessibility.TextReadingPreferenceFragment
import com.android.settings.core.SubSettingLauncher
import com.android.settings.development.DevelopmentSettingsDashboardFragment
import com.android.settings.users.UserSettings
import com.android.settingslib.widget.UntitledPreferenceCategory

/**
 * Reconstructs A11 SettingsSmartisan Experimental (DevelopingSettings / 开发功能设置项).
 */
class SmartisanExperimentalFragment : SettingsPreferenceFragment() {

    override fun getMetricsCategory(): Int = SettingsEnums.SETTINGS_HOMEPAGE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        val cr = ctx.contentResolver
        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_experimental)

        // Group 1: Multi-user & Screen Zoom / Font
        val g1 = UntitledPreferenceCategory(ctx).apply { key = "sexp_g1" }
        screen.addPreference(g1)
        g1.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sexp_multi_user"
            setTitle(R.string.smartisan_adv_multi_user)
            setOnPreferenceClickListener {
                launchSub(UserSettings::class.java.name, R.string.smartisan_adv_multi_user)
                true
            }
        })
        g1.addPreference(globalSwitch(ctx, "sexp_zoom_mode", R.string.smartisan_exp_zoom_mode, "sm_zoom_screen_enabled", 1))
        g1.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sexp_font_size"
            setTitle(R.string.smartisan_disp_font_and_zoom)
            setOnPreferenceClickListener {
                launchSub(TextReadingPreferenceFragment::class.java.name, R.string.accessibility_text_reading_options_title)
                true
            }
        })

        // Group 2: Smartisan TNT / Window / Input Experimental Flags
        val g2 = UntitledPreferenceCategory(ctx).apply { key = "sexp_g2" }
        screen.addPreference(g2)
        g2.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "sexp_dp_lane"
            setTitle(R.string.smartisan_exp_dp_lane)
            isChecked = Settings.Global.getInt(cr, "revone_dp_lane_num", 4) == 2
            setOnPreferenceChangeListener { _, newValue ->
                Settings.Global.putInt(cr, "revone_dp_lane_num", if (newValue as Boolean) 2 else 4)
                true
            }
        })
        g2.addPreference(globalSwitch(ctx, "sexp_drag_tnt", R.string.smartisan_exp_drag_windows, "allow_drag_tnt_windows", 1))
        g2.addPreference(globalSwitch(ctx, "sexp_move_task", R.string.smartisan_exp_move_task, "allow_move_task_directly", 0))
        g2.addPreference(globalSwitch(ctx, "sexp_mm_enter", R.string.smartisan_exp_mm_enter, "mm_enter_to_send_key", 1))
        g2.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "sexp_swap"
            setTitle(R.string.smartisan_exp_memory_swap)
            isChecked = SystemProperties.getBoolean("persist.vendor.bytedanceswap.enable", false)
            setOnPreferenceChangeListener { _, newValue ->
                try {
                    SystemProperties.set("persist.vendor.bytedanceswap.enable", if (newValue as Boolean) "true" else "false")
                } catch (_: Exception) {}
                true
            }
        })

        // Group 3: Big Bang & Debug
        val g3 = UntitledPreferenceCategory(ctx).apply { key = "sexp_g3" }
        screen.addPreference(g3)
        g3.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sexp_big_bang"
            setTitle(R.string.smartisan_exp_big_bang_area)
            setOnPreferenceClickListener {
                launchSub(SmartisanBigBangFragment::class.java.name, R.string.smartisan_menu_big_bang)
                true
            }
        })
        g3.addPreference(globalSwitch(ctx, "sexp_leak_canary", R.string.smartisan_exp_leak_canary, "open_close_leak_canary", 0))
        g3.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sexp_dev_options"
            setTitle(R.string.smartisan_adv_developer)
            setOnPreferenceClickListener {
                launchSub(DevelopmentSettingsDashboardFragment::class.java.name, R.string.development_settings_title)
                true
            }
        })

        screen.addPreference(SmartisanTipsPreference(ctx).apply {
            key = "sexp_tips"
            setTitle(R.string.smartisan_exp_tips)
        })

        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_experimental)
    }

    private fun globalSwitch(
        ctx: android.content.Context,
        key: String,
        titleRes: Int,
        settingKey: String,
        defaultVal: Int,
    ): SwitchPreferenceCompat {
        val cr = ctx.contentResolver
        return SwitchPreferenceCompat(ctx).apply {
            this.key = key
            setTitle(titleRes)
            isChecked = Settings.Global.getInt(cr, settingKey, defaultVal) == 1
            setOnPreferenceChangeListener { _, newValue ->
                Settings.Global.putInt(cr, settingKey, if (newValue as Boolean) 1 else 0)
                true
            }
        }
    }

    private fun launchSub(dest: String, titleRes: Int) {
        SubSettingLauncher(requireContext())
            .setDestination(dest)
            .setTitleRes(titleRes)
            .setSourceMetricsCategory(metricsCategory)
            .launch()
    }
}
