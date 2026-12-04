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

        // Section 1: Fingerprint & Face Recognition + A11 2-paragraph privacy tips
        val fpManager = ctx.getSystemService(FingerprintManager::class.java)
        if (fpManager != null && fpManager.isHardwareDetected) {
            val bioCat = PreferenceCategory(ctx).apply {
                key = "ssec_bio_cat"
                setTitle(R.string.smartisan_sec_biometrics_header)
            }
            screen.addPreference(bioCat)
            fpPref = SmartisanNavPreference(ctx).apply {
                key = "ssec_fingerprint"
                setTitle(R.string.smartisan_sec_enroll_fingerprint)
                setOnPreferenceClickListener {
                    startActivity(Intent(ctx, FingerprintSettings::class.java))
                    true
                }
            }
            bioCat.addPreference(fpPref!!)
            screen.addPreference(SmartisanTipsPreference(ctx).apply {
                key = "ssec_fp_tips"
                setTitle(R.string.smartisan_sec_fingerprint_tips)
            })
        }

        // Section 2: Password Settings (锁屏密码 / 锁屏界面偏好)
        val lockCat = PreferenceCategory(ctx).apply {
            key = "ssec_lock_cat"
            setTitle(R.string.smartisan_sec_password_header)
        }
        screen.addPreference(lockCat)

        lockMethodPref = SmartisanNavPreference(ctx).apply {
            key = "ssec_screen_lock"
            setTitle(R.string.smartisan_sec_lockscreen_pwd)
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

        // Section 3: Privacy Dashboard & Permissions
        val privCat = UntitledPreferenceCategory(ctx).apply { key = "ssec_priv_cat" }
        screen.addPreference(privCat)
        privCat.addPreference(SmartisanNavPreference(ctx).apply {
            key = "ssec_privacy"
            setTitle(R.string.privacy_dashboard_title)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(PrivacyDashboardFragment::class.java.name)
                    .setTitleRes(R.string.privacy_dashboard_title)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        // Section 4: Advanced Settings (matches A11 sub_a11_security.png bottom card)
        val advCat = UntitledPreferenceCategory(ctx).apply { key = "ssec_adv_cat" }
        screen.addPreference(advCat)
        advCat.addPreference(SmartisanNavPreference(ctx).apply {
            key = "ssec_more_security"
            setTitle(R.string.smartisan_sec_advanced_short)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(SecurityAdvancedSettings::class.java.name)
                    .setTitleRes(R.string.smartisan_sec_advanced_short)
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
            lpu.isLockScreenDisabled(userId) || !lpu.isSecure(userId) ->
                ctx.getString(R.string.unlock_set_unlock_none_title)
            else -> when (lpu.getKeyguardStoredPasswordQuality(userId)) {
                DevicePolicyManager.PASSWORD_QUALITY_SOMETHING ->
                    ctx.getString(R.string.unlock_set_unlock_pattern_title)
                DevicePolicyManager.PASSWORD_QUALITY_NUMERIC,
                DevicePolicyManager.PASSWORD_QUALITY_NUMERIC_COMPLEX ->
                    ctx.getString(R.string.unlock_set_unlock_pin_title)
                else -> ctx.getString(R.string.unlock_set_unlock_password_title)
            }
        }
        fpPref?.let { pref ->
            val fp = ctx.getSystemService(FingerprintManager::class.java)
            val count = try { fp?.getEnrolledFingerprints(userId)?.size ?: 0 } catch (_: Exception) { 0 }
            pref.summary = if (count > 0) "$count" else null
        }
    }
}
