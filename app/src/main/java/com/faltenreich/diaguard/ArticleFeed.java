package com.faltenreich.diaguard;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;

import java.util.ArrayList;
import java.util.List;

/** Reads the articles of a RSS feed as plain text. */
final class ArticleFeed {

    private ArticleFeed() {
    }

    static List<Article> parse(String rss) {
        List<Article> articles = new ArrayList<>();
        for (Element item : Jsoup.parse(rss, "", Parser.xmlParser()).select("item")) {
            // Link to the article, which is also available as a button
            Document description = Jsoup.parse(item.select("description").text());
            description.select(".link-more").remove();

            Article article = new Article();
            article.setTitle(Jsoup.parse(item.select("title").text()).text());
            article.setLink(item.select("link").text().trim());
            article.setDescription(description.text());
            article.setPubDate(item.select("pubDate").text().trim());
            article.setImageUrl(item.select("media|content").attr("url"));
            articles.add(article);
        }
        return articles;
    }
}
