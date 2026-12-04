package com.android.settings.smartisan

import android.app.ActivityManager
import android.app.AlertDialog
import android.app.settings.SettingsEnums
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import android.os.SystemProperties
import android.provider.Settings
import android.system.Os
import android.text.format.Formatter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.android.settings.LegalSettings
import com.android.settings.R
import com.android.settings.core.InstrumentedFragment
import com.android.settings.core.SubSettingLauncher
import com.android.settings.deviceinfo.aboutphone.MyDeviceInfoFragment
import com.android.settingslib.development.DevelopmentSettingsEnabler

class SmartisanAboutFragment : InstrumentedFragment() {

    private var devTapCount = 7
    private var devToast: Toast? = null
    private val easterEggHits = LongArray(3)
    private var deviceNameValue: TextView? = null

    override fun getMetricsCategory(): Int = SettingsEnums.DEVICEINFO

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val root = inflater.inflate(R.layout.smartisan_about_layout, container, false)
        val ctx = requireContext()

        val lineageVer = SystemProperties.get("ro.lineage.display.version", "LineageOS 23.2")
        root.findViewById<TextView>(R.id.smartisan_about_os_caption).text =
            "v8.0 · Android ${Build.VERSION.RELEASE}"

        val heroCard = root.findViewById<View>(R.id.smartisan_about_hero_card)
        val rowStatus = root.findViewById<View>(R.id.smartisan_about_row_status)
        val rowName = root.findViewById<View>(R.id.smartisan_about_row_name)
        val rowLegal = root.findViewById<View>(R.id.smartisan_about_row_legal)

        SmartisanCardDrawable.apply(heroCard, SmartisanCardDrawable.TYPE_SINGLE)
        SmartisanCardDrawable.apply(rowStatus, SmartisanCardDrawable.TYPE_TOP)
        SmartisanCardDrawable.apply(rowName, SmartisanCardDrawable.TYPE_MID)
        SmartisanCardDrawable.apply(rowLegal, SmartisanCardDrawable.TYPE_BOTTOM)

        deviceNameValue = root.findViewById(R.id.smartisan_about_device_name_value)
        updateDeviceName()

        rowStatus.setOnClickListener {
            SubSettingLauncher(ctx)
                .setDestination(MyDeviceInfoFragment::class.java.name)
                .setTitleRes(R.string.smartisan_about_device_status_exact)
                .setSourceMetricsCategory(metricsCategory)
                .launch()
        }

        rowName.setOnClickListener {
            showEditDeviceNameDialog()
        }

        rowLegal.setOnClickListener {
            SubSettingLauncher(ctx)
                .setDestination(LegalSettings::class.java.name)
                .setTitleRes(R.string.legal_information)
                .setSourceMetricsCategory(metricsCategory)
                .launch()
        }

        val specs = root.findViewById<LinearLayout>(R.id.smartisan_about_specs_container)
        addSpecRow(inflater, specs, getString(R.string.model_info), Build.MODEL)
        addSpecRow(inflater, specs, getString(R.string.smartisan_about_storage_cap), readStorageCapacity())
        val androidRow = addSpecRow(
            inflater, specs, getString(R.string.firmware_version),
            Build.VERSION.RELEASE
        )
        androidRow.setOnClickListener { triggerAndroidEasterEgg() }

        val baseband = SystemProperties.get("gsm.version.baseband", "")
        if (baseband.isNotEmpty()) {
            addSpecRow(inflater, specs, getString(R.string.baseband_version), baseband)
        }

        val uname = Os.uname()
        addSpecRow(inflater, specs, getString(R.string.kernel_version), "${uname.release}\n${uname.version}")
        addSpecRow(inflater, specs, getString(R.string.smartisan_about_cpu), readCpuInfo())
        addSpecRow(inflater, specs, getString(R.string.smartisan_about_ram), readRamSize())
        addSpecRow(inflater, specs, getString(R.string.smartisan_about_os_version), lineageVer)

        val buildRow = addSpecRow(inflater, specs, getString(R.string.build_number), Build.DISPLAY)
        buildRow.setOnClickListener { handleBuildNumberTap() }

        return root
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_about)
        devTapCount = if (DevelopmentSettingsEnabler.isDevelopmentSettingsEnabled(requireContext())) 0 else 7
        updateDeviceName()
    }

    private fun addSpecRow(
        inflater: LayoutInflater,
        parent: LinearLayout,
        title: String,
        value: String,
    ): View {
        val row = inflater.inflate(R.layout.smartisan_about_static_item, parent, false)
        row.findViewById<TextView>(R.id.smartisan_spec_title).text = title
        row.findViewById<TextView>(R.id.smartisan_spec_value).text = value
        parent.addView(row)
        return row
    }

    private fun updateDeviceName() {
        val ctx = context ?: return
        val name = Settings.Global.getString(ctx.contentResolver, Settings.Global.DEVICE_NAME)
            ?: Build.MODEL
        deviceNameValue?.text = name
    }

    private fun showEditDeviceNameDialog() {
        val ctx = requireContext()
        val current = Settings.Global.getString(ctx.contentResolver, Settings.Global.DEVICE_NAME)
            ?: Build.MODEL
        val edit = EditText(ctx).apply {
            setText(current)
            setSelection(current.length)
            setPadding(48, 32, 48, 24)
        }
        AlertDialog.Builder(ctx)
            .setTitle(R.string.smartisan_bt_device_name)
            .setView(edit)
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val next = edit.text.toString().trim()
                if (next.isNotEmpty()) {
                    Settings.Global.putString(ctx.contentResolver, Settings.Global.DEVICE_NAME, next)
                    try {
                        ctx.getSystemService(BluetoothManager::class.java)?.adapter?.name = next
                    } catch (_: Exception) {}
                    updateDeviceName()
                }
            }
            .show()
    }

    private fun handleBuildNumberTap() {
        val ctx = requireContext()
        if (DevelopmentSettingsEnabler.isDevelopmentSettingsEnabled(ctx)) {
            showToast(getString(R.string.show_dev_already))
            return
        }
        devTapCount--
        if (devTapCount <= 0) {
            DevelopmentSettingsEnabler.setDevelopmentSettingsEnabled(ctx, true)
            showToast(getString(R.string.show_dev_on))
        } else if (devTapCount <= 5) {
            showToast(com.android.settingslib.utils.StringUtil.getIcuPluralsString(ctx, devTapCount, R.string.show_dev_countdown_cm))
        }
    }

    private fun triggerAndroidEasterEgg() {
        System.arraycopy(easterEggHits, 1, easterEggHits, 0, easterEggHits.size - 1)
        easterEggHits[easterEggHits.size - 1] = SystemClock.uptimeMillis()
        if (easterEggHits[0] >= SystemClock.uptimeMillis() - 500) {
            try {
                startActivity(Intent(Intent.ACTION_MAIN).setClassName("android", "com.android.internal.app.PlatLogoActivity"))
            } catch (_: Exception) {}
        }
    }

    private fun showToast(msg: String) {
        devToast?.cancel()
        devToast = Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT)
        devToast?.show()
    }

    private fun readCpuInfo(): String {
        val soc = SystemProperties.get("ro.soc.model", "")
        val mfg = SystemProperties.get("ro.soc.manufacturer", "")
        if (soc.isNotEmpty()) {
            return if (mfg.isNotEmpty()) "$mfg $soc" else soc
        }
        return Build.HARDWARE
    }

    private fun readRamSize(): String {
        val ctx = requireContext()
        val am = ctx.getSystemService(ActivityManager::class.java)
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        return Formatter.formatShortFileSize(ctx, mi.totalMem)
    }

    private fun readStorageCapacity(): String {
        val stat = StatFs(Environment.getDataDirectory().path)
        return Formatter.formatShortFileSize(requireContext(), stat.totalBytes)
    }
}
