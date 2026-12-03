package com.android.settings.smartisan

import android.app.Activity
import android.app.settings.SettingsEnums
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.preference.PreferenceCategory
import androidx.preference.SwitchPreferenceCompat
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.accessibility.VibrationSettings
import com.android.settings.core.SubSettingLauncher
import com.android.settings.notification.SoundSettings
import com.android.settingslib.widget.UntitledPreferenceCategory

class SmartisanSoundFragment : SettingsPreferenceFragment() {

    companion object {
        private const val REQ_RINGTONE = 301
        private const val REQ_NOTIFICATION = 302
        private const val REQ_ALARM = 303
    }

    private var audioManager: AudioManager? = null
    private lateinit var ringSlider: SmartisanSliderPreference
    private lateinit var mediaSlider: SmartisanSliderPreference
    private lateinit var callSlider: SmartisanSliderPreference
    private lateinit var alarmSlider: SmartisanSliderPreference

    private lateinit var phoneRingPref: SmartisanNavPreference
    private lateinit var notifRingPref: SmartisanNavPreference
    private lateinit var alarmRingPref: SmartisanNavPreference

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            syncVolumes()
        }
    }

    override fun getMetricsCategory(): Int = SettingsEnums.SOUND

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ctx = requireContext()
        val cr = ctx.contentResolver
        audioManager = ctx.getSystemService(AudioManager::class.java)

        val screen = preferenceManager.createPreferenceScreen(ctx)
        screen.setTitle(R.string.smartisan_menu_sound_vibration)

        // Section 1: Vibration (matches A11 sound_settings_layout.xml)
        val vibCat = PreferenceCategory(ctx).apply {
            key = "ss_vib_cat"
            setTitle(R.string.smartisan_sound_section_vibration)
        }
        screen.addPreference(vibCat)
        vibCat.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "ss_vibrate_ring"
            setTitle(R.string.smartisan_sound_vibrate_ring)
            isChecked = Settings.System.getInt(cr, Settings.System.VIBRATE_WHEN_RINGING, 1) == 1
            setOnPreferenceChangeListener { _, newValue ->
                Settings.System.putInt(cr, Settings.System.VIBRATE_WHEN_RINGING, if (newValue as Boolean) 1 else 0)
                true
            }
        })
        vibCat.addPreference(SwitchPreferenceCompat(ctx).apply {
            key = "ss_haptic"
            setTitle(R.string.smartisan_sound_haptic_feedback)
            isChecked = Settings.System.getInt(cr, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) == 1
            setOnPreferenceChangeListener { _, newValue ->
                Settings.System.putInt(cr, Settings.System.HAPTIC_FEEDBACK_ENABLED, if (newValue as Boolean) 1 else 0)
                true
            }
        })
        vibCat.addPreference(SmartisanNavPreference(ctx).apply {
            key = "ss_vib_intensity"
            setTitle(R.string.accessibility_vibration_settings_title)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(VibrationSettings::class.java.name)
                    .setTitleRes(R.string.accessibility_vibration_settings_title)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        // Sections 2-5: Smartisan Slim Blue Volume Sliders (Ring, Media, Call, Alarm)
        ringSlider = addVolumeSection(
            screen, "ss_vol_ring", R.string.ring_volume_option_title,
            AudioManager.STREAM_RING,
            R.drawable.smartisan_ic_vol_ring_min, R.drawable.smartisan_ic_vol_ring_max
        )
        mediaSlider = addVolumeSection(
            screen, "ss_vol_media", R.string.media_volume_option_title,
            AudioManager.STREAM_MUSIC,
            R.drawable.smartisan_ic_vol_media_min, R.drawable.smartisan_ic_vol_media_max
        )
        callSlider = addVolumeSection(
            screen, "ss_vol_call", R.string.call_volume_option_title,
            AudioManager.STREAM_VOICE_CALL,
            R.drawable.smartisan_ic_vol_call_min, R.drawable.smartisan_ic_vol_call_max
        )
        alarmSlider = addVolumeSection(
            screen, "ss_vol_alarm", R.string.alarm_volume_option_title,
            AudioManager.STREAM_ALARM,
            R.drawable.smartisan_ic_vol_alarm_min, R.drawable.smartisan_ic_vol_alarm_max
        )

        // Section 6: Ringtones
        val ringCat = PreferenceCategory(ctx).apply {
            key = "ss_ringtone_cat"
            setTitle(R.string.smartisan_sound_section_ringtones)
        }
        screen.addPreference(ringCat)
        phoneRingPref = SmartisanNavPreference(ctx).apply {
            key = "ss_phone_ringtone"
            setTitle(R.string.ringtone_title)
            setOnPreferenceClickListener {
                launchRingtonePicker(RingtoneManager.TYPE_RINGTONE, REQ_RINGTONE, getString(R.string.ringtone_title))
                true
            }
        }
        ringCat.addPreference(phoneRingPref)

        notifRingPref = SmartisanNavPreference(ctx).apply {
            key = "ss_notif_ringtone"
            setTitle(R.string.notification_ringtone_title)
            setOnPreferenceClickListener {
                launchRingtonePicker(RingtoneManager.TYPE_NOTIFICATION, REQ_NOTIFICATION, getString(R.string.notification_ringtone_title))
                true
            }
        }
        ringCat.addPreference(notifRingPref)

        alarmRingPref = SmartisanNavPreference(ctx).apply {
            key = "ss_alarm_ringtone"
            setTitle(R.string.alarm_ringtone_title)
            setOnPreferenceClickListener {
                launchRingtonePicker(RingtoneManager.TYPE_ALARM, REQ_ALARM, getString(R.string.alarm_ringtone_title))
                true
            }
        }
        ringCat.addPreference(alarmRingPref)

        // Section 7: System Sounds
        val sysCat = PreferenceCategory(ctx).apply {
            key = "ss_syssound_cat"
            setTitle(R.string.smartisan_sound_section_system)
        }
        screen.addPreference(sysCat)
        sysCat.addPreference(makeSystemSoundSwitch(ctx, "ss_dial_tone", R.string.dial_pad_tones_title, Settings.System.DTMF_TONE_WHEN_DIALING, 1))
        sysCat.addPreference(makeSystemSoundSwitch(ctx, "ss_lock_sound", R.string.screen_locking_sounds_title, Settings.System.LOCKSCREEN_SOUNDS_ENABLED, 1))
        sysCat.addPreference(makeSystemSoundSwitch(ctx, "ss_touch_sound", R.string.touch_sounds_title, Settings.System.SOUND_EFFECTS_ENABLED, 0))

        // Section 8: All A16 Sound Options (Spatial Audio, Live Caption, Charging sounds, etc.)
        val allCat = UntitledPreferenceCategory(ctx).apply { key = "ss_all_cat" }
        screen.addPreference(allCat)
        allCat.addPreference(SmartisanNavPreference(ctx).apply {
            key = "ss_all_sound"
            setTitle(R.string.smartisan_sound_all_a16)
            setOnPreferenceClickListener {
                SubSettingLauncher(ctx)
                    .setDestination(SoundSettings::class.java.name)
                    .setTitleRes(R.string.sound_settings)
                    .setSourceMetricsCategory(metricsCategory)
                    .launch()
                true
            }
        })

        preferenceScreen = screen
    }

    private fun addVolumeSection(
        screen: androidx.preference.PreferenceScreen,
        key: String,
        titleRes: Int,
        streamType: Int,
        leftIcon: Int,
        rightIcon: Int,
    ): SmartisanSliderPreference {
        val ctx = requireContext()
        val cat = PreferenceCategory(ctx).apply {
            this.key = "${key}_cat"
            setTitle(titleRes)
        }
        screen.addPreference(cat)
        val am = audioManager
        val maxVol = am?.getStreamMaxVolume(streamType) ?: 15
        val curVol = am?.getStreamVolume(streamType) ?: (maxVol / 2)
        val slider = SmartisanSliderPreference(ctx, leftIcon, rightIcon).apply {
            this.key = key
            max = maxVol
            progress = curVol
            onProgressChanged = { value, fromUser ->
                if (fromUser) {
                    try {
                        am?.setStreamVolume(streamType, value, 0)
                    } catch (_: Exception) {}
                }
            }
            onStopTracking = { value ->
                try {
                    am?.setStreamVolume(streamType, value, AudioManager.FLAG_PLAY_SOUND)
                } catch (_: Exception) {}
            }
        }
        cat.addPreference(slider)
        return slider
    }

    private fun makeSystemSoundSwitch(
        ctx: Context,
        key: String,
        titleRes: Int,
        settingKey: String,
        defaultVal: Int,
    ): SwitchPreferenceCompat {
        val cr = ctx.contentResolver
        return SwitchPreferenceCompat(ctx).apply {
            this.key = key
            setTitle(titleRes)
            isChecked = Settings.System.getInt(cr, settingKey, defaultVal) == 1
            setOnPreferenceChangeListener { _, newValue ->
                Settings.System.putInt(cr, settingKey, if (newValue as Boolean) 1 else 0)
                true
            }
        }
    }

    private fun launchRingtonePicker(type: Int, requestCode: Int, title: String) {
        val existing = RingtoneManager.getActualDefaultRingtoneUri(requireContext(), type)
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, type)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, title)
            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
        }
        try {
            @Suppress("DEPRECATION")
            startActivityForResult(intent, requestCode)
        } catch (_: Exception) {}
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != Activity.RESULT_OK || data == null) return
        @Suppress("DEPRECATION")
        val uri = data.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        val type = when (requestCode) {
            REQ_RINGTONE -> RingtoneManager.TYPE_RINGTONE
            REQ_NOTIFICATION -> RingtoneManager.TYPE_NOTIFICATION
            REQ_ALARM -> RingtoneManager.TYPE_ALARM
            else -> return
        }
        RingtoneManager.setActualDefaultRingtoneUri(requireContext(), type, uri)
        syncRingtones()
    }

    override fun onStart() {
        super.onStart()
        activity?.setTitle(R.string.smartisan_menu_sound_vibration)
        requireContext().registerReceiver(
            volumeReceiver,
            IntentFilter("android.media.VOLUME_CHANGED_ACTION"),
            Context.RECEIVER_EXPORTED
        )
        syncVolumes()
        syncRingtones()
    }

    override fun onStop() {
        super.onStop()
        try {
            requireContext().unregisterReceiver(volumeReceiver)
        } catch (_: Exception) {}
    }

    private fun syncVolumes() {
        val am = audioManager ?: return
        ringSlider.progress = am.getStreamVolume(AudioManager.STREAM_RING)
        mediaSlider.progress = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        callSlider.progress = am.getStreamVolume(AudioManager.STREAM_VOICE_CALL)
        alarmSlider.progress = am.getStreamVolume(AudioManager.STREAM_ALARM)
    }

    private fun syncRingtones() {
        val ctx = context ?: return
        phoneRingPref.summary = ringtoneName(ctx, RingtoneManager.TYPE_RINGTONE)
        notifRingPref.summary = ringtoneName(ctx, RingtoneManager.TYPE_NOTIFICATION)
        alarmRingPref.summary = ringtoneName(ctx, RingtoneManager.TYPE_ALARM)
    }

    private fun ringtoneName(ctx: Context, type: Int): String {
        val uri = RingtoneManager.getActualDefaultRingtoneUri(ctx, type)
            ?: return ctx.getString(R.string.smartisan_sound_silent)
        return RingtoneManager.getRingtone(ctx, uri)?.getTitle(ctx) ?: ""
    }
}
