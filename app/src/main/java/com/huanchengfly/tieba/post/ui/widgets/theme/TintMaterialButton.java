package com.huanchengfly.tieba.post.ui.widgets.theme;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.AppCompatButton;

import com.huanchengfly.tieba.post.R;
import com.huanchengfly.tieba.post.ui.common.theme.interfaces.Tintable;
import com.huanchengfly.tieba.post.ui.common.theme.utils.ColorStateListUtils;

/**
 * Formerly a MaterialButton; now an AppCompatButton keeping the same
 * theme tint attributes (buttonBackgroundTint / buttonTextColor /
 * buttonStrokeColor, also settable from Widget.Button styles). The
 * stroke, which MaterialButton drew itself, is drawn as a foreground
 * outline; no current layout or style sets a stroke colour.
 */
public class TintMaterialButton extends AppCompatButton implements Tintable {
    private int mBackgroundTintResId;
    private int mTextColorResId;
    private int mStrokeColorResId;
    private boolean mStrokeForegroundApplied;

    public TintMaterialButton(@NonNull Context context) {
        this(context, null);
    }

    public TintMaterialButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public TintMaterialButton(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        if (isInEditMode()) {
            return;
        }
        if (attrs == null) {
            mBackgroundTintResId = 0;
            mTextColorResId = 0;
            mStrokeColorResId = 0;
            applyTintColor();
            return;
        }
        TypedArray array = getContext().obtainStyledAttributes(attrs, R.styleable.TintMaterialButton, defStyleAttr, 0);
        mBackgroundTintResId = array.getResourceId(R.styleable.TintMaterialButton_buttonBackgroundTint, 0);
        mTextColorResId = array.getResourceId(R.styleable.TintMaterialButton_buttonTextColor, 0);
        mStrokeColorResId = array.getResourceId(R.styleable.TintMaterialButton_buttonStrokeColor, 0);
        array.recycle();
        applyTintColor();
    }

    @Override
    public void tint() {
        applyTintColor();
    }

    private void applyTintColor() {
        if (mTextColorResId != 0) {
            setTextColor(ColorStateListUtils.createColorStateList(getContext(), mTextColorResId));
        }
        if (mBackgroundTintResId != 0) {
            setBackgroundTintList(ColorStateListUtils.createColorStateList(getContext(), mBackgroundTintResId));
        }
        if (mStrokeColorResId != 0) {
            GradientDrawable stroke = new GradientDrawable();
            stroke.setShape(GradientDrawable.RECTANGLE);
            stroke.setColor(Color.TRANSPARENT);
            // Matches the 16dp corner radius of the Widget.Button styles.
            stroke.setCornerRadius(16f * getResources().getDisplayMetrics().density);
            ColorStateList strokeColor =
                    ColorStateListUtils.createColorStateList(getContext(), mStrokeColorResId);
            stroke.setStroke(
                    Math.max(1, Math.round(getResources().getDisplayMetrics().density)),
                    strokeColor != null ? strokeColor.getDefaultColor() : Color.TRANSPARENT);
            setForeground(stroke);
            mStrokeForegroundApplied = true;
        } else if (mStrokeForegroundApplied) {
            setForeground(null);
            mStrokeForegroundApplied = false;
        }
    }

    public void setTextColorResId(int textColorResId) {
        mTextColorResId = textColorResId;
        applyTintColor();
    }

    public void setBackgroundTintResId(int backgroundTintResId) {
        mBackgroundTintResId = backgroundTintResId;
        applyTintColor();
    }
}
