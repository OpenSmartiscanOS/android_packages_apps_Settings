package com.android.settings.smartisan

import android.app.settings.SettingsEnums
import android.net.TetheringManager
import android.net.wifi.WifiManager
import android.os.Bundle
import androidx.preference.SwitchPreferenceCompat
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.connecteddevice.AdvancedConnectedDeviceDashboardFragment
import com.android.settings.connecteddevice.NfcAndPaymentFragment
import com.android.settings.core.SubSettingLauncher
import com.android.settings.datausage.DataSaverSummary
import com.android.settings.network.NetworkDashboardFragment
import com.android.settings.network.tether.TetherSettings
import com.android.settings.print.PrintSettingsFragment
import com.android.settings.vpn2.VpnSettings
import com.android.settingslib.widget.UntitledPreferenceCategory

class SmartisanMoreConnectivityFragment : SettingsPreferenceFragment() {

    private lateinit var hotspotPref: SmartisanNavPreference
    private lateinit var usbTetherSwitch: SwitchPreferenceCompat

    override fun getMetricsCategory(): Int = SettingsEnums.SETTINGS_NETWORK_CATEGORY

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_more_connectivity)

        // Card 1: Personal Hotspot (OFF >) + VPN > (exact 07_more_conn.png!)
        val g1 = UntitledPreferenceCategory(ctx).apply { key = "smc_g1" }
        screen.addPreference(g1)
        hotspotPref = SmartisanNavPreference(ctx).apply {
            key = "smc_hotspot"
            setTitle(R.string.smartisan_conn_personal_hotspot)
            setOnPreferenceClickListener {
                launchSub(TetherSettings::class.java.name, R.string.smartisan_conn_personal_hotspot)
                true
            }
        }
        g1.addPreference(hotspotPref)
        g1.addPreference(SmartisanNavPreference(ctx).apply {
            key = "smc_vpn"
            setTitle(R.string.smartisan_conn_vpn)
            setOnPreferenceClickListener {
                launchSub(VpnSettings::class.java.name, R.string.smartisan_conn_vpn)
                true
            }
        })

        // Card 2: USB tethering inline switch + centered TipsView (exact 07_more_conn.png!)
        val g2 = UntitledPreferenceCategory(ctx).apply { key = "smc_g2" }
        screen.addPreference(g2)
        usbTetherSwitch = SwitchPreferenceCompat(ctx).apply {
            key = "smc_usb_tether"
            setTitle(R.string.smartisan_conn_usb_tethering)
            setOnPreferenceChangeListener { _, newValue ->
                val enable = newValue as Boolean
                val tm = ctx.getSystemService(TetheringManager::class.java)
                try {
                    if (enable) {
                        val req = TetheringManager.TetheringRequest.Builder(TetheringManager.TETHERING_USB).build()
                        tm?.startTethering(req, ctx.mainExecutor, object : TetheringManager.StartTetheringCallback {})
                    } else {
                        tm?.stopTethering(TetheringManager.TETHERING_USB)
                    }
                } catch (_: Exception) {}
                true
            }
        }
        g2.addPreference(usbTetherSwitch)
        screen.addPreference(SmartisanTipsPreference(ctx).apply {
            key = "smc_usb_tips"
            setTitle(R.string.smartisan_conn_usb_tethering_tips)
        })

        // Card 3: Print + centered TipsView (exact 07_more_conn.png!)
        val g3 = UntitledPreferenceCategory(ctx).apply { key = "smc_g3" }
        screen.addPreference(g3)
        g3.addPreference(SmartisanNavPreference(ctx).apply {
            key = "smc_print"
            setTitle(R.string.smartisan_conn_print)
            setOnPreferenceClickListener {
                launchSub(PrintSettingsFragment::class.java.name, R.string.smartisan_conn_print)
                true
            }
        })
        screen.addPreference(SmartisanTipsPreference(ctx).apply {
            key = "smc_print_tips"
            setTitle(R.string.smartisan_conn_print_tips)
        })

        // Card 4: A16 Connectivity Additions (NFC, Data Saver, Cast/USB, All Network Settings)
        val g4 = UntitledPreferenceCategory(ctx).apply { key = "smc_g4" }
        screen.addPreference(g4)
        g4.addPreference(SmartisanNavPreference(ctx).apply {
            key = "smc_nfc"
            setTitle(R.string.smartisan_conn_nfc)
            setOnPreferenceClickListener {
                launchSub(NfcAndPaymentFragment::class.java.name, R.string.smartisan_conn_nfc)
                true
            }
        })
        g4.addPreference(SmartisanNavPreference(ctx).apply {
            key = "smc_private_dns"
            setTitle(R.string.smartisan_conn_private_dns)
            val mode = android.provider.Settings.Global.getString(ctx.contentResolver, "private_dns_mode") ?: "opportunistic"
            summary = when (mode) {
                "off" -> getString(R.string.smartisan_state_off)
                "hostname" -> android.provider.Settings.Global.getString(ctx.contentResolver, "private_dns_specifier") ?: "Hostname"
                else -> getString(R.string.smartisan_state_auto)
            }
            setOnPreferenceClickListener {
                showPrivateDnsDialog(this)
                true
            }
        })
        g4.addPreference(SmartisanNavPreference(ctx).apply {
            key = "smc_data_saver"
            setTitle(R.string.smartisan_conn_data_saver)
            setOnPreferenceClickListener {
                launchSub(DataSaverSummary::class.java.name, R.string.smartisan_conn_data_saver)
                true
            }
        })
        g4.addPreference(SmartisanNavPreference(ctx).apply {
            key = "smc_conn_prefs"
            setTitle(R.string.smartisan_conn_usb_cast)
            setOnPreferenceClickListener {
                launchSub(AdvancedConnectedDeviceDashboardFragment::class.java.name, R.string.smartisan_conn_usb_cast)
                true
            }
        })

        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_more_connectivity)
        val ctx = requireContext()
        val wm = ctx.getSystemService(WifiManager::class.java)
        val apOn = try { wm?.isWifiApEnabled == true } catch (_: Exception) { false }
        hotspotPref.summary = ctx.getString(if (apOn) R.string.smartisan_state_on else R.string.smartisan_state_off)
    }

    private fun launchSub(dest: String, titleRes: Int) {
        SubSettingLauncher(requireContext())
            .setDestination(dest)
            .setTitleRes(titleRes)
            .setSourceMetricsCategory(metricsCategory)
            .launch()
    }

    private fun showPrivateDnsDialog(pref: SmartisanNavPreference) {
        val ctx = requireContext()
        val cr = ctx.contentResolver
        val cur = android.provider.Settings.Global.getString(cr, "private_dns_mode") ?: "opportunistic"
        val items = arrayOf(
            getString(R.string.smartisan_state_off),
            getString(R.string.smartisan_state_auto)
        )
        val checked = if (cur == "off") 0 else 1
        android.app.AlertDialog.Builder(ctx)
            .setTitle(R.string.smartisan_conn_private_dns)
            .setSingleChoiceItems(items, checked) { d, which ->
                val next = if (which == 0) "off" else "opportunistic"
                android.provider.Settings.Global.putString(cr, "private_dns_mode", next)
                pref.summary = items[which]
                d.dismiss()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}