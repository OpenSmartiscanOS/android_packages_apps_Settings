package com.android.settings.smartisan

import android.app.Activity
import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsetsController
import android.widget.TextView
import android.widget.Toolbar
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.RecyclerView
import com.android.settings.R

object SmartisanUiHelper {

    @JvmStatic
    fun isSystemDarkMode(context: Context): Boolean {
        val appUiMode = context.applicationContext.resources.configuration.uiMode
        if ((appUiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES) {
            return true
        }
        val umm = context.getSystemService(UiModeManager::class.java)
        return umm != null && umm.nightMode == UiModeManager.MODE_NIGHT_YES
    }

    @JvmStatic
    fun setUnifiedDarkMode(context: Context, enabled: Boolean) {
        val umm = context.getSystemService(UiModeManager::class.java)
        umm?.setNightModeActivated(enabled)
        try {
            Settings.Global.putInt(context.contentResolver, "navigationbar_theme", if (enabled) 1 else 0)
        } catch (_: Exception) {}
    }

    @JvmStatic
    fun applySmartisanFont(view: View?) {
        // Follow system default font (sans-serif / sans-serif-medium), matching A11 SettingsSmartisan.
    }

    @JvmStatic
    fun wrapLightContext(base: Context): Context {
        val currentNight = base.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        if (currentNight == Configuration.UI_MODE_NIGHT_NO) {
            return base
        }
        val config = Configuration(base.resources.configuration)
        config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                Configuration.UI_MODE_NIGHT_NO
        return base.createConfigurationContext(config)
    }

    @JvmStatic
    fun applyLightSystemBars(activity: Activity) {
        val window = activity.window ?: return
        window.statusBarColor = Color.WHITE
        window.navigationBarColor = Color.TRANSPARENT
        window.isNavigationBarContrastEnforced = false
        val decor = window.decorView
        val controller = decor.windowInsetsController
        if (controller != null) {
            val mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                    WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            controller.setSystemBarsAppearance(mask, mask)
        } else {
            val compat = WindowCompat.getInsetsController(window, decor)
            compat.isAppearanceLightStatusBars = true
            compat.isAppearanceLightNavigationBars = true
        }
    }

    @JvmStatic
    fun setupSmartisanSubSettingsEdgeToEdge(activity: Activity, appBar: View?) {
        WindowCompat.setDecorFitsSystemWindows(activity.window, false)
        applyLightSystemBars(activity)
        val content = activity.findViewById<View>(android.R.id.content) ?: return
        val initialAppBarTop = appBar?.paddingTop ?: 0
        ViewCompat.setOnApplyWindowInsetsListener(content) { v, windowInsets ->
            val insets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars()
                        or WindowInsetsCompat.Type.ime()
                        or WindowInsetsCompat.Type.displayCutout()
            )
            val topInset = windowInsets.getInsets(
                WindowInsetsCompat.Type.statusBars()
                        or WindowInsetsCompat.Type.captionBar()
                        or WindowInsetsCompat.Type.displayCutout()
            ).top
            if (appBar != null) {
                appBar.setPadding(
                    appBar.paddingLeft,
                    initialAppBarTop + topInset,
                    appBar.paddingRight,
                    appBar.paddingBottom
                )
                v.setPadding(insets.left, 0, insets.right, insets.bottom)
            } else {
                v.setPadding(insets.left, topInset, insets.right, insets.bottom)
            }
            WindowInsetsCompat.CONSUMED
        }
    }

    @JvmStatic
    fun configureSmartisanToolbar(toolbar: Toolbar?, titleView: TextView?, title: CharSequence?) {
        if (toolbar != null) {
            toolbar.setTitle("")
            toolbar.setSubtitle("")
            toolbar.setNavigationIcon(R.drawable.smartisan_back_btn_selector)
        }
        if (titleView != null && title != null) {
            titleView.text = title
        }
    }

    @JvmStatic
    fun configureSmartisanRecyclerView(recyclerView: RecyclerView?) {
        if (recyclerView == null) return
        for (i in recyclerView.itemDecorationCount - 1 downTo 0) {
            val dec = recyclerView.getItemDecorationAt(i)
            if (dec.javaClass.name.contains("MarginItemDecoration")) {
                recyclerView.removeItemDecorationAt(i)
            }
        }
        val density = recyclerView.resources.displayMetrics.density
        val topPad = (12 * density).toInt()
        val bottomPad = (24 * density).toInt()
        recyclerView.clipChildren = false
        recyclerView.clipToPadding = false
        (recyclerView.parent as? ViewGroup)?.clipChildren = false
        recyclerView.overScrollMode = View.OVER_SCROLL_ALWAYS
        recyclerView.edgeEffectFactory = SmartisanOverScrollEdgeEffectFactory()
        recyclerView.setPadding(
            0,
            maxOf(recyclerView.paddingTop, topPad),
            0,
            maxOf(recyclerView.paddingBottom, bottomPad)
        )
    }
}
