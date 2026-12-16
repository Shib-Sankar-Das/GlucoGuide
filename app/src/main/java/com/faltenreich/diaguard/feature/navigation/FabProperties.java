package com.faltenreich.diaguard.feature.navigation;

import android.view.View;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

import com.faltenreich.diaguard.R;

public class FabProperties {

    @DrawableRes private final int iconDrawableResId;
    @StringRes private final int titleResId;
    private final View.OnClickListener onClickListener;

    public FabProperties(
        @DrawableRes int iconDrawableResId,
        @StringRes int titleResId,
        View.OnClickListener onClickListener
    ) {
        this.iconDrawableResId = iconDrawableResId;
        this.titleResId = titleResId;
        this.onClickListener = onClickListener;
    }

    public int getIconDrawableResId() {
        return iconDrawableResId;
    }

    /** Is read out by screen readers, since the button shows only an icon */
    public int getTitleResId() {
        return titleResId;
    }

    public View.OnClickListener getOnClickListener() {
        return onClickListener;
    }

    public static FabProperties addButton(@StringRes int titleResId, View.OnClickListener onClickListener) {
        return new FabProperties(R.drawable.ic_add_fab, titleResId, onClickListener);
    }

    public static FabProperties confirmButton(@StringRes int titleResId, View.OnClickListener onClickListener) {
        return new FabProperties(R.drawable.ic_done, titleResId, onClickListener);
    }
}
