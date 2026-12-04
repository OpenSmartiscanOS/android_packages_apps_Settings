package com.android.settings.smartisan

import android.app.AlertDialog
import android.app.settings.SettingsEnums
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.TetheringManager
import android.net.wifi.WifiManager
import android.nfc.NfcAdapter
import android.os.Bundle
import android.provider.Settings
import android.widget.EditText
import androidx.preference.SwitchPreferenceCompat
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.connecteddevice.NfcAndPaymentFragment
import com.android.settings.core.SubSettingLauncher
import com.android.settings.datausage.DataSaverSummary
import com.android.settings.network.tether.TetherSettings
import com.android.settings.print.PrintSettingsFragment
import com.android.settings.vpn2.VpnSettings
import com.android.settingslib.widget.UntitledPreferenceCategory

class SmartisanMoreConnectivityFragment : SettingsPreferenceFragment() {

    private lateinit var hotspotPref: SmartisanNavPreference
    private lateinit var usbTetherSwitch: SwitchPreferenceCompat
    private lateinit var usbTipsPref: SmartisanTipsPreference
    private lateinit var privateDnsPref: SmartisanNavPreference
    private var usbConnected = false
    private var usbTethered = false

    private val usbReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == "android.hardware.usb.action.USB_STATE") {
                usbConnected = intent.getBooleanExtra("connected", false)
                refreshUsbTetherUi()
            }
        }
    }

    private val tetherCallback = object : TetheringManager.TetheringEventCallback {
        override fun onTetheredInterfacesChanged(interfaces: List<String>) {
            usbTethered = interfaces.any {
                it.startsWith("rndis") || it.startsWith("usb") || it.startsWith("ncm")
            }
            refreshUsbTetherUi()
        }
    }

    override fun getMetricsCategory(): Int = SettingsEnums.SETTINGS_NETWORK_CATEGORY

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_more_connectivity)

        // Card 1: Personal Hotspot + VPN (exact A11 network_settings_layout.xml)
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

        // Card 2: NFC (if supported, matching A11 network_settings_layout.xml) + Private DNS & Data Saver
        val g2 = UntitledPreferenceCategory(ctx).apply { key = "smc_g2" }
        screen.addPreference(g2)
        if (ctx.packageManager.hasSystemFeature(PackageManager.FEATURE_NFC) &&
            NfcAdapter.getDefaultAdapter(ctx) != null
        ) {
            g2.addPreference(SmartisanNavPreference(ctx).apply {
                key = "smc_nfc"
                setTitle(R.string.smartisan_conn_nfc_short)
                setOnPreferenceClickListener {
                    launchSub(NfcAndPaymentFragment::class.java.name, R.string.smartisan_conn_nfc)
                    true
                }
            })
        }
        privateDnsPref = SmartisanNavPreference(ctx).apply {
            key = "smc_private_dns"
            setTitle(R.string.smartisan_conn_private_dns)
            setOnPreferenceClickListener {
                showPrivateDnsDialog()
                true
            }
        }
        g2.addPreference(privateDnsPref)
        g2.addPreference(SmartisanNavPreference(ctx).apply {
            key = "smc_data_saver"
            setTitle(R.string.smartisan_conn_data_saver)
            setOnPreferenceClickListener {
                launchSub(DataSaverSummary::class.java.name, R.string.smartisan_conn_data_saver)
                true
            }
        })

        // Card 3: USB tethering inline switch + dynamic A11 TipsView
        val g3 = UntitledPreferenceCategory(ctx).apply { key = "smc_g3" }
        screen.addPreference(g3)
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
        g3.addPreference(usbTetherSwitch)
        usbTipsPref = SmartisanTipsPreference(ctx).apply {
            key = "smc_usb_tips"
            setTitle(R.string.smartisan_conn_usb_tethering_tips)
        }
        screen.addPreference(usbTipsPref)

        // Card 4: Print + TipsView
        val g4 = UntitledPreferenceCategory(ctx).apply { key = "smc_g4" }
        screen.addPreference(g4)
        g4.addPreference(SmartisanNavPreference(ctx).apply {
            key = "smc_print"
            setTitle(R.string.smartisan_conn_print_short)
            setOnPreferenceClickListener {
                launchSub(PrintSettingsFragment::class.java.name, R.string.smartisan_conn_print_short)
                true
            }
        })
        screen.addPreference(SmartisanTipsPreference(ctx).apply {
            key = "smc_print_tips"
            setTitle(R.string.smartisan_conn_print_tips)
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
        updatePrivateDnsSummary()

        val sticky = ctx.registerReceiver(
            usbReceiver,
            IntentFilter("android.hardware.usb.action.USB_STATE"),
            Context.RECEIVER_EXPORTED
        )
        usbConnected = sticky?.getBooleanExtra("connected", false) == true
        try {
            ctx.getSystemService(TetheringManager::class.java)
                ?.registerTetheringEventCallback(ctx.mainExecutor, tetherCallback)
        } catch (_: Exception) {}
        refreshUsbTetherUi()
    }

    override fun onStop() {
        super.onStop()
        val ctx = requireContext()
        try { ctx.unregisterReceiver(usbReceiver) } catch (_: Exception) {}
        try {
            ctx.getSystemService(TetheringManager::class.java)
                ?.unregisterTetheringEventCallback(tetherCallback)
        } catch (_: Exception) {}
    }

    private fun refreshUsbTetherUi() {
        if (!isAdded) return
        usbTetherSwitch.isEnabled = usbConnected || usbTethered
        usbTetherSwitch.isChecked = usbTethered
        usbTipsPref.setTitle(
            if (usbConnected || usbTethered) R.string.smartisan_conn_usb_connected_tips
            else R.string.smartisan_conn_usb_tethering_tips
        )
    }

    private fun updatePrivateDnsSummary() {
        val cr = requireContext().contentResolver
        val mode = Settings.Global.getString(cr, "private_dns_mode") ?: "opportunistic"
        privateDnsPref.summary = when (mode) {
            "off" -> getString(R.string.smartisan_state_off)
            "hostname" -> Settings.Global.getString(cr, "private_dns_specifier") ?: ""
            else -> getString(R.string.smartisan_state_auto)
        }
    }

    private fun launchSub(dest: String, titleRes: Int) {
        SubSettingLauncher(requireContext())
            .setDestination(dest)
            .setTitleRes(titleRes)
            .setSourceMetricsCategory(metricsCategory)
            .launch()
    }

    private fun showPrivateDnsDialog() {
        val ctx = requireContext()
        val cr = ctx.contentResolver
        val cur = Settings.Global.getString(cr, "private_dns_mode") ?: "opportunistic"
        val items = arrayOf(
            getString(R.string.smartisan_state_off),
            getString(R.string.smartisan_state_auto),
            getString(R.string.smartisan_conn_private_dns_hostname)
        )
        val checked = when (cur) {
            "off" -> 0
            "hostname" -> 2
            else -> 1
        }
        AlertDialog.Builder(ctx)
            .setTitle(R.string.smartisan_conn_private_dns)
            .setSingleChoiceItems(items, checked) { d, which ->
                d.dismiss()
                when (which) {
                    0 -> {
                        Settings.Global.putString(cr, "private_dns_mode", "off")
                        updatePrivateDnsSummary()
                    }
                    1 -> {
                        Settings.Global.putString(cr, "private_dns_mode", "opportunistic")
                        updatePrivateDnsSummary()
                    }
                    2 -> {
                        val curHost = Settings.Global.getString(cr, "private_dns_specifier") ?: ""
                        val edit = EditText(ctx).apply {
                            setText(curHost)
                            hint = "dns.google"
                            setSelection(text.length)
                            setPadding(48, 32, 48, 24)
                        }
                        AlertDialog.Builder(ctx)
                            .setTitle(R.string.smartisan_conn_private_dns_hostname)
                            .setView(edit)
                            .setNegativeButton(android.R.string.cancel, null)
                            .setPositiveButton(android.R.string.ok) { _, _ ->
                                val host = edit.text.toString().trim()
                                if (host.isNotEmpty()) {
                                    Settings.Global.putString(cr, "private_dns_specifier", host)
                                    Settings.Global.putString(cr, "private_dns_mode", "hostname")
                                    updatePrivateDnsSummary()
                                }
                            }
                            .show()
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
