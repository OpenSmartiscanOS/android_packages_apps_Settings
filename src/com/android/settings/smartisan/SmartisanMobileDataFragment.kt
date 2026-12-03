package com.android.settings.smartisan

import android.app.settings.SettingsEnums
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import androidx.preference.SwitchPreferenceCompat
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.core.SubSettingLauncher
import com.android.settings.datausage.DataUsageSummary
import com.android.settings.network.MobileNetworkListFragment
import com.android.settings.network.apn.ApnSettings
import com.android.settingslib.widget.UntitledPreferenceCategory

class SmartisanMobileDataFragment : SettingsPreferenceFragment() {

    private lateinit var simCategory: UntitledPreferenceCategory
    private lateinit var dataSwitch: SwitchPreferenceCompat
    private lateinit var roamingSwitch: SwitchPreferenceCompat

    override fun getMetricsCategory(): Int = SettingsEnums.MOBILE_NETWORK_LIST

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_mobile_data)

        // Card 1: Mobile Data + Roaming switches
        val dataCat = UntitledPreferenceCategory(ctx).apply { key = "smd_data_cat" }
        screen.addPreference(dataCat)

        dataSwitch = SwitchPreferenceCompat(ctx).apply {
            key = "smd_mobile_data"
            setTitle(R.string.smartisan_mobile_data_switch)
            setOnPreferenceChangeListener { _, newValue ->
                val enable = newValue as Boolean
                val tm = ctx.getSystemService(TelephonyManager::class.java)
                try {
                    tm?.setDataEnabledForReason(TelephonyManager.DATA_ENABLED_REASON_USER, enable)
                } catch (_: Exception) {
                    Settings.Global.putInt(ctx.contentResolver, Settings.Global.MOBILE_DATA, if (enable) 1 else 0)
                }
                true
            }
        }
        dataCat.addPreference(dataSwitch)

        roamingSwitch = SwitchPreferenceCompat(ctx).apply {
            key = "smd_roaming"
            setTitle(R.string.smartisan_mobile_roaming)
            setOnPreferenceChangeListener { _, newValue ->
                val enable = newValue as Boolean
                Settings.Global.putInt(ctx.contentResolver, Settings.Global.DATA_ROAMING, if (enable) 1 else 0)
                true
            }
        }
        dataCat.addPreference(roamingSwitch)

        // Card 2: Active SIM Cards
        simCategory = UntitledPreferenceCategory(ctx).apply { key = "smd_sims_cat" }
        screen.addPreference(simCategory)

        // Card 3: APN, Data Usage, and full A16 SIM / 5G settings
        val extraCat = UntitledPreferenceCategory(ctx).apply { key = "smd_extra_cat" }
        screen.addPreference(extraCat)

        extraCat.addPreference(SmartisanNavPreference(ctx).apply {
            key = "smd_apn"
            setTitle(R.string.smartisan_mobile_apn)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(ApnSettings::class.java.name)
                    .setTitleRes(R.string.smartisan_mobile_apn)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        extraCat.addPreference(SmartisanNavPreference(ctx).apply {
            key = "smd_usage"
            setTitle(R.string.smartisan_mobile_data_usage)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(DataUsageSummary::class.java.name)
                    .setTitleRes(R.string.smartisan_mobile_data_usage)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        extraCat.addPreference(SmartisanNavPreference(ctx).apply {
            key = "smd_all_a16"
            setTitle(R.string.smartisan_mobile_all_a16)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(MobileNetworkListFragment::class.java.name)
                    .setTitleRes(R.string.smartisan_menu_mobile_data)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_mobile_data)
        syncStates()
    }

    private fun syncStates() {
        val ctx = context ?: return
        val tm = ctx.getSystemService(TelephonyManager::class.java)
        dataSwitch.isChecked = try {
            tm?.isDataEnabled == true
        } catch (_: Exception) {
            Settings.Global.getInt(ctx.contentResolver, Settings.Global.MOBILE_DATA, 0) == 1
        }
        roamingSwitch.isChecked = Settings.Global.getInt(ctx.contentResolver, Settings.Global.DATA_ROAMING, 0) == 1

        simCategory.removeAll()
        val sm = ctx.getSystemService(SubscriptionManager::class.java)
        val subs = try { sm?.activeSubscriptionInfoList ?: emptyList() } catch (_: Exception) { emptyList() }
        if (subs.isEmpty()) {
            simCategory.addPreference(SmartisanCenterCardPreference(ctx).apply {
                key = "smd_no_sim"
                setTitle(R.string.smartisan_mobile_no_sim)
            })
        } else {
            for (sub in subs) {
                val slotNum = sub.simSlotIndex + 1
                val carrier = sub.displayName?.toString() ?: sub.carrierName?.toString() ?: ""
                simCategory.addPreference(SmartisanNavPreference(ctx).apply {
                    key = "smd_sim_${sub.subscriptionId}"
                    title = getString(R.string.smartisan_mobile_sim_slot, slotNum)
                    summary = carrier
                    setOnPreferenceClickListener {
                        val intent = Intent("android.settings.NETWORK_OPERATOR_SETTINGS").apply {
                            putExtra(Settings.EXTRA_SUB_ID, sub.subscriptionId)
                        }
                        try {
                            startActivity(intent)
                        } catch (_: Exception) {
                            SubSettingLauncher(ctx)
                                .setDestination(MobileNetworkListFragment::class.java.name)
                                .setTitleRes(R.string.smartisan_menu_mobile_data)
                                .setSourceMetricsCategory(metricsCategory)
                                .launch()
                        }
                        true
                    }
                })
            }
        }
    }
}
