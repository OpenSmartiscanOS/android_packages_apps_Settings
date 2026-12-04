package com.android.settings.smartisan

import android.app.settings.SettingsEnums
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.android.settings.DisplaySettings
import com.android.settings.R
import com.android.settings.accessibility.AccessibilitySettings
import com.android.settings.accounts.AccountDashboardFragment
import com.android.settings.applications.AppDashboardFragment
import com.android.settings.connecteddevice.NfcAndPaymentFragment
import com.android.settings.core.SubSettingLauncher
import com.android.settings.datausage.DataSaverSummary
import com.android.settings.datetime.DateTimeSettings
import com.android.settings.development.DevelopmentSettingsDashboardFragment
import com.android.settings.deviceinfo.StorageDashboardFragment
import com.android.settings.display.NightDisplaySettings
import com.android.settings.display.darkmode.DarkModeSettingsFragment
import com.android.settings.emergency.EmergencyDashboardFragment
import com.android.settings.fuelgauge.batteryusage.PowerUsageSummary
import com.android.settings.gestures.GestureSettings
import com.android.settings.gestures.OneHandedSettings
import com.android.settings.inputmethod.KeyboardSettings
import com.android.settings.language.LanguageAndRegionSettings
import com.android.settings.localepicker.LocaleListEditor
import com.android.settings.location.LocationSettings
import com.android.settings.network.MobileNetworkListFragment
import com.android.settings.network.tether.TetherSettings
import com.android.settings.notification.ConfigureNotificationSettings
import com.android.settings.notification.modes.ZenModesListFragment
import com.android.settings.privacy.PrivacyDashboardFragment
import com.android.settings.system.ResetDashboardFragment
import com.android.settings.vpn2.VpnSettings

class SmartisanSearchActivity : FragmentActivity() {

    data class SearchItem(
        val titleRes: Int,
        val subtitleRes: Int,
        val keywords: String,
        val action: (Context) -> Unit,
    )

    private lateinit var allItems: List<SearchItem>
    private lateinit var adapter: ResultAdapter
    private lateinit var emptyView: TextView
    private lateinit var blankState: View
    private lateinit var resultList: RecyclerView

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(SmartisanUiHelper.wrapLightContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        overrideActivityTransition(
            OVERRIDE_TRANSITION_OPEN,
            R.anim.smartisan_pop_up_in,
            R.anim.smartisan_stay
        )
        overrideActivityTransition(
            OVERRIDE_TRANSITION_CLOSE,
            R.anim.smartisan_stay,
            R.anim.smartisan_slide_down_out
        )
        setContentView(R.layout.smartisan_search_activity)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        SmartisanUiHelper.applyLightSystemBars(this)
        val topBar = findViewById<View>(R.id.smartisan_search_topbar)
        val root = findViewById<View>(R.id.smartisan_search_root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val sys = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            val top = insets.getInsets(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()).top
            topBar.setPadding(topBar.paddingLeft, top, topBar.paddingRight, topBar.paddingBottom)
            v.setPadding(sys.left, 0, sys.right, sys.bottom)
            WindowInsetsCompat.CONSUMED
        }

        allItems = buildIndex()
        emptyView = findViewById(R.id.smartisan_search_empty)
        blankState = findViewById(R.id.smartisan_search_blank_state)
        resultList = findViewById(R.id.smartisan_search_list)
        resultList.layoutManager = LinearLayoutManager(this)
        resultList.edgeEffectFactory = SmartisanOverScrollEdgeEffectFactory()
        adapter = ResultAdapter(emptyList()) { item ->
            item.action(this)
        }
        resultList.adapter = adapter

        val input = findViewById<EditText>(R.id.smartisan_search_input)
        val clearBtn = findViewById<View>(R.id.smartisan_search_clear)
        findViewById<View>(R.id.smartisan_search_cancel).setOnClickListener { finish() }
        clearBtn.setOnClickListener { input.setText("") }

        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim() ?: ""
                clearBtn.visibility = if (q.isEmpty()) View.GONE else View.VISIBLE
                filter(q)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        input.requestFocus()
        input.postDelayed({
            val imm = getSystemService(InputMethodManager::class.java)
            imm?.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT)
        }, 180)
    }

    private fun filter(query: String) {
        if (query.isEmpty()) {
            adapter.submit(emptyList())
            resultList.visibility = View.GONE
            blankState.visibility = View.VISIBLE
            emptyView.setText(R.string.smartisan_search_prompt)
            return
        }
        val lower = query.lowercase()
        val filtered = allItems.filter { item ->
            getString(item.titleRes).lowercase().contains(lower) ||
                getString(item.subtitleRes).lowercase().contains(lower) ||
                item.keywords.lowercase().contains(lower)
        }
        adapter.submit(filtered)
        if (filtered.isEmpty()) {
            resultList.visibility = View.GONE
            blankState.visibility = View.VISIBLE
            emptyView.setText(R.string.smartisan_search_empty)
        } else {
            blankState.visibility = View.GONE
            resultList.visibility = View.VISIBLE
        }
    }

    private fun frag(cls: Class<*>, titleRes: Int): (Context) -> Unit = { ctx ->
        SubSettingLauncher(ctx)
            .setDestination(cls.name)
            .setTitleRes(titleRes)
            .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE)
            .launch()
    }

    private fun buildIndex(): List<SearchItem> = listOf(
        SearchItem(R.string.smartisan_menu_wlan, R.string.smartisan_menu_more_connectivity, "wifi wlan network internet 无线 网络", frag(SmartisanWifiFragment::class.java, R.string.smartisan_menu_wlan)),
        SearchItem(R.string.smartisan_menu_mobile_data, R.string.smartisan_menu_more_connectivity, "mobile data sim 5g 4g cellular 蜂窝 流量 移动网络", frag(SmartisanMobileDataFragment::class.java, R.string.smartisan_menu_mobile_data)),
        SearchItem(R.string.smartisan_menu_gps, R.string.smartisan_menu_more_connectivity, "gps location 定位 位置", frag(LocationSettings::class.java, R.string.smartisan_menu_gps)),
        SearchItem(R.string.smartisan_menu_bluetooth, R.string.smartisan_menu_more_connectivity, "bluetooth bt pair 蓝牙 耳机", frag(SmartisanBluetoothFragment::class.java, R.string.smartisan_menu_bluetooth)),
        SearchItem(R.string.smartisan_conn_hotspot, R.string.smartisan_menu_more_connectivity, "hotspot tether usb 热点 共享", frag(TetherSettings::class.java, R.string.smartisan_conn_hotspot)),
        SearchItem(R.string.smartisan_conn_vpn, R.string.smartisan_menu_more_connectivity, "vpn proxy 虚拟专用网", frag(VpnSettings::class.java, R.string.smartisan_conn_vpn)),
        SearchItem(R.string.smartisan_conn_nfc, R.string.smartisan_menu_more_connectivity, "nfc payment 支付 刷卡", frag(NfcAndPaymentFragment::class.java, R.string.smartisan_conn_nfc)),
        SearchItem(R.string.smartisan_conn_data_saver, R.string.smartisan_menu_more_connectivity, "data saver 流量节省", frag(DataSaverSummary::class.java, R.string.smartisan_conn_data_saver)),
        SearchItem(R.string.smartisan_menu_more_connectivity, R.string.smartisan_menu_wlan, "private dns cast print 无线 私人dns 投屏 打印", frag(SmartisanMoreConnectivityFragment::class.java, R.string.smartisan_menu_more_connectivity)),
        SearchItem(R.string.smartisan_menu_big_bang, R.string.smartisan_menu_big_bang, "big bang text boom ocr 大爆炸 分词", frag(SmartisanBigBangFragment::class.java, R.string.smartisan_menu_big_bang)),
        SearchItem(R.string.smartisan_menu_themes_wallpapers, R.string.smartisan_menu_themes_wallpapers, "theme wallpaper icon dark 主题 壁纸 图标", frag(SmartisanWallpaperSettingsFragment::class.java, R.string.smartisan_menu_themes_wallpapers)),
        SearchItem(R.string.smartisan_menu_launcher, R.string.smartisan_menu_launcher, "launcher desktop grid home 桌面 宫格", frag(SmartisanLauncherSettingsFragment::class.java, R.string.smartisan_menu_launcher)),
        SearchItem(R.string.smartisan_menu_screen_font, R.string.smartisan_menu_screen_font, "display brightness font refresh rate 120hz 屏幕 亮度 字体 刷新率", frag(SmartisanDisplayFragment::class.java, R.string.smartisan_menu_screen_font)),
        SearchItem(R.string.smartisan_wp_dark_theme, R.string.smartisan_menu_screen_font, "dark mode night 深色 夜间", frag(DarkModeSettingsFragment::class.java, R.string.dark_ui_mode)),
        SearchItem(R.string.smartisan_disp_eye_protection, R.string.smartisan_menu_screen_font, "night light eye 护眼 夜览", frag(NightDisplaySettings::class.java, R.string.night_display_title)),
        SearchItem(R.string.smartisan_menu_sound_vibration, R.string.smartisan_menu_sound_vibration, "sound volume ringtone vibrate haptic 声音 音量 铃声 振动", frag(SmartisanSoundFragment::class.java, R.string.smartisan_menu_sound_vibration)),
        SearchItem(R.string.smartisan_menu_shortcut_keys, R.string.smartisan_menu_shortcut_keys, "shortcut gesture navigation power camera 按键 快捷 导航 手势 电源键", frag(SmartisanShortcutFragment::class.java, R.string.smartisan_menu_shortcut_keys)),
        SearchItem(R.string.smartisan_menu_tnt, R.string.smartisan_menu_tnt, "tnt desktop cast wireless 大屏 桌面 投屏", frag(SmartisanTntFragment::class.java, R.string.smartisan_menu_tnt)),
        SearchItem(R.string.smartisan_menu_refined, R.string.smartisan_menu_refined, "refined obsession badge speed 强迫症 角标 网速", frag(SmartisanRefinedSettingsFragment::class.java, R.string.smartisan_menu_refined)),
        SearchItem(R.string.smartisan_menu_one_handed, R.string.smartisan_menu_one_handed, "one handed 单手", frag(SmartisanOneHandFragment::class.java, R.string.smartisan_menu_one_handed)),
        SearchItem(R.string.smartisan_menu_unlock_security, R.string.smartisan_menu_unlock_security, "security lock fingerprint pin password 解锁 安全 指纹 密码", frag(SmartisanSecurityFragment::class.java, R.string.smartisan_menu_unlock_security)),
        SearchItem(R.string.smartisan_menu_privacy, R.string.smartisan_menu_unlock_security, "privacy permission camera mic 隐私 权限 相机 麦克风", frag(PrivacyDashboardFragment::class.java, R.string.smartisan_menu_privacy)),
        SearchItem(R.string.smartisan_menu_applications, R.string.smartisan_menu_applications, "apps manage default uninstall 应用 管理 默认应用", frag(SmartisanAppsFragment::class.java, R.string.smartisan_menu_applications)),
        SearchItem(R.string.smartisan_menu_notifications, R.string.smartisan_menu_notifications, "notification bubble history 通知 历史 气泡", frag(SmartisanNotificationFragment::class.java, R.string.smartisan_menu_notifications)),
        SearchItem(R.string.smartisan_menu_dnd, R.string.smartisan_menu_notifications, "dnd do not disturb modes 防打扰 勿扰 模式", frag(SmartisanDndFragment::class.java, R.string.smartisan_menu_dnd)),
        SearchItem(R.string.smartisan_menu_battery, R.string.smartisan_menu_battery, "battery power saver charging 电池 电量 省电 充电", frag(PowerUsageSummary::class.java, R.string.smartisan_menu_battery)),
        SearchItem(R.string.smartisan_menu_storage, R.string.smartisan_menu_storage, "storage space cleanup 存储 空间 清理", frag(StorageDashboardFragment::class.java, R.string.smartisan_menu_storage)),
        SearchItem(R.string.smartisan_menu_language_input, R.string.smartisan_menu_language_input, "language keyboard input ime 语言 键盘 输入法", frag(SmartisanLanguageInputFragment::class.java, R.string.smartisan_menu_language_input)),
        SearchItem(R.string.smartisan_lang_system_languages, R.string.smartisan_menu_language_input, "locale english chinese 语言 地区 中文", frag(LanguageAndRegionSettings::class.java, R.string.smartisan_lang_system_languages)),
        SearchItem(R.string.smartisan_lang_keyboards, R.string.smartisan_menu_language_input, "keyboard ime gboard 键盘 输入法", frag(KeyboardSettings::class.java, R.string.smartisan_lang_keyboards)),
        SearchItem(R.string.smartisan_adv_date_time, R.string.smartisan_menu_advanced, "date time clock timezone 日期 时间 时区", frag(DateTimeSettings::class.java, R.string.smartisan_adv_date_time)),
        SearchItem(R.string.smartisan_adv_accounts, R.string.smartisan_menu_advanced, "account password passkey sync 账户 密码 同步", frag(AccountDashboardFragment::class.java, R.string.smartisan_adv_accounts)),
        SearchItem(R.string.smartisan_adv_reset, R.string.smartisan_menu_advanced, "reset factory wipe 恢复出厂 重置", frag(ResetDashboardFragment::class.java, R.string.smartisan_adv_reset)),
        SearchItem(R.string.smartisan_adv_emergency, R.string.smartisan_menu_advanced, "emergency sos safety 紧急 安全", frag(EmergencyDashboardFragment::class.java, R.string.smartisan_adv_emergency)),
        SearchItem(R.string.smartisan_adv_developer, R.string.smartisan_menu_advanced, "developer usb debugging adb 开发者 调试", frag(DevelopmentSettingsDashboardFragment::class.java, R.string.smartisan_adv_developer)),
        SearchItem(R.string.smartisan_menu_advanced, R.string.smartisan_menu_advanced, "advanced system 高级 系统", frag(SmartisanAdvancedSettingsFragment::class.java, R.string.smartisan_menu_advanced)),
        SearchItem(R.string.smartisan_menu_accessibility, R.string.smartisan_menu_accessibility, "accessibility talkback caption 无障碍 辅助", frag(AccessibilitySettings::class.java, R.string.smartisan_menu_accessibility)),
        SearchItem(R.string.smartisan_menu_system_update, R.string.smartisan_menu_system_update, "update ota lineage 更新 升级") { ctx ->
            try { ctx.startActivity(Intent("android.settings.SYSTEM_UPDATE_SETTINGS")) } catch (_: Exception) {}
        },
        SearchItem(R.string.smartisan_menu_experimental, R.string.smartisan_menu_experimental, "experimental beta dev zoom swap tnt 开发功能 实验", frag(SmartisanExperimentalFragment::class.java, R.string.smartisan_menu_experimental)),
        SearchItem(R.string.smartisan_menu_about, R.string.smartisan_menu_about, "about phone model android build kernel 关于 本机 版本 型号", frag(SmartisanAboutFragment::class.java, R.string.smartisan_menu_about)),
    )

    private inner class ResultAdapter(
        private var items: List<SearchItem>,
        private val onClick: (SearchItem) -> Unit,
    ) : RecyclerView.Adapter<ResultAdapter.VH>() {

        inner class VH(view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(R.id.smartisan_search_item_title)
            val sub: TextView = view.findViewById(R.id.smartisan_search_item_sub)
        }

        fun submit(newItems: List<SearchItem>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun getItemCount(): Int = items.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context)
                .inflate(R.layout.smartisan_search_result_row, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.title.setText(item.titleRes)
            holder.sub.setText(item.subtitleRes)
            val cardType = when {
                items.size == 1 -> SmartisanCardDrawable.TYPE_SINGLE
                position == 0 -> SmartisanCardDrawable.TYPE_TOP
                position == items.size - 1 -> SmartisanCardDrawable.TYPE_BOTTOM
                else -> SmartisanCardDrawable.TYPE_MID
            }
            SmartisanCardDrawable.apply(holder.itemView, cardType)
            holder.itemView.setOnClickListener { onClick(item) }
        }
    }
}
