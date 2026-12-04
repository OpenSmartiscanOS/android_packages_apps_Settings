package com.android.settings.smartisan

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.provider.Settings
import android.util.AttributeSet
import android.view.View
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.android.settings.R
import com.android.settingslib.widget.GroupSectionDividerMixin

class SmartisanNavPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = androidx.preference.R.attr.preferenceStyle,
    defStyleRes: Int = 0,
) : Preference(context, attrs, defStyleAttr, defStyleRes) {
    init {
        layoutResource = R.layout.smartisan_sub_nav_preference
    }
}

class SmartisanTipsPreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : Preference(context, attrs), GroupSectionDividerMixin {
    init {
        layoutResource = R.layout.smartisan_tips_preference
        isSelectable = false
    }
}

class SmartisanCenterCardPreference(
    context: Context,
) : Preference(context) {
    init {
        layoutResource = R.layout.smartisan_center_card_preference
        isSelectable = false
    }
}

class SmartisanRichPreviewPreference(
    context: Context,
    private val useThumbnailFrame: Boolean = false,
) : Preference(context) {
    var customDrawable: Drawable? = null

    init {
        layoutResource = R.layout.smartisan_rich_preview_preference
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val iv = holder.findViewById(android.R.id.icon) as? ImageView ?: return
        if (customDrawable != null) {
            iv.setImageDrawable(customDrawable)
        }
        if (useThumbnailFrame) {
            iv.setBackgroundResource(R.drawable.smartisan_thumbnail_bg)
            val pad = (3 * context.resources.displayMetrics.density).toInt()
            iv.setPadding(pad, pad, pad, pad)
            iv.scaleType = ImageView.ScaleType.CENTER_CROP
        } else {
            iv.background = null
            iv.setPadding(0, 0, 0, 0)
            iv.scaleType = ImageView.ScaleType.FIT_CENTER
        }
    }
}

class SmartisanIllustrationPreference(
    context: Context,
    @DrawableRes private val imageRes: Int,
) : Preference(context) {
    init {
        layoutResource = R.layout.smartisan_illustration_preference
        isSelectable = false
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        (holder.findViewById(R.id.smartisan_illustration_img) as? ImageView)
            ?.setImageResource(imageRes)
    }
}

class SmartisanDualChoicePreference(
    context: Context,
    @DrawableRes private val leftImgRes: Int,
    @DrawableRes private val rightImgRes: Int,
    private val leftLabel: CharSequence? = null,
    private val rightLabel: CharSequence? = null,
    private var selectedIndex: Int = 0, // 0 = left, 1 = right, -1 = static display (no checkmarks)
    private val onSelect: ((Int) -> Unit)? = null,
) : Preference(context) {

    init {
        layoutResource = R.layout.smartisan_dual_choice_preference
        isSelectable = false
    }

    fun setSelected(index: Int) {
        if (selectedIndex != index) {
            selectedIndex = index
            notifyChanged()
        }
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        (holder.findViewById(R.id.smartisan_dual_left_img) as? ImageView)?.setImageResource(leftImgRes)
        (holder.findViewById(R.id.smartisan_dual_right_img) as? ImageView)?.setImageResource(rightImgRes)

        val lTxt = holder.findViewById(R.id.smartisan_dual_left_label) as? TextView
        val rTxt = holder.findViewById(R.id.smartisan_dual_right_label) as? TextView
        if (leftLabel != null) {
            lTxt?.visibility = View.VISIBLE
            lTxt?.text = leftLabel
        } else {
            lTxt?.visibility = View.GONE
        }
        if (rightLabel != null) {
            rTxt?.visibility = View.VISIBLE
            rTxt?.text = rightLabel
        } else {
            rTxt?.visibility = View.GONE
        }

        val lBadge = holder.findViewById(R.id.smartisan_dual_left_badge) as? ImageView
        val rBadge = holder.findViewById(R.id.smartisan_dual_right_badge) as? ImageView
        lBadge?.visibility = if (selectedIndex == 0) View.VISIBLE else View.INVISIBLE
        rBadge?.visibility = if (selectedIndex == 1) View.VISIBLE else View.INVISIBLE

        val lCell = holder.findViewById(R.id.smartisan_dual_left)
        val rCell = holder.findViewById(R.id.smartisan_dual_right)
        if (onSelect != null && selectedIndex >= 0) {
            lCell?.setOnClickListener {
                setSelected(0)
                onSelect.invoke(0)
            }
            rCell?.setOnClickListener {
                setSelected(1)
                onSelect.invoke(1)
            }
        } else {
            lCell?.setOnClickListener(null)
            rCell?.setOnClickListener(null)
        }
    }
}

class SmartisanLauncherPreviewPreference(context: Context) : Preference(context) {

    init {
        layoutResource = R.layout.smartisan_launcher_preview_card
        isSelectable = false
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val cr = context.contentResolver
        var is16Grid = Settings.Global.getInt(cr, "launcher_grid_model", 16) == 16
        var isTrans = Settings.Global.getInt(cr, "launcher_transparent_theme", 0) == 1

        val screenIv = holder.findViewById(R.id.smartisan_lp_screen) as? ImageView
        val g9Txt = holder.findViewById(R.id.smartisan_lp_grid_9_txt) as? TextView
        val g16Txt = holder.findViewById(R.id.smartisan_lp_grid_16_txt) as? TextView
        val classicIv = holder.findViewById(R.id.smartisan_lp_classic_icon) as? ImageView
        val transIv = holder.findViewById(R.id.smartisan_lp_trans_icon) as? ImageView
        val classicTxt = holder.findViewById(R.id.smartisan_lp_classic_txt) as? TextView
        val transTxt = holder.findViewById(R.id.smartisan_lp_trans_txt) as? TextView

        fun refreshUi() {
            val previewRes = when {
                isTrans && is16Grid -> R.drawable.smartisan_large_trans_16
                isTrans && !is16Grid -> R.drawable.smartisan_large_trans_9
                !isTrans && is16Grid -> R.drawable.smartisan_large_grid_16
                else -> R.drawable.smartisan_large_grid_9
            }
            screenIv?.setImageResource(previewRes)
            val activeColor = Color.parseColor("#CC000000")
            val inactiveColor = Color.parseColor("#80000000")
            g9Txt?.setTextColor(if (!is16Grid) activeColor else inactiveColor)
            g16Txt?.setTextColor(if (is16Grid) activeColor else inactiveColor)
            classicIv?.setImageResource(if (!isTrans) R.drawable.smartisan_red_check_on else R.drawable.smartisan_red_check_off)
            transIv?.setImageResource(if (isTrans) R.drawable.smartisan_red_check_on else R.drawable.smartisan_red_check_off)
            classicTxt?.setTextColor(if (!isTrans) activeColor else inactiveColor)
            transTxt?.setTextColor(if (isTrans) activeColor else inactiveColor)
        }

        refreshUi()

        holder.findViewById(R.id.smartisan_lp_grid_9)?.setOnClickListener {
            is16Grid = false
            Settings.Global.putInt(cr, "launcher_grid_model", 9)
            Settings.Global.putInt(cr, "launcher_grid_theme", 0)
            refreshUi()
        }
        holder.findViewById(R.id.smartisan_lp_grid_16)?.setOnClickListener {
            is16Grid = true
            Settings.Global.putInt(cr, "launcher_grid_model", 16)
            Settings.Global.putInt(cr, "launcher_grid_theme", 1)
            refreshUi()
        }
        holder.findViewById(R.id.smartisan_lp_theme_classic)?.setOnClickListener {
            isTrans = false
            Settings.Global.putInt(cr, "launcher_transparent_theme", 0)
            refreshUi()
        }
        holder.findViewById(R.id.smartisan_lp_theme_trans)?.setOnClickListener {
            isTrans = true
            Settings.Global.putInt(cr, "launcher_transparent_theme", 1)
            refreshUi()
        }
    }
}

class SmartisanDetailItemPreference(
    context: Context,
) : Preference(context) {
    var onDetailClick: (() -> Unit)? = null
    var showDetailButton: Boolean = true
    var detailHighlighted: Boolean = true

    init {
        layoutResource = R.layout.smartisan_wifi_item_preference
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val detailBtn = holder.findViewById(R.id.smartisan_detail_btn) as? ImageView
        if (detailBtn != null) {
            detailBtn.visibility = if (showDetailButton) View.VISIBLE else View.GONE
            detailBtn.setImageResource(
                if (detailHighlighted) R.drawable.smartisan_arrow_round_selector
                else R.drawable.smartisan_arrow_round_disabled
            )
            detailBtn.setOnClickListener { onDetailClick?.invoke() }
        }
    }
}

class SmartisanSliderPreference(
    context: Context,
    @DrawableRes private val leftIconRes: Int,
    @DrawableRes private val rightIconRes: Int,
) : Preference(context) {

    var max: Int = 100
        set(value) {
            field = value
            seekBar?.max = value
        }

    var progress: Int = 50
        set(value) {
            field = value.coerceIn(0, max)
            if (seekBar != null && !isTracking) {
                seekBar?.progress = field
            }
        }

    var onProgressChanged: ((progress: Int, fromUser: Boolean) -> Unit)? = null
    var onStopTracking: ((progress: Int) -> Unit)? = null

    private var seekBar: SeekBar? = null
    private var isTracking = false

    init {
        layoutResource = R.layout.smartisan_slider_preference
        isSelectable = false
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        (holder.findViewById(R.id.smartisan_slider_left_icon) as? ImageView)
            ?.setImageResource(leftIconRes)
        (holder.findViewById(R.id.smartisan_slider_right_icon) as? ImageView)
            ?.setImageResource(rightIconRes)
        val sb = holder.findViewById(R.id.smartisan_slider_seekbar) as? SeekBar
        seekBar = sb
        if (sb != null) {
            sb.setOnSeekBarChangeListener(null)
            sb.max = max
            sb.progress = progress
            sb.isEnabled = isEnabled
            sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, value: Int, fromUser: Boolean) {
                    progress = value
                    onProgressChanged?.invoke(value, fromUser)
                }

                override fun onStartTrackingTouch(s: SeekBar?) {
                    isTracking = true
                }

                override fun onStopTrackingTouch(s: SeekBar?) {
                    isTracking = false
                    onStopTracking?.invoke(progress)
                }
            })
        }
    }
}
