package com.android.settings.smartisan

import android.app.settings.SettingsEnums
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.Bundle
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.SwitchPreferenceCompat
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.core.SubSettingLauncher
import com.android.settings.network.NetworkProviderSettings
import com.android.settings.wifi.AddNetworkFragment
import com.android.settings.wifi.ConfigureWifiSettings
import com.android.settings.wifi.WifiDialogActivity
import com.android.settings.wifi.WifiPickerTrackerHelper
import com.android.settings.wifi.details.WifiNetworkDetailsFragment
import com.android.settings.wifi.savedaccesspoints2.SavedAccessPointsWifiSettings2
import com.android.settingslib.widget.UntitledPreferenceCategory
import com.android.wifitrackerlib.WifiEntry
import com.android.wifitrackerlib.WifiPickerTracker

class SmartisanWifiFragment : SettingsPreferenceFragment(),
    WifiPickerTracker.WifiPickerTrackerCallback {

    private var wifiManager: WifiManager? = null
    private var trackerHelper: WifiPickerTrackerHelper? = null
    private var tracker: WifiPickerTracker? = null

    private lateinit var masterSwitch: SwitchPreferenceCompat
    private lateinit var networksCategory: UntitledPreferenceCategory
    private lateinit var extraCategory: UntitledPreferenceCategory

    override fun getMetricsCategory(): Int = SettingsEnums.SETTINGS_NETWORK_CATEGORY

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        wifiManager = ctx.getSystemService(WifiManager::class.java)
        trackerHelper = WifiPickerTrackerHelper(settingsLifecycle, ctx, this)
        tracker = trackerHelper?.wifiPickerTracker

        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_wlan)

        val switchCat = UntitledPreferenceCategory(ctx).apply { key = "smartisan_wifi_switch_cat" }
        screen.addPreference(switchCat)

        masterSwitch = SwitchPreferenceCompat(ctx).apply {
            key = "smartisan_wifi_master"
            setTitle(R.string.smartisan_menu_wlan)
            isChecked = wifiManager?.isWifiEnabled == true
            setOnPreferenceChangeListener { _, newValue ->
                val enable = newValue as Boolean
                wifiManager?.isWifiEnabled = enable
                true
            }
        }
        switchCat.addPreference(masterSwitch)

        networksCategory = UntitledPreferenceCategory(ctx).apply { key = "smartisan_wifi_list_cat" }
        screen.addPreference(networksCategory)

        extraCategory = UntitledPreferenceCategory(ctx).apply { key = "smartisan_wifi_extra_cat" }
        screen.addPreference(extraCategory)

        extraCategory.addPreference(SmartisanNavPreference(ctx).apply {
            key = "smartisan_wifi_add"
            setTitle(R.string.wifi_add_network)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(AddNetworkFragment::class.java.name)
                    .setTitleRes(R.string.wifi_add_network)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })
        extraCategory.addPreference(SmartisanNavPreference(ctx).apply {
            key = "smartisan_wifi_saved"
            setTitle(R.string.wifi_saved_access_points_label)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(SavedAccessPointsWifiSettings2::class.java.name)
                    .setTitleRes(R.string.wifi_saved_access_points_label)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })
        extraCategory.addPreference(SmartisanNavPreference(ctx).apply {
            key = "smartisan_wifi_prefs"
            setTitle(R.string.wifi_configure_settings_preference_title)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(ConfigureWifiSettings::class.java.name)
                    .setTitleRes(R.string.wifi_configure_settings_preference_title)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })
        extraCategory.addPreference(SmartisanNavPreference(ctx).apply {
            key = "smartisan_wifi_a16_internet"
            setTitle(R.string.smartisan_wifi_advanced_internet)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(NetworkProviderSettings::class.java.name)
                    .setTitleRes(R.string.provider_internet_settings)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_wlan)
        updateWifiList()
    }

    override fun onWifiStateChanged() {
        updateWifiList()
    }

    override fun onWifiEntriesChanged() {
        updateWifiList()
    }

    override fun onNumSavedNetworksChanged() {
        updateWifiList()
    }

    override fun onNumSavedSubscriptionsChanged() {
        updateWifiList()
    }

    private fun updateWifiList() {
        if (!isAdded) return
        val ctx = context ?: return
        val wm = wifiManager
        val state = tracker?.wifiState ?: wm?.wifiState ?: WifiManager.WIFI_STATE_DISABLED
        val enabled = state == WifiManager.WIFI_STATE_ENABLED || state == WifiManager.WIFI_STATE_ENABLING
        masterSwitch.isChecked = enabled

        networksCategory.removeAll()
        if (!enabled) {
            networksCategory.isVisible = false
            return
        }

        val entries = ArrayList<WifiEntry>()
        tracker?.connectedWifiEntry?.let { entries.add(it) }
        tracker?.wifiEntries?.let { list ->
            for (e in list) {
                if (e.level != WifiEntry.WIFI_LEVEL_UNREACHABLE) {
                    entries.add(e)
                }
            }
        }

        networksCategory.isVisible = entries.isNotEmpty()
        for (entry in entries) {
            val pref = SmartisanDetailItemPreference(ctx).apply {
                key = "wifi_${entry.key}"
                title = entry.title
                val summaryText = entry.getSummary(false)
                summary = if (summaryText.isNullOrEmpty()) null else summaryText
                setIcon(wifiSignalDrawable(entry))
                showDetailButton = true
                detailHighlighted = entry.connectedState == WifiEntry.CONNECTED_STATE_CONNECTED || entry.isSaved
                onDetailClick = { openWifiDetails(ctx, entry) }
                setOnPreferenceClickListener {
                    handleEntryClick(ctx, entry)
                    true
                }
            }
            networksCategory.addPreference(pref)
        }
    }

    private fun handleEntryClick(ctx: Context, entry: WifiEntry) {
        if (entry.connectedState == WifiEntry.CONNECTED_STATE_CONNECTED) {
            openWifiDetails(ctx, entry)
            return
        }
        if (entry.shouldEditBeforeConnect()) {
            val intent = Intent(ctx, WifiDialogActivity::class.java).apply {
                putExtra(WifiDialogActivity.KEY_CHOSEN_WIFIENTRY_KEY, entry.key)
            }
            startActivity(intent)
        } else if (entry.canConnect()) {
            entry.connect(null)
        } else if (entry.canSignIn()) {
            entry.signIn(null)
        } else {
            openWifiDetails(ctx, entry)
        }
    }

    private fun openWifiDetails(ctx: Context, entry: WifiEntry) {
        val args = Bundle().apply {
            putString(WifiNetworkDetailsFragment.KEY_CHOSEN_WIFIENTRY_KEY, entry.key)
        }
        SubSettingLauncher(ctx)
            .setDestination(WifiNetworkDetailsFragment::class.java.name)
            .setTitleText(entry.title)
            .setArguments(args)
            .setSourceMetricsCategory(metricsCategory)
            .launch()
    }

    private fun wifiSignalDrawable(entry: WifiEntry): Int {
        val lvl = entry.level.coerceIn(0, 4)
        val locked = entry.security != WifiEntry.SECURITY_NONE && entry.security != WifiEntry.SECURITY_OWE
        return if (locked) {
            when (lvl) {
                0, 1 -> R.drawable.smartisan_ic_wifi_lock_1
                2 -> R.drawable.smartisan_ic_wifi_lock_2
                3 -> R.drawable.smartisan_ic_wifi_lock_3
                else -> R.drawable.smartisan_ic_wifi_lock_4
            }
        } else {
            when (lvl) {
                0, 1 -> R.drawable.smartisan_ic_wifi_open_1
                2 -> R.drawable.smartisan_ic_wifi_open_2
                3 -> R.drawable.smartisan_ic_wifi_open_3
                else -> R.drawable.smartisan_ic_wifi_open_4
            }
        }
    }
}
