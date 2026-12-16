package com.faltenreich.diaguard;

import android.graphics.drawable.Drawable;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.appcompat.content.res.AppCompatResources;

import com.bumptech.glide.Glide;
import com.faltenreich.diaguard.shared.security.SafeLink;

/** Loads images from the online catalogue. Anything but a https link is replaced by the placeholder. */
final class CatalogueImage {

    private CatalogueImage() {
    }

    static void load(ImageView view, String link, @DrawableRes int placeholderId) {
        // Glide would load the resource with the theme of the application, which can be another one
        Drawable placeholder = AppCompatResources.getDrawable(view.getContext(), placeholderId);
        Glide.with(view)
            .load(SafeLink.httpsOrNull(link))
            .placeholder(placeholder)
            .error(placeholder)
            .fallback(placeholder)
            .into(view);
    }
}
