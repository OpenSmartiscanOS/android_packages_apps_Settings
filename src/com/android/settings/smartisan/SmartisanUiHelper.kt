package com.android.settings.smartisan

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsetsController
import android.widget.TextView
import android.widget.Toolbar
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.RecyclerView
import com.android.settings.R

object SmartisanUiHelper {

    @Volatile private var regularTypeface: Typeface? = null
    @Volatile private var mediumTypeface: Typeface? = null
    @Volatile private var boldTypeface: Typeface? = null

    @JvmStatic
    fun getSmartisanTypeface(context: Context, weightStyle: Int): Typeface? {
        if (regularTypeface == null) {
            synchronized(this) {
                if (regularTypeface == null) {
                    try {
                        regularTypeface = ResourcesCompat.getFont(context, R.font.smartisan_compact_regular)
                        mediumTypeface = ResourcesCompat.getFont(context, R.font.smartisan_compact_medium)
                        boldTypeface = ResourcesCompat.getFont(context, R.font.smartisan_compact_bold)
                    } catch (_: Exception) {}
                }
            }
        }
        return when (weightStyle) {
            Typeface.BOLD -> boldTypeface ?: mediumTypeface ?: regularTypeface
            else -> regularTypeface
        }
    }

    @JvmStatic
    fun applySmartisanFont(view: View?) {
        if (view == null) return
        if (view is TextView) {
            val cur = view.typeface
            val style = if (cur != null && cur.isBold) Typeface.BOLD else Typeface.NORMAL
            val tf = getSmartisanTypeface(view.context, style)
            if (tf != null && cur !== tf) {
                view.typeface = tf
            }
        } else if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                applySmartisanFont(view.getChildAt(i))
            }
        }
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
        window.statusBarColor = Color.TRANSPARENT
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
        if (titleView != null) {
            val tf = mediumTypeface ?: getSmartisanTypeface(titleView.context, Typeface.BOLD)
            if (tf != null) titleView.typeface = tf
            if (title != null) titleView.text = title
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
        recyclerView.clipToPadding = false
        recyclerView.overScrollMode = View.OVER_SCROLL_ALWAYS
        recyclerView.edgeEffectFactory = SmartisanOverScrollEdgeEffectFactory()
        recyclerView.setPadding(
            recyclerView.paddingLeft,
            maxOf(recyclerView.paddingTop, topPad),
            recyclerView.paddingRight,
            maxOf(recyclerView.paddingBottom, bottomPad)
        )
        recyclerView.addOnChildAttachStateChangeListener(object : RecyclerView.OnChildAttachStateChangeListener {
            override fun onChildViewAttachedToWindow(view: View) {
                applySmartisanFont(view)
            }
            override fun onChildViewDetachedFromWindow(view: View) {}
        })
    }
}
