package com.android.settings.smartisan

import android.app.settings.SettingsEnums
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.nfc.NfcAdapter
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import androidx.preference.Preference
import androidx.preference.SwitchPreferenceCompat
import com.android.settings.R
import com.android.settings.backup.UserBackupSettingsActivity
import com.android.settings.core.BasePreferenceController
import com.android.settings.dashboard.DashboardFragment
import com.android.settings.network.PrivateDnsPreferenceController
import com.android.settings.network.VpnPreferenceController
import com.android.settingslib.core.AbstractPreferenceController
import com.android.settingslib.development.DevelopmentSettingsEnabler

class SmartisanMoreConnectivityFragment : DashboardFragment() {
    override fun getMetricsCategory(): Int = SettingsEnums.SETTINGS_NETWORK_CATEGORY
    override fun getLogTag(): String = "SmartisanMoreConn"
    override fun getPreferenceScreenResId(): Int = R.xml.smartisan_more_connectivity

    override fun createPreferenceControllers(context: Context): List<AbstractPreferenceController> {
        val vpnController = VpnPreferenceController(context)
        val dnsController = PrivateDnsPreferenceController(context)
        settingsLifecycle.addObserver(vpnController)
        settingsLifecycle.addObserver(dnsController)
        return listOf(vpnController, dnsController)
    }
}

class SmartisanAdvancedSettingsFragment : DashboardFragment() {
    override fun getMetricsCategory(): Int = SettingsEnums.SETTINGS_SYSTEM_CATEGORY
    override fun getLogTag(): String = "SmartisanAdvanced"
    override fun getPreferenceScreenResId(): Int = R.xml.smartisan_advanced_settings
}

class SmartisanLanguageInputFragment : DashboardFragment() {
    override fun getMetricsCategory(): Int = SettingsEnums.SETTINGS_LANGUAGE_CATEGORY
    override fun getLogTag(): String = "SmartisanLangInput"
    override fun getPreferenceScreenResId(): Int = R.xml.smartisan_language_input
}

class SmartisanWallpaperSettingsFragment : DashboardFragment() {
    override fun getMetricsCategory(): Int = SettingsEnums.DISPLAY
    override fun getLogTag(): String = "SmartisanWallpaper"
    override fun getPreferenceScreenResId(): Int = R.xml.smartisan_wallpaper_settings
}

class SmartisanLauncherSettingsFragment : DashboardFragment() {
    override fun getMetricsCategory(): Int = SettingsEnums.DISPLAY
    override fun getLogTag(): String = "SmartisanLauncher"
    override fun getPreferenceScreenResId(): Int = R.xml.smartisan_launcher_settings

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        super.onCreatePreferences(savedInstanceState, rootKey)
        bindGlobalIntSwitch("launcher_grid_theme", defaultVal = 0)
        bindSystemBoolStringSwitch("launcher_hide_lable", defaultVal = false)
        bindGlobalIntSwitch("original_launcher_wallpaper_blur_on", defaultVal = 1)
        bindGlobalIntSwitch("launcher_unlock_animation_enabled", defaultVal = 1)
        bindGlobalIntSwitch("icon_illumination", defaultVal = 0)
    }
}

class SmartisanRefinedSettingsFragment : DashboardFragment() {
    override fun getMetricsCategory(): Int = SettingsEnums.DISPLAY
    override fun getLogTag(): String = "SmartisanRefined"
    override fun getPreferenceScreenResId(): Int = R.xml.smartisan_refined_settings

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        super.onCreatePreferences(savedInstanceState, rootKey)
        bindSystemBoolStringSwitch("launcher_hide_badge", defaultVal = false)
        bindSystemBoolStringSwitch("launcher_badge_swipe_clean", defaultVal = false)
        bindGlobalIntSwitch("show_network_speed", defaultVal = 0)
        bindSystemBoolStringSwitch("display_charge_remain_time", defaultVal = false)
        bindGlobalIntSwitch("display_large_battery_in_lockscreen", defaultVal = 1)
        bindGlobalIntSwitch("contacts_dialpad_change_layout", defaultVal = 0)
    }
}

class SmartisanBigBangFragment : DashboardFragment() {
    override fun getMetricsCategory(): Int = SettingsEnums.SETTINGS_SYSTEM_CATEGORY
    override fun getLogTag(): String = "SmartisanBigBang"
    override fun getPreferenceScreenResId(): Int = R.xml.smartisan_bigbang_settings

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        super.onCreatePreferences(savedInstanceState, rootKey)
        bindGlobalIntSwitch("text_boom", defaultVal = 1)
        bindGlobalIntSwitch("big_bang_ocr", defaultVal = 0)
        val inGame = findPreference<SwitchPreferenceCompat>("big_bang_in_game")
        if (inGame != null) {
            val cr = requireContext().contentResolver
            val disabledInGame = Settings.Global.getInt(cr, "big_bang_disable_ocr_in_game", 1) == 1
            inGame.isChecked = !disabledInGame
            inGame.setOnPreferenceChangeListener { _, newValue ->
                val enableInGame = newValue as Boolean
                Settings.Global.putInt(cr, "big_bang_disable_ocr_in_game", if (enableInGame) 0 else 1)
                true
            }
        }
    }
}

private fun DashboardFragment.bindGlobalIntSwitch(key: String, defaultVal: Int) {
    val pref = findPreference<SwitchPreferenceCompat>(key) ?: return
    val cr = requireContext().contentResolver
    pref.isChecked = Settings.Global.getInt(cr, key, defaultVal) == 1
    pref.setOnPreferenceChangeListener { _, newValue ->
        Settings.Global.putInt(cr, key, if (newValue as Boolean) 1 else 0)
        true
    }
}

private fun DashboardFragment.bindSystemBoolStringSwitch(key: String, defaultVal: Boolean) {
    val pref = findPreference<SwitchPreferenceCompat>(key) ?: return
    val cr = requireContext().contentResolver
    val cur = Settings.System.getString(cr, key)
    pref.isChecked = if (cur == null) defaultVal else cur.equals("true", ignoreCase = true)
    pref.setOnPreferenceChangeListener { _, newValue ->
        try {
            Settings.System.putString(cr, key, (newValue as Boolean).toString())
            true
        } catch (_: Exception) {
            false
        }
    }
}

class SmartisanNfcEntryController(context: Context, key: String) :
    BasePreferenceController(context, key) {
    override fun getAvailabilityStatus(): Int =
        if (mContext.packageManager.hasSystemFeature(PackageManager.FEATURE_NFC)
            && NfcAdapter.getDefaultAdapter(mContext) != null
        ) AVAILABLE else UNSUPPORTED_ON_DEVICE
}

class SmartisanDeveloperOptionsController(context: Context, key: String) :
    BasePreferenceController(context, key) {
    override fun getAvailabilityStatus(): Int =
        if (DevelopmentSettingsEnabler.isDevelopmentSettingsEnabled(mContext)) {
            AVAILABLE
        } else {
            CONDITIONALLY_UNAVAILABLE
        }
}

class SmartisanBackupController(context: Context, key: String) :
    BasePreferenceController(context, key) {
    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun handlePreferenceTreeClick(preference: Preference): Boolean {
        if (!TextUtils.equals(preference.key, preferenceKey)) return false
        return try {
            mContext.startActivity(Intent(mContext, UserBackupSettingsActivity::class.java))
            true
        } catch (_: Exception) {
            false
        }
    }
}

class SmartisanThemeChooserController(context: Context, key: String) :
    SmartisanExternalActivityController(context, key) {
    override fun buildIntent() = Intent(Intent.ACTION_MAIN).apply {
        component = ComponentName(
            "com.smartisanos.launcher",
            "com.smartisanos.launcher.theme.ThemeChooserActivity"
        )
    }
}

class SmartisanSystemWallpaperController(context: Context, key: String) :
    BasePreferenceController(context, key) {

    private fun resolveWallpaperIntent(): Intent? {
        val pm = mContext.packageManager
        val picker = Intent(Intent.ACTION_SET_WALLPAPER).setPackage("com.android.wallpaper")
        if (pm.resolveActivity(picker, 0) != null) return picker
        val generic = Intent(Intent.ACTION_SET_WALLPAPER)
        return if (pm.resolveActivity(generic, 0) != null) generic else null
    }

    override fun getAvailabilityStatus(): Int =
        if (resolveWallpaperIntent() != null) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun handlePreferenceTreeClick(preference: Preference): Boolean {
        if (!TextUtils.equals(preference.key, preferenceKey)) return false
        val intent = resolveWallpaperIntent() ?: return false
        return try {
            mContext.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}

class SmartisanDefaultHomeController(context: Context, key: String) :
    SmartisanExternalActivityController(context, key) {
    override fun buildIntent() = Intent(Settings.ACTION_HOME_SETTINGS)
}
