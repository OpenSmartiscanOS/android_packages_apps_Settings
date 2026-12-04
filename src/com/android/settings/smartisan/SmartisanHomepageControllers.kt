package com.android.settings.smartisan

import android.app.NotificationManager
import android.app.settings.SettingsEnums
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.text.TextUtils
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import com.android.settings.AirplaneModeEnabler
import com.android.settings.R
import com.android.settings.core.BasePreferenceController
import com.android.settings.core.SubSettingLauncher
import com.android.settings.core.TogglePreferenceController
import com.android.settingslib.core.lifecycle.LifecycleObserver
import com.android.settingslib.core.lifecycle.events.OnDestroy
import com.android.settingslib.core.lifecycle.events.OnStart
import com.android.settingslib.core.lifecycle.events.OnStop
import com.android.settingslib.development.DevelopmentSettingsEnabler

class SmartisanTopLevelAirplaneController(
    context: Context,
    preferenceKey: String,
) : TogglePreferenceController(context, preferenceKey),
    LifecycleObserver,
    OnStart,
    OnStop,
    OnDestroy,
    AirplaneModeEnabler.OnAirplaneModeChangedListener {

    private val enabler = AirplaneModeEnabler(mContext, this)
    private var pref: Preference? = null

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        pref = screen.findPreference(preferenceKey)
    }

    override fun isChecked(): Boolean = enabler.isAirplaneModeOn

    override fun setChecked(isChecked: Boolean): Boolean {
        if (isChecked() == isChecked) return false
        enabler.setAirplaneMode(isChecked)
        return true
    }

    override fun getSliceHighlightMenuRes(): Int = R.string.menu_key_network

    override fun onStart() {
        enabler.start()
        pref?.let { updateState(it) }
    }

    override fun onStop() {
        enabler.stop()
    }

    override fun onDestroy() {
        enabler.close()
    }

    override fun onAirplaneModeChanged(isAirplaneModeOn: Boolean) {
        pref?.let { updateState(it) }
    }
}

class SmartisanTopLevelWifiController(
    context: Context,
    preferenceKey: String,
) : BasePreferenceController(context, preferenceKey),
    LifecycleObserver,
    OnStart,
    OnStop {

    private var pref: Preference? = null
    private val wifiManager = mContext.getSystemService(WifiManager::class.java)
    private val connectivityManager = mContext.getSystemService(ConnectivityManager::class.java)
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            pref?.let { updateState(it) }
        }
    }

    override fun getAvailabilityStatus(): Int =
        if (mContext.packageManager.hasSystemFeature(PackageManager.FEATURE_WIFI)) {
            AVAILABLE
        } else {
            UNSUPPORTED_ON_DEVICE
        }

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        pref = screen.findPreference(preferenceKey)
    }

    override fun onStart() {
        if (!registered) {
            val filter = IntentFilter().apply {
                addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
                addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
                addAction(ConnectivityManager.CONNECTIVITY_ACTION)
            }
            mContext.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            registered = true
        }
        pref?.let { updateState(it) }
    }

    override fun onStop() {
        if (registered) {
            mContext.unregisterReceiver(receiver)
            registered = false
        }
    }

    override fun getSummary(): CharSequence {
        val wm = wifiManager ?: return mContext.getString(R.string.smartisan_state_off)
        if (!wm.isWifiEnabled) {
            return mContext.getString(R.string.smartisan_state_off)
        }
        val activeSsid = getConnectedWifiSsid(wm)
        if (!activeSsid.isNullOrEmpty()) {
            return activeSsid
        }
        return mContext.getString(R.string.smartisan_state_on)
    }

    private fun getConnectedWifiSsid(wm: WifiManager): String? {
        val cm = connectivityManager
        if (cm != null) {
            val network = cm.activeNetwork
            val caps = if (network != null) cm.getNetworkCapabilities(network) else null
            if (caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                val info = caps.transportInfo as? WifiInfo ?: wm.connectionInfo
                val cleaned = sanitizeSsid(info?.ssid)
                if (!cleaned.isNullOrEmpty()) return cleaned
            }
        }
        @Suppress("DEPRECATION")
        val info = wm.connectionInfo
        if (info != null && info.networkId != -1) {
            val cleaned = sanitizeSsid(info.ssid)
            if (!cleaned.isNullOrEmpty()) return cleaned
        }
        return null
    }

    private fun sanitizeSsid(raw: String?): String? {
        if (raw.isNullOrEmpty() || raw == WifiManager.UNKNOWN_SSID) return null
        val unquoted = if (raw.length >= 2 && raw.startsWith("\"") && raw.endsWith("\"")) {
            raw.substring(1, raw.length - 1)
        } else {
            raw
        }
        return if (unquoted == "<unknown ssid>") null else unquoted
    }
}

class SmartisanTopLevelMobileDataController(
    context: Context,
    preferenceKey: String,
) : BasePreferenceController(context, preferenceKey),
    LifecycleObserver,
    OnStart,
    OnStop {

    private var pref: Preference? = null
    private val telephonyManager = mContext.getSystemService(TelephonyManager::class.java)
    private var registered = false

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            pref?.let { updateState(it) }
        }
    }

    override fun getAvailabilityStatus(): Int =
        if (mContext.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY)) {
            AVAILABLE
        } else {
            UNSUPPORTED_ON_DEVICE
        }

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        pref = screen.findPreference(preferenceKey)
    }

    override fun onStart() {
        if (!registered) {
            mContext.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.MOBILE_DATA),
                true,
                observer
            )
            mContext.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.AIRPLANE_MODE_ON),
                false,
                observer
            )
            registered = true
        }
        pref?.let { updateState(it) }
    }

    override fun onStop() {
        if (registered) {
            mContext.contentResolver.unregisterContentObserver(observer)
            registered = false
        }
    }

    override fun getSummary(): CharSequence {
        val airplaneOn = Settings.Global.getInt(
            mContext.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0
        ) == 1
        if (airplaneOn) {
            return mContext.getString(R.string.smartisan_state_off)
        }
        val enabled = try {
            telephonyManager?.isDataEnabled == true
        } catch (_: Exception) {
            Settings.Global.getInt(mContext.contentResolver, Settings.Global.MOBILE_DATA, 0) == 1
        }
        return mContext.getString(
            if (enabled) R.string.smartisan_state_on else R.string.smartisan_state_off
        )
    }

    override fun handlePreferenceTreeClick(preference: Preference): Boolean {
        if (!TextUtils.equals(preference.key, preferenceKey)) return false
        SubSettingLauncher(mContext)
            .setDestination(SmartisanMobileDataFragment::class.java.name)
            .setSourceMetricsCategory(metricsCategory)
            .launch()
        return true
    }
}

class SmartisanTopLevelLocationController(
    context: Context,
    preferenceKey: String,
) : BasePreferenceController(context, preferenceKey),
    LifecycleObserver,
    OnStart,
    OnStop {

    private var pref: SmartisanGpsPreference? = null
    private val locationManager = mContext.getSystemService(LocationManager::class.java)
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            syncSwitch()
        }
    }

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        pref = screen.findPreference(preferenceKey)
        pref?.onSwitchToggled = { enabled ->
            try {
                locationManager?.setLocationEnabledForUser(enabled, Process.myUserHandle())
            } catch (_: Exception) {}
            syncSwitch()
        }
        syncSwitch()
    }

    override fun onStart() {
        if (!registered) {
            mContext.registerReceiver(
                receiver,
                IntentFilter(LocationManager.MODE_CHANGED_ACTION),
                Context.RECEIVER_EXPORTED
            )
            registered = true
        }
        syncSwitch()
    }

    override fun onStop() {
        if (registered) {
            mContext.unregisterReceiver(receiver)
            registered = false
        }
    }

    private fun syncSwitch() {
        val enabled = locationManager?.isLocationEnabled == true
        pref?.setChecked(enabled)
    }
}

class SmartisanTopLevelBluetoothController(
    context: Context,
    preferenceKey: String,
) : BasePreferenceController(context, preferenceKey),
    LifecycleObserver,
    OnStart,
    OnStop {

    private var pref: Preference? = null
    private val adapter: BluetoothAdapter? =
        mContext.getSystemService(BluetoothManager::class.java)?.adapter
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            pref?.let { updateState(it) }
        }
    }

    override fun getAvailabilityStatus(): Int =
        if (adapter != null) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        pref = screen.findPreference(preferenceKey)
    }

    override fun onStart() {
        if (!registered) {
            val filter = IntentFilter().apply {
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED)
            }
            mContext.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
            registered = true
        }
        pref?.let { updateState(it) }
    }

    override fun onStop() {
        if (registered) {
            mContext.unregisterReceiver(receiver)
            registered = false
        }
    }

    override fun getSummary(): CharSequence {
        val bt = adapter ?: return mContext.getString(R.string.smartisan_state_off)
        if (!bt.isEnabled) {
            return mContext.getString(R.string.smartisan_state_off)
        }
        val connected = try {
            bt.connectionState == BluetoothAdapter.STATE_CONNECTED ||
                    bt.getProfileConnectionState(BluetoothProfile.A2DP) == BluetoothProfile.STATE_CONNECTED ||
                    bt.getProfileConnectionState(BluetoothProfile.HEADSET) == BluetoothProfile.STATE_CONNECTED
        } catch (_: Exception) {
            false
        }
        return mContext.getString(
            if (connected) R.string.smartisan_state_connected else R.string.smartisan_state_on
        )
    }
}

class SmartisanTopLevelDualSimController(
    context: Context,
    preferenceKey: String,
) : BasePreferenceController(context, preferenceKey) {

    override fun getAvailabilityStatus(): Int {
        val subMgr = mContext.getSystemService(SubscriptionManager::class.java)
            ?: return UNSUPPORTED_ON_DEVICE
        val count = try {
            subMgr.activeSubscriptionInfoList?.size ?: 0
        } catch (_: Exception) {
            0
        }
        return if (count >= 2) AVAILABLE else CONDITIONALLY_UNAVAILABLE
    }
}

class SmartisanTopLevelDndController(
    context: Context,
    preferenceKey: String,
) : BasePreferenceController(context, preferenceKey),
    LifecycleObserver,
    OnStart,
    OnStop {

    private var pref: Preference? = null
    private val nm = mContext.getSystemService(NotificationManager::class.java)
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            pref?.let { updateState(it) }
        }
    }

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            pref?.let { updateState(it) }
        }
    }

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        pref = screen.findPreference(preferenceKey)
    }

    override fun onStart() {
        if (!registered) {
            mContext.registerReceiver(
                receiver,
                IntentFilter(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED),
                Context.RECEIVER_EXPORTED
            )
            mContext.contentResolver.registerContentObserver(
                Settings.Secure.getUriFor("NoDisturbOn"),
                false,
                observer
            )
            registered = true
        }
        pref?.let { updateState(it) }
    }

    override fun onStop() {
        if (registered) {
            mContext.unregisterReceiver(receiver)
            mContext.contentResolver.unregisterContentObserver(observer)
            registered = false
        }
    }

    override fun getSummary(): CharSequence {
        val zenMode = nm?.zenMode ?: Settings.Global.ZEN_MODE_OFF
        val smtOn = Settings.Secure.getInt(mContext.contentResolver, "NoDisturbOn", 0) == 1
        val on = smtOn || zenMode != Settings.Global.ZEN_MODE_OFF
        return mContext.getString(
            if (on) R.string.smartisan_state_on else R.string.smartisan_state_off
        )
    }

    override fun handlePreferenceTreeClick(preference: Preference): Boolean {
        if (!TextUtils.equals(preference.key, preferenceKey)) return false

        SubSettingLauncher(mContext)
            .setDestination(SmartisanDndFragment::class.java.name)
            .setTitleRes(R.string.smartisan_menu_dnd)
            .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE)
            .launch()
        return true
    }
}

class SmartisanTopLevelBatteryController(
    context: Context,
    preferenceKey: String,
) : BasePreferenceController(context, preferenceKey),
    LifecycleObserver,
    OnStart,
    OnStop {

    private var pref: Preference? = null
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            pref?.let { updateState(it) }
        }
    }

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun displayPreference(screen: PreferenceScreen) {
        super.displayPreference(screen)
        pref = screen.findPreference(preferenceKey)
    }

    override fun onStart() {
        if (!registered) {
            mContext.registerReceiver(
                receiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                Context.RECEIVER_EXPORTED
            )
            registered = true
        }
        pref?.let { updateState(it) }
    }

    override fun onStop() {
        if (registered) {
            mContext.unregisterReceiver(receiver)
            registered = false
        }
    }

    override fun getSummary(): CharSequence {
        val intent = mContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        if (level < 0 || scale <= 0) return ""
        val pct = (level * 100) / scale
        return "$pct%"
    }
}

abstract class SmartisanExternalActivityController(
    context: Context,
    preferenceKey: String,
) : BasePreferenceController(context, preferenceKey) {

    protected abstract fun buildIntent(): Intent

    override fun getAvailabilityStatus(): Int {
        val resolved = mContext.packageManager.resolveActivity(buildIntent(), 0)
        return if (resolved != null) AVAILABLE else UNSUPPORTED_ON_DEVICE
    }

    override fun handlePreferenceTreeClick(preference: Preference): Boolean {
        if (!TextUtils.equals(preference.key, preferenceKey)) return false
        return try {
            mContext.startActivity(buildIntent())
            true
        } catch (_: Exception) {
            false
        }
    }
}

class SmartisanOneStepController(context: Context, key: String) :
    SmartisanExternalActivityController(context, key) {
    override fun buildIntent() = Intent(Intent.ACTION_MAIN).apply {
        component = ComponentName(
            "com.smartisanos.sidebar",
            "com.smartisanos.sidebar.setting.SettingActivity"
        )
        putExtra("back_text", mContext.getString(R.string.settings_label))
        putExtra("from_setting", 1)
    }
}

class SmartisanIdeaPillsController(context: Context, key: String) :
    BasePreferenceController(context, key) {

    override fun getAvailabilityStatus(): Int = AVAILABLE

    override fun handlePreferenceTreeClick(preference: Preference): Boolean {
        if (!TextUtils.equals(preference.key, preferenceKey)) return false
        val candidates = listOf(
            ComponentName("com.smartisanos.sara", "com.smartisanos.sara.bubble.SettingActivity"),
            ComponentName("com.smartisanos.ideapills", "com.smartisanos.ideapills.setting.IdeaPillsSettingActivity"),
        )
        for (cn in candidates) {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                component = cn
                putExtra("back_text", mContext.getString(R.string.settings_label))
            }
            if (mContext.packageManager.resolveActivity(intent, 0) != null) {
                try {
                    mContext.startActivity(intent)
                    return true
                } catch (_: Exception) {}
            }
        }
        SubSettingLauncher(mContext)
            .setDestination(SmartisanIdeaPillsFragment::class.java.name)
            .setTitleRes(R.string.smartisan_menu_idea_pills)
            .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE)
            .launch()
        return true
    }
}

class SmartisanGameModeController(context: Context, key: String) :
    SmartisanExternalActivityController(context, key) {
    override fun buildIntent() = Intent("com.smartisanos.gamespeedup.SETTINGS").apply {
        setPackage("com.smartisanos.gamespeedup")
    }
}

class SmartisanContactsSettingsController(context: Context, key: String) :
    SmartisanExternalActivityController(context, key) {
    override fun buildIntent() = Intent(Intent.ACTION_MAIN).apply {
        component = ComponentName(
            "com.android.contacts",
            "com.android.contacts.ContactsSettingActivity"
        )
    }
}

class SmartisanPhoneSettingsController(context: Context, key: String) :
    BasePreferenceController(context, key) {

    private fun resolvePhoneIntent(): Intent? {
        val candidates = listOf(
            ComponentName("com.android.phone", "com.android.phone.CallFeaturesSetting"),
            ComponentName("com.android.phone", "com.android.phone.settings.PhoneAccountSettingsActivity"),
            ComponentName("com.android.dialer", "com.android.dialer.app.settings.DialerSettingsActivity"),
        )
        for (cn in candidates) {
            val intent = Intent(Intent.ACTION_MAIN).apply { component = cn }
            if (mContext.packageManager.resolveActivity(intent, 0) != null) return intent
        }
        return null
    }

    override fun getAvailabilityStatus(): Int =
        if (resolvePhoneIntent() != null) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun handlePreferenceTreeClick(preference: Preference): Boolean {
        if (!TextUtils.equals(preference.key, preferenceKey)) return false
        val intent = resolvePhoneIntent() ?: return false
        return try {
            mContext.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}

class SmartisanMessagesSettingsController(context: Context, key: String) :
    SmartisanExternalActivityController(context, key) {
    override fun buildIntent() = Intent(Intent.ACTION_MAIN).apply {
        component = ComponentName(
            "com.android.mms",
            "com.android.mms.ui.MessagingPreferenceActivity"
        )
    }
}

class SmartisanSystemUpdateController(context: Context, key: String) :
    SmartisanExternalActivityController(context, key) {
    override fun buildIntent() = Intent("android.settings.SYSTEM_UPDATE_SETTINGS")
}

class SmartisanExperimentalEntryController(context: Context, key: String) :
    BasePreferenceController(context, key) {
    override fun getAvailabilityStatus(): Int =
        if (Build.TYPE != "user" || DevelopmentSettingsEnabler.isDevelopmentSettingsEnabled(mContext)) {
            AVAILABLE
        } else {
            CONDITIONALLY_UNAVAILABLE
        }
}

class SmartisanBigBangEntryController(context: Context, key: String) :
    BasePreferenceController(context, key) {
    override fun getAvailabilityStatus(): Int = AVAILABLE
}

class SmartisanLauncherEntryController(context: Context, key: String) :
    BasePreferenceController(context, key) {
    override fun getAvailabilityStatus(): Int {
        return try {
            mContext.packageManager.getPackageInfo("com.smartisanos.launcher", 0)
            AVAILABLE
        } catch (_: Exception) {
            UNSUPPORTED_ON_DEVICE
        }
    }
}
