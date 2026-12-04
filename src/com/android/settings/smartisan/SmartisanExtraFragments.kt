package com.android.settings.smartisan

import android.app.AlertDialog
import android.app.NotificationManager
import android.app.settings.SettingsEnums
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Bundle
import android.os.LocaleList
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.view.View
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceViewHolder
import androidx.preference.SwitchPreferenceCompat
import com.android.internal.app.LocalePicker
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.applications.manageapplications.ManageApplications
import com.android.settings.applications.specialaccess.SpecialAccessSettings
import com.android.settings.core.SubSettingLauncher
import com.android.settings.deviceinfo.StorageDashboardFragment
import com.android.settings.fuelgauge.batteryusage.PowerUsageSummary
import com.android.settings.gestures.PowerMenuSettings
import com.android.settings.gestures.SystemNavigationGestureSettings
import com.android.settings.language.LanguageAndRegionSettings
import com.android.settings.network.NetworkProviderCallsSmsFragment
import com.android.settings.notification.ConfigureNotificationSettings
import com.android.settings.notification.history.NotificationHistoryActivity
import com.android.settings.notification.modes.ZenModesListFragment
import com.android.settings.wfd.WifiDisplaySettings
import com.android.settingslib.widget.UntitledPreferenceCategory
import java.util.Locale

class SmartisanCheckPreference(
    context: Context,
    private var checkedState: Boolean = false,
    @DrawableRes private val checkIconRes: Int = R.drawable.smartisan_sel_check_s,
    private val iconSizeDp: Int = 18,
) : Preference(context) {

    init {
        layoutResource = R.layout.smartisan_check_item_preference
    }

    fun setCheckedState(checked: Boolean) {
        if (checkedState != checked) {
            checkedState = checked
            notifyChanged()
        }
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val mark = holder.findViewById(R.id.smartisan_check_mark) as? ImageView ?: return
        val px = (iconSizeDp * context.resources.displayMetrics.density).toInt()
        mark.layoutParams = mark.layoutParams.apply {
            width = px
            height = px
        }
        mark.setImageResource(checkIconRes)
        mark.visibility = if (checkedState) View.VISIBLE else View.INVISIBLE
    }
}

class SmartisanLocalePickerFragment : SettingsPreferenceFragment() {

    private data class LangEntry(val label: String, val locale: Locale)

    private val entries = listOf(
        LangEntry("简体中文", Locale.forLanguageTag("zh-Hans-CN")),
        LangEntry("繁體中文（台灣）", Locale.forLanguageTag("zh-Hant-TW")),
        LangEntry("繁體中文（香港）", Locale.forLanguageTag("zh-Hant-HK")),
        LangEntry("English (United States)", Locale.US),
        LangEntry("Deutsch", Locale.GERMANY),
        LangEntry("Français", Locale.FRANCE),
        LangEntry("한국어", Locale.KOREA),
        LangEntry("日本語", Locale.JAPAN),
        LangEntry("Русский", Locale.forLanguageTag("ru-RU")),
        LangEntry("Bahasa Indonesia", Locale.forLanguageTag("id-ID")),
    )

    override fun getMetricsCategory(): Int = SettingsEnums.USER_LOCALE_LIST

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        rebuild()
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_lang_picker_title)
    }

    private fun rebuild() {
        val ctx = requireContext()
        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_lang_picker_title)

        val current = Locale.getDefault()
        val g1 = UntitledPreferenceCategory(ctx).apply { key = "slp_g1" }
        screen.addPreference(g1)

        entries.forEachIndexed { idx, item ->
            val isCurrent = isSameLocale(current, item.locale)
            g1.addPreference(SmartisanCheckPreference(ctx, isCurrent).apply {
                key = "slp_$idx"
                title = item.label
                setOnPreferenceClickListener {
                    if (!isCurrent) {
                        confirmApplyLocale(item.label, item.locale)
                    }
                    true
                }
            })
        }

        val g2 = UntitledPreferenceCategory(ctx).apply { key = "slp_g2" }
        screen.addPreference(g2)
        g2.addPreference(SmartisanNavPreference(ctx).apply {
            key = "slp_more_region"
            setTitle(R.string.smartisan_lang_more_regions)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(LanguageAndRegionSettings::class.java.name)
                    .setTitleRes(R.string.smartisan_lang_more_regions)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        preferenceScreen = screen
    }

    private fun isSameLocale(a: Locale, b: Locale): Boolean {
        if (!a.language.equals(b.language, ignoreCase = true)) return false
        if (a.language.equals("zh", ignoreCase = true)) {
            return a.country.equals(b.country, ignoreCase = true)
        }
        return true
    }

    private fun confirmApplyLocale(label: String, target: Locale) {
        val ctx = requireContext()
        AlertDialog.Builder(ctx)
            .setTitle(R.string.smartisan_lang_picker_title)
            .setMessage(getString(R.string.smartisan_lang_switch_confirm, label))
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                try {
                    LocalePicker.updateLocales(LocaleList(target))
                    activity?.finish()
                } catch (_: Exception) {}
            }
            .show()
    }
}

class SmartisanAppsFragment : SettingsPreferenceFragment() {

    override fun getMetricsCategory(): Int = SettingsEnums.APPLICATIONS_ADVANCED

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_applications)

        val g1 = UntitledPreferenceCategory(ctx).apply { key = "sapp_g1" }
        screen.addPreference(g1)

        g1.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sapp_permissions"
            setTitle(R.string.smartisan_apps_permissions)
            setOnPreferenceClickListener {
                try { startActivity(Intent(Intent.ACTION_MANAGE_PERMISSIONS)) } catch (_: Exception) {}
                true
            }
        })

        g1.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sapp_manage_all"
            setTitle(R.string.smartisan_apps_manage_list)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(ManageApplications::class.java.name)
                    .setTitleRes(R.string.smartisan_apps_manage_list)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        g1.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sapp_default_apps"
            setTitle(R.string.smartisan_apps_default)
            setOnPreferenceClickListener {
                try { startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)) } catch (_: Exception) {}
                true
            }
        })

        g1.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sapp_special_access"
            setTitle(R.string.smartisan_apps_special_access)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(SpecialAccessSettings::class.java.name)
                    .setTitleRes(R.string.smartisan_apps_special_access)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        g1.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sapp_battery"
            setTitle(R.string.smartisan_apps_battery_opt)
            summary = readBatteryPercent(ctx)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(PowerUsageSummary::class.java.name)
                    .setTitleRes(R.string.smartisan_apps_battery_opt)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        g1.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sapp_storage"
            setTitle(R.string.smartisan_adv_storage)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(StorageDashboardFragment::class.java.name)
                    .setTitleRes(R.string.smartisan_adv_storage)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_applications)
    }

    private fun readBatteryPercent(ctx: Context): String {
        val intent = ctx.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        return if (level >= 0 && scale > 0) "${(level * 100) / scale}%" else ""
    }
}

class SmartisanShortcutFragment : SettingsPreferenceFragment() {

    override fun getMetricsCategory(): Int = SettingsEnums.SETTINGS_GESTURES

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        val cr = ctx.contentResolver
        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_shortcut_keys)

        val g1 = UntitledPreferenceCategory(ctx).apply { key = "ssh_g1" }
        screen.addPreference(g1)

        g1.addPreference(SmartisanNavPreference(ctx).apply {
            key = "ssh_nav_mode"
            setTitle(R.string.smartisan_shortcut_nav_mode)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(SystemNavigationGestureSettings::class.java.name)
                    .setTitleRes(R.string.smartisan_shortcut_nav_mode)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        val g2 = PreferenceCategory(ctx).apply {
            key = "ssh_g2"
            setTitle(R.string.smartisan_shortcut_power_section)
        }
        screen.addPreference(g2)

        g2.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "ssh_double_tap_power"
            setTitle(R.string.smartisan_shortcut_double_power_camera)
            isChecked = Settings.Secure.getInt(
                cr, Settings.Secure.CAMERA_DOUBLE_TAP_POWER_GESTURE_DISABLED, 0
            ) == 0
            setOnPreferenceChangeListener { _, newValue ->
                Settings.Secure.putInt(
                    cr,
                    Settings.Secure.CAMERA_DOUBLE_TAP_POWER_GESTURE_DISABLED,
                    if (newValue as Boolean) 0 else 1
                )
                true
            }
        })

        g2.addPreference(SmartisanNavPreference(ctx).apply {
            key = "ssh_power_long_press"
            setTitle(R.string.smartisan_shortcut_long_power)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(PowerMenuSettings::class.java.name)
                    .setTitleRes(R.string.smartisan_shortcut_long_power)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        val g3 = PreferenceCategory(ctx).apply {
            key = "ssh_g3"
            setTitle(R.string.smartisan_shortcut_wake_section)
        }
        screen.addPreference(g3)

        g3.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "ssh_pickup_wake"
            setTitle(R.string.smartisan_shortcut_pickup_wake)
            isChecked = Settings.Secure.getInt(cr, Settings.Secure.DOZE_PICK_UP_GESTURE, 1) == 1
            setOnPreferenceChangeListener { _, newValue ->
                Settings.Secure.putInt(
                    cr, Settings.Secure.DOZE_PICK_UP_GESTURE, if (newValue as Boolean) 1 else 0
                )
                true
            }
        })

        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_shortcut_keys)
    }
}

class SmartisanOneHandFragment : SettingsPreferenceFragment() {

    private lateinit var leftPref: SmartisanCheckPreference
    private lateinit var rightPref: SmartisanCheckPreference
    private lateinit var volDualPref: SmartisanDualChoicePreference

    override fun getMetricsCategory(): Int = SettingsEnums.SETTINGS_GESTURES

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        val cr = ctx.contentResolver
        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_one_handed)

        // Section 1: 左右手选项 with authentic Smartisan star icon (sub_a11_onehand.png!)
        val handGroup = PreferenceCategory(ctx).apply {
            key = "soh_hand_group"
            setTitle(R.string.smartisan_onehand_section_hand)
        }
        screen.addPreference(handGroup)

        val rightHanded = Settings.Global.getInt(cr, "smartisan_hand_habit", 1) == 1
        leftPref = SmartisanCheckPreference(
            ctx, !rightHanded, R.drawable.smartisan_ic_hand_star, iconSizeDp = 24
        ).apply {
            key = "soh_left"
            setTitle(R.string.smartisan_onehand_left)
            setOnPreferenceClickListener {
                Settings.Global.putInt(cr, "smartisan_hand_habit", 0)
                Settings.Global.putInt(cr, "volume_key_side_pref", 0)
                leftPref.setCheckedState(true)
                rightPref.setCheckedState(false)
                volDualPref.setSelected(0)
                true
            }
        }
        rightPref = SmartisanCheckPreference(
            ctx, rightHanded, R.drawable.smartisan_ic_hand_star, iconSizeDp = 24
        ).apply {
            key = "soh_right"
            setTitle(R.string.smartisan_onehand_right)
            setOnPreferenceClickListener {
                Settings.Global.putInt(cr, "smartisan_hand_habit", 1)
                Settings.Global.putInt(cr, "volume_key_side_pref", 1)
                leftPref.setCheckedState(false)
                rightPref.setCheckedState(true)
                volDualPref.setSelected(1)
                true
            }
        }
        handGroup.addPreference(leftPref)
        handGroup.addPreference(rightPref)

        screen.addPreference(SmartisanTipsPreference(ctx).apply {
            key = "soh_hand_tips"
            setTitle(R.string.smartisan_onehand_tips)
        })

        // Section 2: 侧面音量按键 dual-column phone diagram card (exact sub_a11_onehand.png!)
        val volGroup = PreferenceCategory(ctx).apply {
            key = "soh_vol_group"
            setTitle(R.string.smartisan_onehand_vol_section)
        }
        screen.addPreference(volGroup)
        val curVolSide = Settings.Global.getInt(cr, "volume_key_side_pref", if (rightHanded) 1 else 0)
        volDualPref = SmartisanDualChoicePreference(
            ctx,
            R.drawable.smartisan_vol_key_left,
            R.drawable.smartisan_vol_key_right,
            selectedIndex = curVolSide,
        ) { chosen ->
            Settings.Global.putInt(cr, "volume_key_side_pref", chosen)
        }.apply { key = "soh_vol_choice" }
        volGroup.addPreference(volDualPref)

        // Section 3: 单板块视图切换至多板块视图 diagram card (exact sub_a11_onehand.png!)
        val gridGroup = PreferenceCategory(ctx).apply {
            key = "soh_grid_group"
            setTitle(R.string.smartisan_onehand_multiblock_section)
        }
        screen.addPreference(gridGroup)
        val curGrid = Settings.Global.getInt(cr, "multi_block_grid_mode", 0).coerceIn(0, 1)
        gridGroup.addPreference(
            SmartisanDualChoicePreference(
                ctx,
                R.drawable.smartisan_grids_36,
                R.drawable.smartisan_grids_81,
                leftLabel = getString(R.string.smartisan_onehand_36_grids),
                rightLabel = getString(R.string.smartisan_onehand_81_grids),
                selectedIndex = curGrid,
            ) { chosen ->
                Settings.Global.putInt(cr, "multi_block_grid_mode", chosen)
            }.apply { key = "soh_grid_choice" }
        )

        // Section 4: A16 One-Handed Pull-Down Mode
        val g4 = UntitledPreferenceCategory(ctx).apply { key = "soh_g4" }
        screen.addPreference(g4)
        g4.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "soh_pull_down"
            setTitle(R.string.smartisan_onehand_pull_down)
            isChecked = Settings.Secure.getInt(cr, "one_handed_mode_enabled", 0) == 1
            setOnPreferenceChangeListener { _, newValue ->
                Settings.Secure.putInt(
                    cr, "one_handed_mode_enabled", if (newValue as Boolean) 1 else 0
                )
                true
            }
        })

        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_one_handed)
    }
}

class SmartisanTntFragment : SettingsPreferenceFragment() {

    private lateinit var modePref: SmartisanNavPreference

    override fun getMetricsCategory(): Int = SettingsEnums.SETTINGS_CONNECTED_DEVICE_CATEGORY

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_tnt)

        // Card 1: 模式切换 (exact ref_a11_tnt.png!)
        val g1 = UntitledPreferenceCategory(ctx).apply { key = "stnt_g1" }
        screen.addPreference(g1)
        modePref = SmartisanNavPreference(ctx).apply {
            key = "stnt_mode"
            setTitle(R.string.smartisan_tnt_mode_switch)
            setOnPreferenceClickListener {
                showModeDialog()
                true
            }
        }
        g1.addPreference(modePref)

        // Card 2: 无线 TNT (exact ref_a11_tnt.png!)
        val g2 = UntitledPreferenceCategory(ctx).apply { key = "stnt_g2" }
        screen.addPreference(g2)
        g2.addPreference(SmartisanNavPreference(ctx).apply {
            key = "stnt_wireless"
            setTitle(R.string.smartisan_tnt_wireless)
            setOnPreferenceClickListener {
                val castIntent = Intent(Intent.ACTION_MAIN).setPackage("com.bytedance.wirelesscast")
                val resolved = ctx.packageManager.queryIntentActivities(castIntent, 0).firstOrNull()
                if (resolved != null) {
                    try {
                        startActivity(Intent(Intent.ACTION_MAIN).apply {
                            component = ComponentName(
                                resolved.activityInfo.packageName,
                                resolved.activityInfo.name
                            )
                        })
                        return@setOnPreferenceClickListener true
                    } catch (_: Exception) {}
                }
                SubSettingLauncher(ctx)
                    .setDestination(WifiDisplaySettings::class.java.name)
                    .setTitleRes(R.string.smartisan_tnt_wireless)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        // Card 3: revone_phone_connect_tnt wireframe diagram + tips!
        val g3 = UntitledPreferenceCategory(ctx).apply { key = "stnt_g3" }
        screen.addPreference(g3)
        g3.addPreference(SmartisanIllustrationPreference(ctx, R.drawable.smartisan_tnt_phone_connect).apply {
            key = "stnt_illus_phone"
        })
        screen.addPreference(SmartisanTipsPreference(ctx).apply {
            key = "stnt_tips_phone"
            setTitle(R.string.smartisan_tnt_phone_connect_tips_exact)
        })

        // Section 4: 连接方式 + revone_connection_hint diagram + tips!
        val connCat = PreferenceCategory(ctx).apply {
            key = "stnt_conn_cat"
            setTitle(R.string.smartisan_tnt_connection_header)
        }
        screen.addPreference(connCat)
        connCat.addPreference(SmartisanIllustrationPreference(ctx, R.drawable.smartisan_tnt_connection_hint).apply {
            key = "stnt_illus_conn"
        })
        screen.addPreference(SmartisanTipsPreference(ctx).apply {
            key = "stnt_tips_conn"
            setTitle(R.string.smartisan_tnt_connection_tips_exact)
        })

        // Section 5: 操作方式 + revone_operation_method diagram + tips!
        val opCat = PreferenceCategory(ctx).apply {
            key = "stnt_op_cat"
            setTitle(R.string.smartisan_tnt_operation_header)
        }
        screen.addPreference(opCat)
        opCat.addPreference(SmartisanIllustrationPreference(ctx, R.drawable.smartisan_tnt_operation_method).apply {
            key = "stnt_illus_op"
        })
        screen.addPreference(SmartisanTipsPreference(ctx).apply {
            key = "stnt_tips_op"
            setTitle(R.string.smartisan_tnt_operation_tips_exact)
        })

        updateModeSummary()
        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_tnt)
        updateModeSummary()
    }

    private fun updateModeSummary() {
        val mirror = Settings.Global.getInt(requireContext().contentResolver, "tnt_mirror_mode", 0) == 1
        modePref.summary = getString(
            if (mirror) R.string.smartisan_tnt_mode_mirror else R.string.smartisan_tnt_mode_desktop
        )
    }

    private fun showModeDialog() {
        val ctx = requireContext()
        val cr = ctx.contentResolver
        val cur = Settings.Global.getInt(cr, "tnt_mirror_mode", 0)
        val items = arrayOf(
            getString(R.string.smartisan_tnt_mode_desktop),
            getString(R.string.smartisan_tnt_mode_mirror),
        )
        AlertDialog.Builder(ctx)
            .setTitle(R.string.smartisan_tnt_mode_switch)
            .setSingleChoiceItems(items, cur) { dlg, which ->
                Settings.Global.putInt(cr, "tnt_mirror_mode", which)
                updateModeSummary()
                dlg.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}

class SmartisanDualSimFragment : SettingsPreferenceFragment() {

    private lateinit var dualHabitPref: SmartisanCheckPreference
    private lateinit var singleHabitPref: SmartisanCheckPreference

    override fun getMetricsCategory(): Int = SettingsEnums.MOBILE_NETWORK_LIST

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        val cr = ctx.contentResolver
        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_dual_sim)

        // Card 1: SIM 卡 1 + SIM 卡 2 + sim_card_guide diagram (exact sub_a11_mobile.png!)
        val g1 = UntitledPreferenceCategory(ctx).apply { key = "sdu_g1" }
        screen.addPreference(g1)
        val sm = ctx.getSystemService(SubscriptionManager::class.java)
        val subs = try { sm?.activeSubscriptionInfoList ?: emptyList() } catch (_: Exception) { emptyList() }

        for (slot in 0..1) {
            val sub = subs.firstOrNull { it.simSlotIndex == slot }
            g1.addPreference(SmartisanNavPreference(ctx).apply {
                key = "sdu_sim_$slot"
                title = getString(R.string.smartisan_mobile_sim_slot, slot + 1)
                summary = sub?.displayName?.toString()
                setOnPreferenceClickListener {
                    if (sub != null) {
                        try {
                            startActivity(Intent("android.settings.NETWORK_OPERATOR_SETTINGS").apply {
                                putExtra(Settings.EXTRA_SUB_ID, sub.subscriptionId)
                            })
                        } catch (_: Exception) {}
                    }
                    true
                }
            })
        }
        g1.addPreference(SmartisanIllustrationPreference(ctx, R.drawable.smartisan_sim_card_guide).apply {
            key = "sdu_guide_img"
        })

        // Section 2: 双卡使用习惯 + dual illustration (exact sub_a11_mobile.png!)
        val habitCat = PreferenceCategory(ctx).apply {
            key = "sdu_habit_cat"
            setTitle(R.string.smartisan_sim_habit_section)
        }
        screen.addPreference(habitCat)
        val singleMode = Settings.Global.getInt(cr, "multi_sim_single_habit", 0) == 1
        dualHabitPref = SmartisanCheckPreference(ctx, !singleMode).apply {
            key = "sdu_habit_dual"
            setTitle(R.string.smartisan_sim_habit_dual)
            setOnPreferenceClickListener {
                Settings.Global.putInt(cr, "multi_sim_single_habit", 0)
                dualHabitPref.setCheckedState(true)
                singleHabitPref.setCheckedState(false)
                true
            }
        }
        singleHabitPref = SmartisanCheckPreference(ctx, singleMode).apply {
            key = "sdu_habit_single"
            setTitle(R.string.smartisan_sim_habit_single)
            setOnPreferenceClickListener {
                Settings.Global.putInt(cr, "multi_sim_single_habit", 1)
                dualHabitPref.setCheckedState(false)
                singleHabitPref.setCheckedState(true)
                true
            }
        }
        habitCat.addPreference(dualHabitPref)
        habitCat.addPreference(singleHabitPref)
        habitCat.addPreference(
            SmartisanDualChoicePreference(
                ctx,
                R.drawable.smartisan_sim_msg,
                R.drawable.smartisan_sim_dial,
                leftLabel = getString(R.string.smartisan_menu_messages),
                rightLabel = getString(R.string.smartisan_sim_symmetry_dialpad),
                selectedIndex = -1,
            ).apply { key = "sdu_habit_illus" }
        )
        screen.addPreference(SmartisanTipsPreference(ctx).apply {
            key = "sdu_habit_tips"
            setTitle(R.string.smartisan_sim_habit_tips)
        })

        // Section 3: 默认 SIM 卡
        val defCat = PreferenceCategory(ctx).apply {
            key = "sdu_def_cat"
            setTitle(R.string.smartisan_sim_default_section)
        }
        screen.addPreference(defCat)
        defCat.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sdu_calls_sms"
            setTitle(R.string.smartisan_sim_default_calls_sms)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(NetworkProviderCallsSmsFragment::class.java.name)
                    .setTitleRes(R.string.smartisan_menu_dual_sim)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_dual_sim)
    }
}

class SmartisanNotificationFragment : SettingsPreferenceFragment() {

    override fun getMetricsCategory(): Int = SettingsEnums.CONFIGURE_NOTIFICATION

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        val cr = ctx.contentResolver
        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_notifications)

        val g1 = UntitledPreferenceCategory(ctx).apply { key = "sntf_g1" }
        screen.addPreference(g1)

        g1.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sntf_app_list"
            setTitle(R.string.smartisan_notif_app_notifications)
            setOnPreferenceClickListener {
                try {
                    startActivity(Intent(Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS))
                } catch (_: Exception) {
                    SubSettingLauncher(ctx)
                        .setDestination(ConfigureNotificationSettings::class.java.name)
                        .setTitleRes(R.string.smartisan_menu_notifications)
                        .setSourceMetricsCategory(metricsCategory)
                        .launch()
                }
                true
            }
        })

        g1.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sntf_history"
            setTitle(R.string.smartisan_notif_history)
            setOnPreferenceClickListener {
                try { startActivity(Intent(ctx, NotificationHistoryActivity::class.java)) } catch (_: Exception) {}
                true
            }
        })

        val g2 = UntitledPreferenceCategory(ctx).apply { key = "sntf_g2" }
        screen.addPreference(g2)

        g2.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "sntf_lockscreen"
            setTitle(R.string.smartisan_notif_show_on_lockscreen)
            isChecked = Settings.Secure.getInt(cr, Settings.Secure.LOCK_SCREEN_SHOW_NOTIFICATIONS, 1) == 1
            setOnPreferenceChangeListener { _, newValue ->
                Settings.Secure.putInt(
                    cr,
                    Settings.Secure.LOCK_SCREEN_SHOW_NOTIFICATIONS,
                    if (newValue as Boolean) 1 else 0
                )
                true
            }
        })

        g2.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "sntf_dots"
            setTitle(R.string.smartisan_notif_badging)
            isChecked = Settings.Secure.getInt(cr, "notification_badging", 1) == 1
            setOnPreferenceChangeListener { _, newValue ->
                Settings.Secure.putInt(cr, "notification_badging", if (newValue as Boolean) 1 else 0)
                true
            }
        })

        val g3 = UntitledPreferenceCategory(ctx).apply { key = "sntf_g3" }
        screen.addPreference(g3)
        g3.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sntf_listener_access"
            setTitle(R.string.smartisan_notif_access)
            setOnPreferenceClickListener {
                try { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } catch (_: Exception) {}
                true
            }
        })

        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_notifications)
    }
}

class SmartisanDndFragment : SettingsPreferenceFragment() {

    private lateinit var allowCallsPref: SmartisanNavPreference
    private lateinit var repeatCallersSwitch: SwitchPreferenceCompat

    override fun getMetricsCategory(): Int = SettingsEnums.NOTIFICATION_ZEN_MODE

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_dnd)

        // Card 1: 防打扰模式 + 允许来电 + 起止时间/自动规则 + TipsView (exact A11 NoDisturb layout!)
        val g1 = UntitledPreferenceCategory(ctx).apply { key = "sdnd_g1" }
        screen.addPreference(g1)
        g1.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "sdnd_toggle"
            setTitle(R.string.smartisan_menu_dnd)
            isChecked = (nm?.zenMode ?: Settings.Global.ZEN_MODE_OFF) != Settings.Global.ZEN_MODE_OFF
            setOnPreferenceChangeListener { _, newValue ->
                val enable = newValue as Boolean
                try {
                    nm?.setInterruptionFilter(
                        if (enable) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                        else NotificationManager.INTERRUPTION_FILTER_ALL
                    )
                    Settings.Secure.putInt(ctx.contentResolver, "NoDisturbOn", if (enable) 1 else 0)
                } catch (_: Exception) {}
                true
            }
        })

        allowCallsPref = SmartisanNavPreference(ctx).apply {
            key = "sdnd_allow_calls"
            setTitle(R.string.smartisan_dnd_allow_calls)
            setOnPreferenceClickListener {
                showAllowCallsDialog(nm)
                true
            }
        }
        g1.addPreference(allowCallsPref)

        g1.addPreference(SmartisanNavPreference(ctx).apply {
            key = "sdnd_rules"
            setTitle(R.string.smartisan_dnd_schedule_exact)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(ZenModesListFragment::class.java.name)
                    .setTitleRes(R.string.smartisan_dnd_schedule_exact)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })
        screen.addPreference(SmartisanTipsPreference(ctx).apply {
            key = "sdnd_main_tips"
            setTitle(R.string.smartisan_dnd_main_tips)
        })

        // Card 2: 重复来电提示 + TipsView (bound to real NotificationManager.Policy!)
        val g2 = UntitledPreferenceCategory(ctx).apply { key = "sdnd_g2" }
        screen.addPreference(g2)
        repeatCallersSwitch = SwitchPreferenceCompat(ctx).apply {
            key = "sdnd_repeat_callers"
            setTitle(R.string.smartisan_dnd_repeat_callers)
            val policy = nm?.notificationPolicy
            isChecked = policy != null &&
                (policy.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_REPEAT_CALLERS) != 0
            setOnPreferenceChangeListener { _, newValue ->
                val curPolicy = nm?.notificationPolicy
                if (curPolicy != null) {
                    val cats = if (newValue as Boolean) {
                        curPolicy.priorityCategories or NotificationManager.Policy.PRIORITY_CATEGORY_REPEAT_CALLERS
                    } else {
                        curPolicy.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_REPEAT_CALLERS.inv()
                    }
                    try {
                        nm.notificationPolicy = NotificationManager.Policy(
                            cats,
                            curPolicy.priorityCallSenders,
                            curPolicy.priorityMessageSenders,
                            curPolicy.suppressedVisualEffects
                        )
                    } catch (_: Exception) {}
                }
                true
            }
        }
        g2.addPreference(repeatCallersSwitch)
        screen.addPreference(SmartisanTipsPreference(ctx).apply {
            key = "sdnd_repeat_tips"
            setTitle(R.string.smartisan_dnd_repeat_tips)
        })

        syncDndSummaries(nm)
        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_dnd)
        syncDndSummaries(requireContext().getSystemService(NotificationManager::class.java))
    }

    private fun syncDndSummaries(nm: NotificationManager?) {
        val policy = nm?.notificationPolicy
        val callsOn = policy != null &&
            (policy.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_CALLS) != 0
        allowCallsPref.summary = when {
            !callsOn -> getString(R.string.smartisan_dnd_calls_none)
            policy?.priorityCallSenders == NotificationManager.Policy.PRIORITY_SENDERS_STARRED ->
                getString(R.string.smartisan_dnd_calls_starred)
            policy?.priorityCallSenders == NotificationManager.Policy.PRIORITY_SENDERS_CONTACTS ->
                getString(R.string.smartisan_dnd_calls_contacts)
            else -> getString(R.string.smartisan_dnd_calls_any)
        }
    }

    private fun showAllowCallsDialog(nm: NotificationManager?) {
        val ctx = requireContext()
        val policy = nm?.notificationPolicy ?: return
        val items = arrayOf(
            getString(R.string.smartisan_dnd_calls_any),
            getString(R.string.smartisan_dnd_calls_contacts),
            getString(R.string.smartisan_dnd_calls_starred),
            getString(R.string.smartisan_dnd_calls_none),
        )
        val callsOn = (policy.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_CALLS) != 0
        val checked = when {
            !callsOn -> 3
            policy.priorityCallSenders == NotificationManager.Policy.PRIORITY_SENDERS_STARRED -> 2
            policy.priorityCallSenders == NotificationManager.Policy.PRIORITY_SENDERS_CONTACTS -> 1
            else -> 0
        }
        AlertDialog.Builder(ctx)
            .setTitle(R.string.smartisan_dnd_allow_calls)
            .setSingleChoiceItems(items, checked) { dlg, which ->
                val nextCats = if (which == 3) {
                    policy.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_CALLS.inv()
                } else {
                    policy.priorityCategories or NotificationManager.Policy.PRIORITY_CATEGORY_CALLS
                }
                val nextSenders = when (which) {
                    1 -> NotificationManager.Policy.PRIORITY_SENDERS_CONTACTS
                    2 -> NotificationManager.Policy.PRIORITY_SENDERS_STARRED
                    else -> NotificationManager.Policy.PRIORITY_SENDERS_ANY
                }
                try {
                    nm.notificationPolicy = NotificationManager.Policy(
                        nextCats,
                        nextSenders,
                        policy.priorityMessageSenders,
                        policy.suppressedVisualEffects
                    )
                } catch (_: Exception) {}
                syncDndSummaries(nm)
                dlg.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}

class SmartisanIdeaPillsFragment : SettingsPreferenceFragment() {

    override fun getMetricsCategory(): Int = SettingsEnums.SETTINGS_SYSTEM_CATEGORY

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        val cr = ctx.contentResolver
        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_idea_pills)

        val g1 = UntitledPreferenceCategory(ctx).apply { key = "sip_g1" }
        screen.addPreference(g1)
        g1.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "sip_enable"
            setTitle(R.string.smartisan_menu_idea_pills)
            isChecked = Settings.Global.getInt(cr, "idea_pills_enabled", 1) == 1
            setOnPreferenceChangeListener { _, newValue ->
                Settings.Global.putInt(cr, "idea_pills_enabled", if (newValue as Boolean) 1 else 0)
                true
            }
        })

        val g2 = UntitledPreferenceCategory(ctx).apply { key = "sip_g2" }
        screen.addPreference(g2)
        g2.addPreference(SmartisanIllustrationPreference(ctx, R.drawable.smartisan_video_ideapills).apply {
            key = "sip_banner"
        })

        screen.addPreference(SmartisanTipsPreference(ctx).apply {
            key = "sip_tips"
            setTitle(R.string.smartisan_idea_pills_tips)
        })

        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_idea_pills)
    }
}
