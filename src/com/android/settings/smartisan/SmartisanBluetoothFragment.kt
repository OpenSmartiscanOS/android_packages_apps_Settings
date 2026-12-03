package com.android.settings.smartisan

import android.app.settings.SettingsEnums
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.os.Bundle
import androidx.preference.PreferenceCategory
import androidx.preference.SwitchPreferenceCompat
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.bluetooth.BluetoothDeviceDetailsFragment
import com.android.settings.bluetooth.BluetoothPairingDetail
import com.android.settings.bluetooth.Utils
import com.android.settings.connecteddevice.ConnectedDeviceDashboardFragment
import com.android.settings.connecteddevice.PreviouslyConnectedDeviceDashboardFragment
import com.android.settings.core.SubSettingLauncher
import com.android.settingslib.bluetooth.BluetoothCallback
import com.android.settingslib.bluetooth.CachedBluetoothDevice
import com.android.settingslib.bluetooth.LocalBluetoothManager
import com.android.settingslib.widget.UntitledPreferenceCategory

class SmartisanBluetoothFragment : SettingsPreferenceFragment(), BluetoothCallback {

    private var btManager: LocalBluetoothManager? = null
    private var btAdapter: BluetoothAdapter? = null

    private lateinit var masterSwitch: SwitchPreferenceCompat
    private lateinit var pairedCategory: PreferenceCategory
    private lateinit var availableCategory: PreferenceCategory
    private lateinit var deviceNamePref: SmartisanNavPreference
    private lateinit var extraCategory: UntitledPreferenceCategory

    override fun getMetricsCategory(): Int = SettingsEnums.BLUETOOTH_FRAGMENT

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        btManager = Utils.getLocalBtManager(ctx)
        btAdapter = ctx.getSystemService(BluetoothManager::class.java)?.adapter

        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_bluetooth)

        val switchCat = UntitledPreferenceCategory(ctx).apply { key = "smartisan_bt_switch_cat" }
        screen.addPreference(switchCat)

        masterSwitch = SwitchPreferenceCompat(ctx).apply {
            key = "smartisan_bt_master"
            setTitle(R.string.smartisan_menu_bluetooth)
            isChecked = btAdapter?.isEnabled == true
            setOnPreferenceChangeListener { _, newValue ->
                val enable = newValue as Boolean
                if (enable) {
                    btAdapter?.enable()
                } else {
                    btAdapter?.disable()
                }
                true
            }
        }
        switchCat.addPreference(masterSwitch)

        pairedCategory = PreferenceCategory(ctx).apply {
            key = "smartisan_bt_paired_cat"
            setTitle(R.string.smartisan_bt_paired_devices)
        }
        screen.addPreference(pairedCategory)

        availableCategory = PreferenceCategory(ctx).apply {
            key = "smartisan_bt_available_cat"
            setTitle(R.string.smartisan_bt_available_devices)
        }
        screen.addPreference(availableCategory)

        extraCategory = UntitledPreferenceCategory(ctx).apply { key = "smartisan_bt_extra_cat" }
        screen.addPreference(extraCategory)

        deviceNamePref = SmartisanNavPreference(ctx).apply {
            key = "smartisan_bt_device_name"
            setTitle(R.string.smartisan_bt_device_name)
            summary = btAdapter?.name ?: ""
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(BluetoothPairingDetail::class.java.name)
                    .setTitleRes(R.string.bluetooth_pairing_page_title)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        }
        extraCategory.addPreference(deviceNamePref)

        extraCategory.addPreference(SmartisanNavPreference(ctx).apply {
            key = "smartisan_bt_pair_new"
            setTitle(R.string.bluetooth_pairing_pref_title)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(BluetoothPairingDetail::class.java.name)
                    .setTitleRes(R.string.bluetooth_pairing_page_title)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        extraCategory.addPreference(SmartisanNavPreference(ctx).apply {
            key = "smartisan_bt_saved"
            setTitle(R.string.connected_device_saved_title)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(PreviouslyConnectedDeviceDashboardFragment::class.java.name)
                    .setTitleRes(R.string.connected_device_saved_title)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        extraCategory.addPreference(SmartisanNavPreference(ctx).apply {
            key = "smartisan_bt_connected_all"
            setTitle(R.string.smartisan_bt_more_connected)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(ConnectedDeviceDashboardFragment::class.java.name)
                    .setTitleRes(R.string.connected_devices_dashboard_title)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_bluetooth)
        btManager?.eventManager?.registerCallback(this)
        btManager?.setForegroundActivity(requireContext())
        if (btAdapter?.isEnabled == true && btAdapter?.isDiscovering != true) {
            try { btAdapter?.startDiscovery() } catch (_: Exception) {}
        }
        refreshDevices()
    }

    override fun onStop() {
        super.onStop()
        if (btAdapter?.isDiscovering == true) {
            try { btAdapter?.cancelDiscovery() } catch (_: Exception) {}
        }
        btManager?.eventManager?.unregisterCallback(this)
        btManager?.setForegroundActivity(null)
    }

    override fun onBluetoothStateChanged(bluetoothState: Int) {
        if (bluetoothState == BluetoothAdapter.STATE_ON) {
            try { btAdapter?.startDiscovery() } catch (_: Exception) {}
        }
        refreshDevices()
    }

    override fun onDeviceAdded(cachedDevice: CachedBluetoothDevice) = refreshDevices()
    override fun onDeviceDeleted(cachedDevice: CachedBluetoothDevice) = refreshDevices()
    override fun onDeviceBondStateChanged(cachedDevice: CachedBluetoothDevice, bondState: Int) = refreshDevices()
    override fun onConnectionStateChanged(cachedDevice: CachedBluetoothDevice?, state: Int) = refreshDevices()
    override fun onScanningStateChanged(started: Boolean) = refreshDevices()

    private fun refreshDevices() {
        if (!isAdded) return
        val ctx = context ?: return
        val enabled = btAdapter?.isEnabled == true
        masterSwitch.isChecked = enabled
        deviceNamePref.summary = btAdapter?.name ?: ""

        pairedCategory.removeAll()
        availableCategory.removeAll()

        if (!enabled) {
            pairedCategory.isVisible = false
            availableCategory.isVisible = false
            return
        }

        val all = btManager?.cachedDeviceManager?.cachedDevicesCopy ?: emptyList()
        val paired = all.filter { it.bondState == BluetoothDevice.BOND_BONDED }
            .sortedByDescending { it.isConnected }
        val available = all.filter {
            it.bondState != BluetoothDevice.BOND_BONDED && !it.name.isNullOrBlank()
        }

        pairedCategory.isVisible = paired.isNotEmpty()
        for (dev in paired) {
            pairedCategory.addPreference(SmartisanDetailItemPreference(ctx).apply {
                key = "bt_paired_${dev.address}"
                title = dev.name
                val connSummary = dev.connectionSummary
                summary = if (connSummary.isNullOrEmpty()) null else connSummary
                setIcon(btDeviceIcon(dev))
                showDetailButton = true
                onDetailClick = { openDeviceDetails(ctx, dev) }
                setOnPreferenceClickListener {
                    if (dev.isConnected) {
                        openDeviceDetails(ctx, dev)
                    } else {
                        dev.connect()
                    }
                    true
                }
            })
        }

        availableCategory.isVisible = available.isNotEmpty()
        for (dev in available.take(20)) {
            availableCategory.addPreference(SmartisanDetailItemPreference(ctx).apply {
                key = "bt_avail_${dev.address}"
                title = dev.name
                summary = if (dev.bondState == BluetoothDevice.BOND_BONDING) {
                    ctx.getString(R.string.bluetooth_pairing)
                } else null
                setIcon(btDeviceIcon(dev))
                showDetailButton = false
                setOnPreferenceClickListener {
                    dev.startPairing()
                    true
                }
            })
        }
    }

    private fun openDeviceDetails(ctx: Context, dev: CachedBluetoothDevice) {
        val args = Bundle().apply {
            putString(BluetoothDeviceDetailsFragment.KEY_DEVICE_ADDRESS, dev.address)
        }
        SubSettingLauncher(ctx)
            .setDestination(BluetoothDeviceDetailsFragment::class.java.name)
            .setTitleRes(R.string.device_details_title)
            .setArguments(args)
            .setSourceMetricsCategory(metricsCategory)
            .launch()
    }

    private fun btDeviceIcon(dev: CachedBluetoothDevice): Int {
        val btClass = dev.btClass ?: return R.drawable.smartisan_ic_bt_unknown
        return when (btClass.majorDeviceClass) {
            BluetoothClass.Device.Major.AUDIO_VIDEO -> R.drawable.smartisan_ic_bt_headphones
            BluetoothClass.Device.Major.COMPUTER -> R.drawable.smartisan_ic_bt_laptop
            BluetoothClass.Device.Major.PHONE -> R.drawable.smartisan_ic_bt_phone
            else -> R.drawable.smartisan_ic_bt_unknown
        }
    }
}
