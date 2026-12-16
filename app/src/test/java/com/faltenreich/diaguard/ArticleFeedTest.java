package com.faltenreich.diaguard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;
import java.util.Locale;

public class ArticleFeedTest {

    private static final String FEED = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><rss version=\"2.0\"><channel>"
        + "<title>Feed</title><item>"
        + "<title><![CDATA[Sugar &amp; you <script>alert(1)</script>]]></title>"
        + "<link><![CDATA[https://example.com/article/]]></link>"
        + "<description><![CDATA[Eat well &#8230; <p class=\"link-more\"><a href=\"https://example.com/article/\">"
        + "Continue reading</a></p>]]></description>"
        + "<pubDate><![CDATA[ Fri, 11 Dec 2026 13:00:00 +0530 ]]></pubDate>"
        + "</item></channel></rss>";

    @Test
    public void readsPlainTextFromItems() {
        List<Article> articles = ArticleFeed.parse(FEED);
        assertEquals(1, articles.size());
        Article article = articles.get(0);
        assertEquals("Sugar & you", article.getTitle());
        assertEquals("https://example.com/article/", article.getLink());
        assertEquals("Eat well …", article.getDescription());
        assertEquals("Fri, 11 Dec 2026 13:00:00 +0530", article.getPubDate());
        assertEquals("", article.getImageUrl());
    }

    @Test
    public void datesAreDescribedIfTheirFormatIsKnown() {
        assertEquals("Dec 11, 2026", ArticleFeed.describeDate("Fri, 11 Dec 2026 13:00:00 +0530", Locale.ENGLISH));
        assertEquals("Dec 12, 2026", ArticleFeed.describeDate("Sat, 12 Dec 2026 23:30:00 GMT", Locale.ENGLISH));
        assertEquals("yesterday", ArticleFeed.describeDate("yesterday", Locale.ENGLISH));
        assertEquals("", ArticleFeed.describeDate(null, Locale.ENGLISH));
    }

    @Test
    public void ignoresAnythingButAFeed() {
        assertTrue(ArticleFeed.parse("<html><body>Access denied</body></html>").isEmpty());
        assertTrue(ArticleFeed.parse("").isEmpty());
    }
}
