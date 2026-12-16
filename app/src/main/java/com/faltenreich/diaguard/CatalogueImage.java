package com.faltenreich.diaguard;

import android.widget.ImageView;

import androidx.annotation.DrawableRes;

import com.bumptech.glide.Glide;
import com.faltenreich.diaguard.shared.security.SafeLink;

/** Loads images from the online catalogue. Anything but a https link is replaced by the placeholder. */
final class CatalogueImage {

    private CatalogueImage() {
    }

    static void load(ImageView view, String link, @DrawableRes int placeholder) {
        Glide.with(view)
            .load(SafeLink.httpsOrNull(link))
            .placeholder(placeholder)
            .error(placeholder)
            .fallback(placeholder)
            .into(view);
    }
}
