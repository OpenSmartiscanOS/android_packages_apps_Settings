package com.android.settings.smartisan

import android.app.AlertDialog
import android.app.settings.SettingsEnums
import android.database.ContentObserver
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Display
import androidx.preference.SwitchPreferenceCompat
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.accessibility.TextReadingPreferenceFragment
import com.android.settings.core.SubSettingLauncher
import com.android.settings.display.AmbientPreferenceFragment
import com.android.settings.display.ColorModePreferenceFragment
import com.android.settings.display.NightDisplaySettings
import com.android.settings.display.ScreenTimeoutSettings
import com.android.settings.display.darkmode.DarkModeSettingsFragment
import com.android.settings.security.LockscreenDashboardFragment
import com.android.settingslib.widget.UntitledPreferenceCategory
import kotlin.math.exp
import kotlin.math.ln

class SmartisanDisplayFragment : SettingsPreferenceFragment() {

    private var displayManager: DisplayManager? = null
    private lateinit var autoRotatePref: SwitchPreferenceCompat
    private lateinit var brightnessSlider: SmartisanSliderPreference
    private lateinit var autoBrightnessPref: SwitchPreferenceCompat
    private lateinit var timeoutPref: SmartisanNavPreference
    private lateinit var darkThemePref: SmartisanNavPreference
    private lateinit var refreshRatePref: SmartisanNavPreference
    private lateinit var fontScalePref: SmartisanNavPreference

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            syncStates()
        }
    }

    override fun getMetricsCategory(): Int = SettingsEnums.DISPLAY

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        displayManager = ctx.getSystemService(DisplayManager::class.java)
        val cr = ctx.contentResolver

        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_screen_font)

        // Card 1: Auto-rotation (exact top item of A11 brightness_setting.xml)
        val g1 = UntitledPreferenceCategory(ctx).apply { key = "sd_g1" }
        screen.addPreference(g1)
        autoRotatePref = SwitchPreferenceCompat(ctx).apply {
            key = "sd_auto_rotate"
            setTitle(R.string.smartisan_disp_auto_rotate)
            setOnPreferenceChangeListener { _, newValue ->
                Settings.System.putInt(
                    cr,
                    Settings.System.ACCELEROMETER_ROTATION,
                    if (newValue as Boolean) 1 else 0
                )
                true
            }
        }
        g1.addPreference(autoRotatePref)

        // Card 2: Inline Brightness Slider + Auto-Brightness (exact A11 brightness_setting.xml)
        val g2 = UntitledPreferenceCategory(ctx).apply { key = "sd_g2" }
        screen.addPreference(g2)
        brightnessSlider = SmartisanSliderPreference(
            ctx,
            R.drawable.smartisan_ic_brightness_min,
            R.drawable.smartisan_ic_brightness_max
        ).apply {
            key = "sd_brightness_slider"
            max = 1000
            onProgressChanged = { progress, fromUser ->
                if (fromUser) {
                    val linear = sliderToLinearBrightness(progress)
                    try {
                        displayManager?.setBrightness(Display.DEFAULT_DISPLAY, linear)
                    } catch (_: Exception) {
                        Settings.System.putInt(
                            cr,
                            Settings.System.SCREEN_BRIGHTNESS,
                            (linear * 255f).toInt().coerceIn(1, 255)
                        )
                    }
                }
            }
        }
        g2.addPreference(brightnessSlider)

        autoBrightnessPref = SwitchPreferenceCompat(ctx).apply {
            key = "sd_auto_brightness"
            setTitle(R.string.smartisan_disp_auto_brightness_exact)
            setOnPreferenceChangeListener { _, newValue ->
                val mode = if (newValue as Boolean) {
                    Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
                } else {
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                }
                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, mode)
                true
            }
        }
        g2.addPreference(autoBrightnessPref)

        // Card 3: Screen Timeout + Smartisan TipsView
        val g3 = UntitledPreferenceCategory(ctx).apply { key = "sd_g3" }
        screen.addPreference(g3)
        timeoutPref = SmartisanNavPreference(ctx).apply {
            key = "sd_timeout"
            setTitle(R.string.smartisan_disp_screen_off_time)
            setOnPreferenceClickListener {
                launchSub(ScreenTimeoutSettings::class.java.name, R.string.smartisan_disp_screen_off_time)
                true
            }
        }
        g3.addPreference(timeoutPref)
        screen.addPreference(SmartisanTipsPreference(ctx).apply {
            key = "sd_timeout_tips"
            setTitle(R.string.smartisan_disp_auto_lock_tips_exact)
        })

        // Card 4: Lockscreen & Ambient Display
        val g4 = UntitledPreferenceCategory(ctx).apply { key = "sd_g4" }
        screen.addPreference(g4)
        g4.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sd_lockscreen"
            setTitle(R.string.lockscreen_settings_title)
            setOnPreferenceClickListener {
                launchSub(LockscreenDashboardFragment::class.java.name, R.string.lockscreen_settings_title)
                true
            }
        })
        g4.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sd_aod"
            setTitle(R.string.doze_always_on_title)
            setOnPreferenceClickListener {
                launchSub(AmbientPreferenceFragment::class.java.name, R.string.doze_always_on_title)
                true
            }
        })

        // Card 5: Color Temperature, Eye Protection, Dark Theme
        val g5 = UntitledPreferenceCategory(ctx).apply { key = "sd_g5" }
        screen.addPreference(g5)
        g5.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sd_color_mode"
            setTitle(R.string.smartisan_disp_color_temp_short)
            setOnPreferenceClickListener {
                launchSub(ColorModePreferenceFragment::class.java.name, R.string.smartisan_disp_color_temp_short)
                true
            }
        })
        g5.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sd_night_light"
            setTitle(R.string.smartisan_disp_eye_care_short)
            setOnPreferenceClickListener {
                launchSub(NightDisplaySettings::class.java.name, R.string.smartisan_disp_eye_care_short)
                true
            }
        })
        darkThemePref = SmartisanNavPreference(ctx).apply {
            key = "sd_dark_theme"
            setTitle(R.string.smartisan_wp_dark_theme)
            setOnPreferenceClickListener {
                launchSub(DarkModeSettingsFragment::class.java.name, R.string.dark_ui_mode)
                true
            }
        }
        g5.addPreference(darkThemePref)

        // Card 6: Screen Refresh Rate (exact A11 brightness_setting.xml item_screen_refresh_rate!)
        val g6 = UntitledPreferenceCategory(ctx).apply { key = "sd_g6" }
        screen.addPreference(g6)
        refreshRatePref = SmartisanNavPreference(ctx).apply {
            key = "sd_refresh_rate"
            setTitle(R.string.smartisan_disp_refresh_rate_exact)
            setOnPreferenceClickListener {
                showRefreshRateDialog()
                true
            }
        }
        g6.addPreference(refreshRatePref)

        // Card 7: System Font Size
        val g7 = UntitledPreferenceCategory(ctx).apply { key = "sd_g7" }
        screen.addPreference(g7)
        fontScalePref = SmartisanNavPreference(ctx).apply {
            key = "sd_font_size"
            setTitle(R.string.smartisan_disp_sys_font_size)
            setOnPreferenceClickListener {
                launchSub(TextReadingPreferenceFragment::class.java.name, R.string.smartisan_disp_sys_font_size)
                true
            }
        }
        g7.addPreference(fontScalePref)

        // Card 8: Status Bar Style (exact bottom item of A11 brightness_setting.xml!)
        val g8 = UntitledPreferenceCategory(ctx).apply { key = "sd_g8" }
        screen.addPreference(g8)
        g8.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sd_statusbar_style"
            setTitle(R.string.smartisan_disp_statusbar_style_exact)
            setOnPreferenceClickListener {
                launchSub(SmartisanRefinedSettingsFragment::class.java.name, R.string.smartisan_menu_refined)
                true
            }
        })

        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_screen_font)
        val cr = requireContext().contentResolver
        cr.registerContentObserver(Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION), false, observer)
        cr.registerContentObserver(Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS_MODE), false, observer)
        cr.registerContentObserver(Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS), false, observer)
        cr.registerContentObserver(Settings.System.getUriFor(Settings.System.SCREEN_OFF_TIMEOUT), false, observer)
        cr.registerContentObserver(Settings.System.getUriFor(Settings.System.FONT_SCALE), false, observer)
        syncStates()
    }

    override fun onStop() {
        super.onStop()
        requireContext().contentResolver.unregisterContentObserver(observer)
    }

    private fun syncStates() {
        if (!isAdded) return
        val cr = requireContext().contentResolver
        autoRotatePref.isChecked = Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
        autoBrightnessPref.isChecked = Settings.System.getInt(
            cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
        ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC

        val currentLinear = try {
            displayManager?.getBrightness(Display.DEFAULT_DISPLAY) ?: 0.5f
        } catch (_: Exception) {
            Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS, 128) / 255f
        }
        brightnessSlider.progress = linearBrightnessToSlider(currentLinear)

        val timeoutMs = Settings.System.getLong(cr, Settings.System.SCREEN_OFF_TIMEOUT, 60000L)
        timeoutPref.summary = formatTimeout(timeoutMs)

        val peakHz = Settings.System.getFloat(cr, Settings.System.PEAK_REFRESH_RATE, 120f)
        refreshRatePref.summary = if (peakHz > 65f) "120Hz" else "60Hz"

        val fontScale = Settings.System.getFloat(cr, Settings.System.FONT_SCALE, 1.0f)
        fontScalePref.summary = when {
            fontScale < 0.92f -> getString(R.string.smartisan_font_scale_small)
            fontScale > 1.08f -> getString(R.string.smartisan_font_scale_large)
            else -> getString(R.string.smartisan_font_scale_standard)
        }
        darkThemePref.summary = getString(
            if (SmartisanUiHelper.isSystemDarkMode(requireContext())) R.string.smartisan_state_on
            else R.string.smartisan_state_off
        )
    }

    private fun showRefreshRateDialog() {
        val ctx = requireContext()
        val cr = ctx.contentResolver
        val curHigh = Settings.System.getFloat(cr, Settings.System.PEAK_REFRESH_RATE, 120f) > 65f
        val items = arrayOf("120Hz", "60Hz")
        AlertDialog.Builder(ctx)
            .setTitle(R.string.smartisan_disp_refresh_rate_exact)
            .setSingleChoiceItems(items, if (curHigh) 0 else 1) { dlg, which ->
                Settings.System.putFloat(cr, Settings.System.PEAK_REFRESH_RATE, if (which == 0) 120f else 60f)
                syncStates()
                dlg.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun sliderToLinearBrightness(progress: Int): Float {
        val norm = (progress / 1000f).coerceIn(0f, 1f)
        return (0.005f * exp(norm * ln(200.0)).toFloat()).coerceIn(0.005f, 1.0f)
    }

    private fun linearBrightnessToSlider(linear: Float): Int {
        val clamped = linear.coerceIn(0.005f, 1.0f)
        val norm = (ln((clamped / 0.005f).toDouble()) / ln(200.0)).toFloat()
        return (norm * 1000f).toInt().coerceIn(0, 1000)
    }

    private fun formatTimeout(ms: Long): String {
        val sec = (ms / 1000L).coerceAtLeast(15L)
        return if (sec < 60L) {
            getString(R.string.smartisan_timeout_seconds, sec)
        } else {
            getString(R.string.smartisan_timeout_minutes, sec / 60L)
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
