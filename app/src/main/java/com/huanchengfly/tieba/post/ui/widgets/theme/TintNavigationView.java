package com.huanchengfly.tieba.post.ui.widgets.theme;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.util.AttributeSet;
import android.widget.FrameLayout;

import com.huanchengfly.tieba.post.R;
import com.huanchengfly.tieba.post.ui.common.theme.interfaces.Tintable;
import com.huanchengfly.tieba.post.ui.common.theme.utils.ThemeUtils;

/**
 * Formerly a Material NavigationView. Its only layout
 * (fragment_menu_dialog.xml) belonged to the removed MenuDialogFragment
 * and has no remaining entry point, so this is now a plain container
 * that keeps the background tint behaviour so the layout still inflates.
 * The item icon/text tint attributes are still parsed but have no menu
 * items to apply to.
 */
public class TintNavigationView extends FrameLayout implements Tintable {
    private int mBackgroundTintResId;
    private int mItemIconTintResId;
    private int mItemTextTintResId;

    public TintNavigationView(Context context) {
        this(context, null);
    }

    public TintNavigationView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public TintNavigationView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        if (isInEditMode()) {
            return;
        }
        if (attrs == null) {
            mBackgroundTintResId = R.color.transparent;
            mItemIconTintResId = 0;
            mItemTextTintResId = 0;
            applyTintColor();
            return;
        }
        TypedArray array = getContext().obtainStyledAttributes(attrs, R.styleable.TintNavigationView, defStyleAttr, 0);
        mBackgroundTintResId = array.getResourceId(R.styleable.TintNavigationView_navigationBackgroundTint, R.color.transparent);
        mItemIconTintResId = array.getResourceId(R.styleable.TintNavigationView_itemIconTint, 0);
        mItemTextTintResId = array.getResourceId(R.styleable.TintNavigationView_itemTextTint, 0);
        array.recycle();
        applyTintColor();
    }

    private void applyTintColor() {
        if (getBackground() == null) {
            setBackgroundColor(ThemeUtils.getColorById(getContext(), mBackgroundTintResId));
        } else {
            setBackgroundTintList(ColorStateList.valueOf(ThemeUtils.getColorById(getContext(), mBackgroundTintResId)));
        }
        // mItemIconTintResId / mItemTextTintResId: no menu items remain to tint.
    }

    @Override
    public void tint() {
        applyTintColor();
    }
}
