package com.faltenreich.diaguard;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;

/** Color with a meaning. It always accompanies a text, since not everybody can tell colors apart. */
enum Tone {

    GOOD(R.color.care_teal_container, R.color.care_on_teal_container),
    WARNING(R.color.care_amber_container, R.color.care_on_amber_container),
    BAD(R.color.care_rose_container, R.color.care_on_rose_container),
    INFO(R.color.care_primary_container, R.color.care_on_primary_container),
    NEUTRAL(R.color.care_neutral_container, R.color.care_on_neutral_container);

    @ColorRes
    private final int background;

    @ColorRes
    private final int foreground;

    Tone(@ColorRes int background, @ColorRes int foreground) {
        this.background = background;
        this.foreground = foreground;
    }

    void applyTo(TextView pill, CharSequence text) {
        Context context = pill.getContext();
        pill.setVisibility(View.VISIBLE);
        pill.setText(text);
        pill.setTextColor(ContextCompat.getColor(context, foreground));
        pill.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, background)));
    }

    void applyTo(ImageView tile, @DrawableRes int icon) {
        Context context = tile.getContext();
        tile.setImageResource(icon);
        tile.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(context, foreground)));
        tile.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, background)));
    }
}
