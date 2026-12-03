package com.android.settings.smartisan

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.ImageView
import android.widget.SeekBar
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
) : Preference(context) {
    init {
        layoutResource = R.layout.smartisan_rich_preview_preference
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
                else R.drawable.smartisan_ic_arrow_round_disabled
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
