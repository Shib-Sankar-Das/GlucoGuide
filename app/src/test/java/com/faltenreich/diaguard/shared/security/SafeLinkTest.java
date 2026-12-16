package com.faltenreich.diaguard.shared.security;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class SafeLinkTest {

    @Test
    public void httpsLinksAreAllowed() {
        assertEquals("https://example.com/a?b=c", SafeLink.httpsOrNull(" https://example.com/a?b=c "));
    }

    @Test
    public void everythingElseIsRejected() {
        String[] links = {
            null, "", "http://example.com", "javascript:alert(1)", "file:///data/data/x", "content://contacts",
            "intent://x#Intent;scheme=https;end", "tel:112", "/medicines/a.png", "url_to_image",
            "https://", "https://user:password@example.com/", "https://exa mple.com"
        };
        for (String link : links) {
            assertNull(link, SafeLink.httpsOrNull(link));
        }
    }
}
