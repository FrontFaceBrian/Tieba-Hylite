package com.huanchengfly.tieba.post.ui.widgets.theme

import android.content.Context
import android.util.AttributeSet
import android.widget.FrameLayout
import androidx.appcompat.widget.Toolbar
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.getColorStateListCompat
import com.huanchengfly.tieba.post.ui.common.theme.interfaces.Tintable
import com.huanchengfly.tieba.post.ui.common.theme.utils.ColorStateListUtils

/**
 * Formerly a Material CollapsingToolbarLayout. The only remaining layout
 * using it (layout_new_toolbar.xml, via the unused
 * activity_app_font_size.xml) does not rely on collapsing behaviour, so
 * this is now a plain container that keeps the theme tint behaviour:
 * the configured text colour is applied to the child Toolbar's title,
 * which is what the collapsed/expanded title colours amounted to here
 * (no title was ever set on the collapsing layout itself).
 */
class TintCollapsingToolbarLayout @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr), Tintable {
    private var textColorResId: Int

    init {
        val array = getContext().obtainStyledAttributes(
            attrs,
            R.styleable.TintCollapsingToolbarLayout,
            defStyleAttr,
            0
        )
        textColorResId = array.getResourceId(R.styleable.TintCollapsingToolbarLayout_textColor, 0)
        array.recycle()
        tint()
    }

    override fun onFinishInflate() {
        super.onFinishInflate()
        tint()
    }

    override fun tint() {
        if (textColorResId == 0) return
        val color = if (isInEditMode) {
            context.getColorStateListCompat(textColorResId).defaultColor
        } else {
            ColorStateListUtils.createColorStateList(context, textColorResId)?.defaultColor
                ?: return
        }
        for (i in 0 until childCount) {
            (getChildAt(i) as? Toolbar)?.setTitleTextColor(color)
        }
    }
}
