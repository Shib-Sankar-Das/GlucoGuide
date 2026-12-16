package com.faltenreich.diaguard.shared.security;

import java.net.URI;
import java.net.URISyntaxException;

/** Filters links from remote content, so it cannot open other apps or load local files. */
public final class SafeLink {

    private SafeLink() {
    }

    public static String httpsOrNull(String link) {
        if (link == null) {
            return null;
        }
        try {
            URI uri = new URI(link.trim());
            boolean isSafe = "https".equalsIgnoreCase(uri.getScheme())
                && uri.getHost() != null
                && uri.getUserInfo() == null;
            return isSafe ? uri.toString() : null;
        } catch (URISyntaxException exception) {
            return null;
        }
    }
}
