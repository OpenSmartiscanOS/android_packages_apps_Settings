package com.android.settings.smartisan

import android.app.AlertDialog
import android.app.WallpaperManager
import android.app.settings.SettingsEnums
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.nfc.NfcAdapter
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.graphics.BitmapFactory
import android.provider.Settings
import android.text.TextUtils
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.SwitchPreferenceCompat
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.backup.UserBackupSettingsActivity
import com.android.settings.core.BasePreferenceController
import com.android.settings.dashboard.DashboardFragment
import com.android.settingslib.development.DevelopmentSettingsEnabler
import com.android.settingslib.widget.UntitledPreferenceCategory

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

internal object SmartisanThemeActions {

    fun launchSmartisanWallpaper(ctx: Context) {
        val pm = ctx.packageManager
        val smtWp = Intent(Intent.ACTION_SET_WALLPAPER).setPackage("com.smartisanos.wallpapers")
        if (pm.resolveActivity(smtWp, 0) != null) {
            try {
                ctx.startActivity(smtWp)
                return
            } catch (_: Exception) {}
        }
        try {
            ctx.startActivity(Intent(Intent.ACTION_SET_WALLPAPER))
        } catch (_: Exception) {}
    }

    fun launchSmartisanThemeChooser(ctx: Context) {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            component = ComponentName(
                "com.smartisanos.launcher",
                "com.smartisanos.launcher.theme.ThemeChooserActivity"
            )
            putExtra("from_settings", true)
        }
        try {
            ctx.startActivity(intent)
        } catch (_: Exception) {
            launchSmartisanWallpaper(ctx)
        }
    }

    fun showPageAnimDialog(ctx: Context, onUpdated: (() -> Unit)? = null) {
        val cr = ctx.contentResolver
        val cur = Settings.Global.getInt(cr, "launcher_page_animation", 0).coerceIn(0, 6)
        val labels = arrayOf(
            ctx.getString(R.string.smartisan_anim_default),
            ctx.getString(R.string.smartisan_anim_grid_flip),
            ctx.getString(R.string.smartisan_anim_cut_card),
            ctx.getString(R.string.smartisan_anim_shutter),
            ctx.getString(R.string.smartisan_anim_gather),
            ctx.getString(R.string.smartisan_anim_lattice_flip),
            ctx.getString(R.string.smartisan_anim_lattice_stretch),
        )
        AlertDialog.Builder(ctx)
            .setTitle(R.string.smartisan_theme_page_anim_exact)
            .setSingleChoiceItems(labels, cur) { dlg, which ->
                Settings.Global.putInt(cr, "launcher_page_animation", which)
                onUpdated?.invoke()
                dlg.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    fun showAppIconsDialog(ctx: Context) {
        val cr = ctx.contentResolver
        val cur = Settings.Global.getInt(cr, "use_smartisan_icon", 1) == 1
        val items = arrayOf(
            ctx.getString(R.string.smartisan_icons_smartisan_style),
            ctx.getString(R.string.smartisan_icons_default_style),
        )
        AlertDialog.Builder(ctx)
            .setTitle(R.string.smartisan_theme_app_icons)
            .setSingleChoiceItems(items, if (cur) 0 else 1) { dlg, which ->
                Settings.Global.putInt(cr, "use_smartisan_icon", if (which == 0) 1 else 0)
                dlg.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    fun loadLockWallpaperThumb(ctx: Context): BitmapDrawable? {
        return try {
            val wm = WallpaperManager.getInstance(ctx)
            val pfd: ParcelFileDescriptor? =
                wm.getWallpaperFile(WallpaperManager.FLAG_LOCK)
                    ?: wm.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)
            if (pfd != null) {
                pfd.use { fd ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
                    val bmp: Bitmap? = BitmapFactory.decodeFileDescriptor(fd.fileDescriptor, null, opts)
                    if (bmp != null) return BitmapDrawable(ctx.resources, bmp)
                }
            }
            val d = wm.drawable
            d as? BitmapDrawable
        } catch (_: Exception) {
            null
        }
    }
}

class SmartisanWallpaperSettingsFragment : SettingsPreferenceFragment() {

    override fun getMetricsCategory(): Int = SettingsEnums.SETTINGS_HOMEPAGE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_themes_wallpapers)

        val g1 = UntitledPreferenceCategory(ctx).apply { key = "swp_g1" }
        screen.addPreference(g1)

        val lockThumb = SmartisanThemeActions.loadLockWallpaperThumb(ctx)
        g1.addPreference(SmartisanRichPreviewPreference(ctx, useThumbnailFrame = true).apply {
            key = "swp_lockscreen"
            setTitle(R.string.smartisan_theme_lockscreen)
            setSummary(R.string.smartisan_theme_lockscreen_sub_exact)
            setIcon(R.drawable.smartisan_preview_grid_9)
            if (lockThumb != null) {
                customDrawable = lockThumb
            }
            setOnPreferenceClickListener {
                SmartisanThemeActions.launchSmartisanWallpaper(ctx)
                true
            }
        })

        g1.addPreference(SmartisanRichPreviewPreference(ctx, useThumbnailFrame = true).apply {
            key = "swp_launcher_theme"
            setTitle(R.string.smartisan_theme_launcher)
            setSummary(R.string.smartisan_theme_launcher_sub_exact)
            setIcon(R.drawable.smartisan_preview_grid_16)
            setOnPreferenceClickListener {
                SmartisanThemeActions.launchSmartisanThemeChooser(ctx)
                true
            }
        })

        g1.addPreference(SmartisanRichPreviewPreference(ctx, useThumbnailFrame = true).apply {
            key = "swp_page_anim"
            setTitle(R.string.smartisan_theme_page_anim_exact)
            setSummary(R.string.smartisan_theme_page_anim_sub_exact)
            setIcon(R.drawable.smartisan_preview_page_anim)
            setOnPreferenceClickListener {
                SmartisanThemeActions.showPageAnimDialog(ctx)
                true
            }
        })

        g1.addPreference(SmartisanRichPreviewPreference(ctx, useThumbnailFrame = false).apply {
            key = "swp_icons"
            setTitle(R.string.smartisan_theme_app_icons)
            setSummary(R.string.smartisan_theme_app_icons_sub_exact)
            setIcon(R.drawable.smartisan_ic_appstore_icons)
            setOnPreferenceClickListener {
                SmartisanThemeActions.showAppIconsDialog(ctx)
                true
            }
        })

        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_themes_wallpapers)
    }
}

class SmartisanLauncherSettingsFragment : SettingsPreferenceFragment() {

    private lateinit var defaultHomePref: SmartisanNavPreference

    override fun getMetricsCategory(): Int = SettingsEnums.DISPLAY

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        val cr = ctx.contentResolver
        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_launcher)

        // Card 1: Default Home App (exact top card of A11 sub_a11_launcher.png!)
        val g1 = UntitledPreferenceCategory(ctx).apply { key = "sls_g1" }
        screen.addPreference(g1)
        defaultHomePref = SmartisanNavPreference(ctx).apply {
            key = "sls_default_home"
            setTitle(R.string.smartisan_launcher_default_home_exact)
            setOnPreferenceClickListener {
                try { startActivity(Intent(Settings.ACTION_HOME_SETTINGS)) } catch (_: Exception) {}
                true
            }
        }
        g1.addPreference(defaultHomePref)

        // Section 2: 单板块视图 + 3-tier Phone Preview Card (exact sub_a11_launcher.png!)
        val modeCat = PreferenceCategory(ctx).apply {
            key = "sls_mode_cat"
            setTitle(R.string.smartisan_launcher_single_block_header)
        }
        screen.addPreference(modeCat)
        modeCat.addPreference(SmartisanLauncherPreviewPreference(ctx).apply {
            key = "sls_preview_card"
        })

        // Card 3: 桌面主题 + 桌面翻页动画 (exact launcher_settings_theme.xml!)
        val g3 = UntitledPreferenceCategory(ctx).apply { key = "sls_g3" }
        screen.addPreference(g3)
        g3.addPreference(SmartisanRichPreviewPreference(ctx, useThumbnailFrame = true).apply {
            key = "sls_theme"
            setTitle(R.string.smartisan_theme_launcher)
            setSummary(R.string.smartisan_theme_launcher_sub_exact)
            setIcon(R.drawable.smartisan_preview_grid_16)
            setOnPreferenceClickListener {
                SmartisanThemeActions.launchSmartisanThemeChooser(ctx)
                true
            }
        })
        g3.addPreference(SmartisanRichPreviewPreference(ctx, useThumbnailFrame = true).apply {
            key = "sls_page_anim"
            setTitle(R.string.smartisan_theme_page_anim_exact)
            setSummary(R.string.smartisan_theme_page_anim_sub_exact)
            setIcon(R.drawable.smartisan_preview_page_anim)
            setOnPreferenceClickListener {
                SmartisanThemeActions.showPageAnimDialog(ctx)
                true
            }
        })

        // Card 4: 桌面图标感知光影 + TipsView
        val g4 = UntitledPreferenceCategory(ctx).apply { key = "sls_g4" }
        screen.addPreference(g4)
        g4.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "sls_icon_light"
            setTitle(R.string.smartisan_launcher_icon_light_exact)
            isChecked = Settings.Global.getInt(cr, "icon_illumination", 0) == 1
            setOnPreferenceChangeListener { _, newValue ->
                Settings.Global.putInt(cr, "icon_illumination", if (newValue as Boolean) 1 else 0)
                true
            }
        })
        screen.addPreference(SmartisanTipsPreference(ctx).apply {
            key = "sls_icon_light_tips"
            setTitle(R.string.smartisan_launcher_icon_light_tips)
        })

        // Card 5: Hide app names & Unlock animation
        val g5 = UntitledPreferenceCategory(ctx).apply { key = "sls_g5" }
        screen.addPreference(g5)
        g5.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "sls_hide_label"
            setTitle(R.string.smartisan_launcher_hide_label)
            val cur = Settings.System.getString(cr, "launcher_hide_lable")
            isChecked = cur != null && cur.equals("true", ignoreCase = true)
            setOnPreferenceChangeListener { _, newValue ->
                try { Settings.System.putString(cr, "launcher_hide_lable", (newValue as Boolean).toString()) } catch (_: Exception) {}
                true
            }
        })
        g5.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "sls_unlock_anim"
            setTitle(R.string.smartisan_launcher_unlock_anim)
            isChecked = Settings.Global.getInt(cr, "launcher_unlock_animation_enabled", 1) == 1
            setOnPreferenceChangeListener { _, newValue ->
                Settings.Global.putInt(cr, "launcher_unlock_animation_enabled", if (newValue as Boolean) 1 else 0)
                true
            }
        })

        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_launcher)
        updateDefaultHomeSummary()
    }

    private fun updateDefaultHomeSummary() {
        val ctx = context ?: return
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val ri = ctx.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        val pkg = ri?.activityInfo?.packageName ?: ""
        defaultHomePref.summary = if (pkg == "com.smartisanos.launcher") {
            getString(R.string.smartisan_launcher_name_smartisan)
        } else {
            ri?.loadLabel(ctx.packageManager)?.toString() ?: ""
        }
    }
}

class SmartisanRefinedSettingsFragment : SettingsPreferenceFragment() {

    override fun getMetricsCategory(): Int = SettingsEnums.DISPLAY

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        val cr = ctx.contentResolver
        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_refined)

        // Card 1: 以百分比形式显示电量 (exact sub_a11_obsession.png Card 1!)
        val g1 = UntitledPreferenceCategory(ctx).apply { key = "sref_g1" }
        screen.addPreference(g1)
        g1.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "sref_battery_pct"
            setTitle(R.string.smartisan_refined_battery_percent)
            isChecked = Settings.System.getInt(cr, "status_bar_show_battery_percent", 1) == 1
            setOnPreferenceChangeListener { _, newValue ->
                Settings.System.putInt(
                    cr, "status_bar_show_battery_percent", if (newValue as Boolean) 1 else 0
                )
                true
            }
        })

        // Card 2: 显示实时网速 (exact sub_a11_obsession.png Card 2!)
        val g2 = UntitledPreferenceCategory(ctx).apply { key = "sref_g2" }
        screen.addPreference(g2)
        g2.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "sref_net_speed"
            setTitle(R.string.smartisan_refined_net_speed_exact)
            isChecked = Settings.Global.getInt(cr, "show_network_speed", 0) == 1
            setOnPreferenceChangeListener { _, newValue ->
                Settings.Global.putInt(cr, "show_network_speed", if (newValue as Boolean) 1 else 0)
                true
            }
        })

        // Card 3: 隐藏桌面图标名称 + 隐藏底部手势提示条 (wired to Launcher3 smartisan_hide_home_handle!)
        val g3 = UntitledPreferenceCategory(ctx).apply { key = "sref_g3" }
        screen.addPreference(g3)
        g3.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "sref_hide_label"
            setTitle(R.string.smartisan_launcher_hide_label)
            val cur = Settings.System.getString(cr, "launcher_hide_lable")
            isChecked = cur != null && cur.equals("true", ignoreCase = true)
            setOnPreferenceChangeListener { _, newValue ->
                try { Settings.System.putString(cr, "launcher_hide_lable", (newValue as Boolean).toString()) } catch (_: Exception) {}
                true
            }
        })
        g3.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "sref_hide_home_handle"
            setTitle(R.string.smartisan_refined_hide_home_handle)
            isChecked = Settings.Secure.getInt(cr, "smartisan_hide_home_handle", 1) == 1
            setOnPreferenceChangeListener { _, newValue ->
                Settings.Secure.putInt(cr, "smartisan_hide_home_handle", if (newValue as Boolean) 1 else 0)
                true
            }
        })

        // Card 4: 隐藏图标上的角标 + A11 illustration_hide_badge!
        val g4 = UntitledPreferenceCategory(ctx).apply { key = "sref_g4" }
        screen.addPreference(g4)
        g4.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "sref_hide_badge"
            setTitle(R.string.smartisan_refined_hide_badge_exact)
            val cur = Settings.System.getString(cr, "launcher_hide_badge")
            isChecked = cur != null && cur.equals("true", ignoreCase = true)
            setOnPreferenceChangeListener { _, newValue ->
                try { Settings.System.putString(cr, "launcher_hide_badge", (newValue as Boolean).toString()) } catch (_: Exception) {}
                true
            }
        })
        g4.addPreference(SmartisanIllustrationPreference(ctx, R.drawable.smartisan_illus_hide_badge).apply {
            key = "sref_hide_badge_illus"
        })

        // Card 5: 紧贴屏幕横扫清除角标 + A11 illustration_badge_swipe_clean!
        val g5 = UntitledPreferenceCategory(ctx).apply { key = "sref_g5" }
        screen.addPreference(g5)
        g5.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "sref_swipe_badge"
            setTitle(R.string.smartisan_refined_swipe_badge_exact)
            val cur = Settings.System.getString(cr, "launcher_badge_swipe_clean")
            isChecked = cur != null && cur.equals("true", ignoreCase = true)
            setOnPreferenceChangeListener { _, newValue ->
                try { Settings.System.putString(cr, "launcher_badge_swipe_clean", (newValue as Boolean).toString()) } catch (_: Exception) {}
                true
            }
        })
        g5.addPreference(SmartisanIllustrationPreference(ctx, R.drawable.smartisan_illus_swipe_badge).apply {
            key = "sref_swipe_badge_illus"
        })

        // Section 6: 拨号面板模式 dual-column red-check card!
        val dialCat = PreferenceCategory(ctx).apply {
            key = "sref_dial_cat"
            setTitle(R.string.smartisan_refined_dialpad_section)
        }
        screen.addPreference(dialCat)
        val curDial = Settings.Global.getInt(cr, "contacts_dialpad_change_layout", 0).coerceIn(0, 1)
        dialCat.addPreference(
            SmartisanDualChoicePreference(
                ctx,
                R.drawable.smartisan_dialpad_left,
                R.drawable.smartisan_dialpad_right,
                selectedIndex = curDial,
            ) { chosen ->
                Settings.Global.putInt(cr, "contacts_dialpad_change_layout", chosen)
            }.apply { key = "sref_dial_choice" }
        )

        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_refined)
    }
}

class SmartisanBigBangFragment : SettingsPreferenceFragment() {

    override fun getMetricsCategory(): Int = SettingsEnums.SETTINGS_SYSTEM_CATEGORY

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        val cr = ctx.contentResolver
        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_big_bang)

        // Card 1: 大爆炸 switch + exact A11 description tips (ref_a11_bigbang.png!)
        val g1 = UntitledPreferenceCategory(ctx).apply { key = "sbb_g1" }
        screen.addPreference(g1)
        g1.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "sbb_enable"
            setTitle(R.string.smartisan_menu_big_bang)
            isChecked = Settings.Global.getInt(cr, "text_boom", 1) == 1
            setOnPreferenceChangeListener { _, newValue ->
                Settings.Global.putInt(cr, "text_boom", if (newValue as Boolean) 1 else 0)
                true
            }
        })
        screen.addPreference(SmartisanTipsPreference(ctx).apply {
            key = "sbb_desc_tips"
            setTitle(R.string.smartisan_bigbang_full_tips)
        })

        // Card 2: Blue Big Bang banner illustration card + caption (exact ref_a11_bigbang.png!)
        val g2 = UntitledPreferenceCategory(ctx).apply { key = "sbb_g2" }
        screen.addPreference(g2)
        g2.addPreference(SmartisanIllustrationPreference(ctx, R.drawable.smartisan_video_bigbang).apply {
            key = "sbb_banner"
        })
        screen.addPreference(SmartisanTipsPreference(ctx).apply {
            key = "sbb_banner_caption"
            setTitle(R.string.smartisan_bigbang_video_caption)
        })

        // Card 3: OCR & Game options
        val g3 = UntitledPreferenceCategory(ctx).apply { key = "sbb_g3" }
        screen.addPreference(g3)
        g3.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "sbb_ocr"
            setTitle(R.string.smartisan_bigbang_ocr)
            isChecked = Settings.Global.getInt(cr, "big_bang_ocr", 1) == 1
            setOnPreferenceChangeListener { _, newValue ->
                Settings.Global.putInt(cr, "big_bang_ocr", if (newValue as Boolean) 1 else 0)
                true
            }
        })
        g3.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "sbb_in_game"
            setTitle(R.string.smartisan_bigbang_in_game)
            val disabledInGame = Settings.Global.getInt(cr, "big_bang_disable_ocr_in_game", 1) == 1
            isChecked = !disabledInGame
            setOnPreferenceChangeListener { _, newValue ->
                val enableInGame = newValue as Boolean
                Settings.Global.putInt(cr, "big_bang_disable_ocr_in_game", if (enableInGame) 0 else 1)
                true
            }
        })

        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_big_bang)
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
