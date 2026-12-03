package com.android.settings.smartisan

import android.app.admin.DevicePolicyManager
import android.app.settings.SettingsEnums
import android.content.Intent
import android.hardware.fingerprint.FingerprintManager
import android.os.Bundle
import android.os.UserHandle
import androidx.preference.PreferenceCategory
import com.android.internal.widget.LockPatternUtils
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.biometrics.fingerprint.FingerprintSettings
import com.android.settings.core.SubSettingLauncher
import com.android.settings.password.ChooseLockGeneric
import com.android.settings.privacy.PrivacyDashboardFragment
import com.android.settings.security.LockscreenDashboardFragment
import com.android.settings.security.SecurityAdvancedSettings
import com.android.settings.security.SecuritySettings
import com.android.settingslib.widget.UntitledPreferenceCategory

class SmartisanSecurityFragment : SettingsPreferenceFragment() {

    private lateinit var lockMethodPref: SmartisanNavPreference
    private var fpPref: SmartisanNavPreference? = null

    override fun getMetricsCategory(): Int = SettingsEnums.SECURITY

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_unlock_security)

        // Biometrics section (matches A11 lock_screen_settings_layout.xml)
        val fpManager = ctx.getSystemService(FingerprintManager::class.java)
        if (fpManager != null && fpManager.isHardwareDetected) {
            val bioCat = PreferenceCategory(ctx).apply {
                key = "ssec_bio_cat"
                setTitle(R.string.smartisan_sec_section_biometrics)
            }
            screen.addPreference(bioCat)
            fpPref = SmartisanNavPreference(ctx).apply {
                key = "ssec_fingerprint"
                setTitle(R.string.security_settings_fingerprint_preference_title)
                setOnPreferenceClickListener {
                    startActivity(Intent(ctx, FingerprintSettings::class.java))
                    true
                }
            }
            bioCat.addPreference(fpPref!!)
        }

        // Screen Lock & Password section
        val lockCat = PreferenceCategory(ctx).apply {
            key = "ssec_lock_cat"
            setTitle(R.string.smartisan_sec_section_password)
        }
        screen.addPreference(lockCat)

        lockMethodPref = SmartisanNavPreference(ctx).apply {
            key = "ssec_screen_lock"
            setTitle(R.string.unlock_set_unlock_launch_picker_title)
            setOnPreferenceClickListener {
                startActivity(Intent(ctx, ChooseLockGeneric::class.java))
                true
            }
        }
        lockCat.addPreference(lockMethodPref)

        lockCat.addPreference(SmartisanNavPreference(ctx).apply {
            key = "ssec_lockscreen_prefs"
            setTitle(R.string.lockscreen_settings_title)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(LockscreenDashboardFragment::class.java.name)
                    .setTitleRes(R.string.lockscreen_settings_title)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        // Advanced Security & A16 Privacy
        val advCat = UntitledPreferenceCategory(ctx).apply { key = "ssec_adv_cat" }
        screen.addPreference(advCat)

        advCat.addPreference(SmartisanNavPreference(ctx).apply {
            key = "ssec_more_security"
            setTitle(R.string.security_advanced_settings)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(SecurityAdvancedSettings::class.java.name)
                    .setTitleRes(R.string.security_advanced_settings)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        advCat.addPreference(SmartisanNavPreference(ctx).apply {
            key = "ssec_privacy"
            setTitle(R.string.smartisan_menu_privacy)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(PrivacyDashboardFragment::class.java.name)
                    .setTitleRes(R.string.privacy_dashboard_title)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        advCat.addPreference(SmartisanNavPreference(ctx).apply {
            key = "ssec_all_a16"
            setTitle(R.string.smartisan_sec_all_a16)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(SecuritySettings::class.java.name)
                    .setTitleRes(R.string.security_settings_title)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        preferenceScreen = screen
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_unlock_security)
        syncStates()
    }

    private fun syncStates() {
        val ctx = context ?: return
        val lpu = LockPatternUtils(ctx)
        val userId = UserHandle.myUserId()
        lockMethodPref.summary = when {
            lpu.isLockScreenDisabled(userId) -> ctx.getString(R.string.unlock_set_unlock_off_title)
            !lpu.isSecure(userId) -> ctx.getString(R.string.unlock_set_unlock_none_title)
            else -> when (lpu.getKeyguardStoredPasswordQuality(userId)) {
                DevicePolicyManager.PASSWORD_QUALITY_SOMETHING -> ctx.getString(R.string.unlock_set_unlock_pattern_title)
                DevicePolicyManager.PASSWORD_QUALITY_NUMERIC,
                DevicePolicyManager.PASSWORD_QUALITY_NUMERIC_COMPLEX -> ctx.getString(R.string.unlock_set_unlock_pin_title)
                else -> ctx.getString(R.string.unlock_set_unlock_password_title)
            }
        }
        fpPref?.let { pref ->
            val fp = ctx.getSystemService(FingerprintManager::class.java)
            val count = try { fp?.getEnrolledFingerprints(userId)?.size ?: 0 } catch (_: Exception) { 0 }
            pref.summary = if (count > 0) "$count" else ctx.getString(R.string.smartisan_state_off)
        }
    }
}
