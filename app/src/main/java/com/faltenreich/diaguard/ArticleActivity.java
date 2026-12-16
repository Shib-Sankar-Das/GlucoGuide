package com.faltenreich.diaguard;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityArticleBinding;
import com.faltenreich.diaguard.databinding.ItemArticleBinding;
import com.faltenreich.diaguard.shared.Helper;
import com.faltenreich.diaguard.shared.networking.HttpClient;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/** Articles about preventive care from a public feed. */
public class ArticleActivity extends CareActivity<ActivityArticleBinding> {

    private static final String RSS_URL = "https://www.healthshots.com/rss-feeds/preventive-care/";
    private static final long MAX_FEED_BYTES = 2 * 1024 * 1024;

    private final OkHttpClient client = HttpClient.withTimeout(30);
    private final List<Article> articles = new ArrayList<>();
    private ItemAdapter<Article, ItemArticleBinding> adapter;
    private ListState state;

    @Override
    protected ActivityArticleBinding createBinding(LayoutInflater inflater) {
        return ActivityArticleBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        ActivityArticleBinding binding = getBinding();
        state = ListState.of(binding.state, binding.refresh, this::loadArticles);
        adapter = new ItemAdapter<>(ItemArticleBinding::inflate, article -> article.getTitle() + article.getLink(), this::bind);
        binding.list.setAdapter(adapter);
        Inputs.onChange(binding.search, text -> {
            if (!articles.isEmpty()) {
                showArticles();
            }
        });
        loadArticles();
    }

    @Override
    protected void onDestroy() {
        client.dispatcher().cancelAll();
        super.onDestroy();
    }

    private void loadArticles() {
        state.showLoading();
        load(this::requestArticles, result -> {
            if (result == null || result.isEmpty()) {
                state.showError(this::loadArticles);
                return;
            }
            articles.clear();
            articles.addAll(result);
            showArticles();
        });
    }

    private List<Article> requestArticles() throws IOException {
        try (Response response = client.newCall(new Request.Builder().url(RSS_URL).build()).execute()) {
            return response.isSuccessful()
                ? ArticleFeed.parse(response.peekBody(MAX_FEED_BYTES).string())
                : new ArrayList<>();
        }
    }

    private void showArticles() {
        String query = Inputs.text(getBinding().search).toLowerCase(Locale.getDefault());
        List<Article> matches = new ArrayList<>();
        for (Article article : articles) {
            String text = article.getTitle() + "\n" + article.getDescription();
            if (text.toLowerCase(Locale.getDefault()).contains(query)) {
                matches.add(article);
            }
        }
        submit(getBinding().list, adapter, matches, query);
        if (matches.isEmpty()) {
            state.showMessage(R.drawable.care_ic_article, R.string.articles_empty, R.string.articles_empty_text);
        } else {
            state.showContent();
        }
    }

    private void bind(Article article, ItemArticleBinding item) {
        boolean hasImage = !TextUtils.isEmpty(article.getImageUrl());
        item.frame.setVisibility(hasImage ? View.VISIBLE : View.GONE);
        if (hasImage) {
            CatalogueImage.load(item.image, article.getImageUrl(), R.drawable.care_placeholder_article);
        }
        // There is enough space for the beginning of the text if there is no image
        item.excerpt.setText(article.getDescription());
        item.excerpt.setVisibility(hasImage || TextUtils.isEmpty(article.getDescription()) ? View.GONE : View.VISIBLE);
        item.title.setText(article.getTitle());
        String date = ArticleFeed.describeDate(article.getPubDate(), Helper.getLocale(this));
        item.date.setText(date);
        item.date.setVisibility(date.isEmpty() ? View.GONE : View.VISIBLE);
        item.getRoot().setOnClickListener(view -> startActivity(new Intent(this, ArticleDetailActivity.class)
            .putExtra(ArticleDetailActivity.EXTRA_TITLE, article.getTitle())
            .putExtra(ArticleDetailActivity.EXTRA_IMAGE, article.getImageUrl())
            .putExtra(ArticleDetailActivity.EXTRA_DESCRIPTION, article.getDescription())
            .putExtra(ArticleDetailActivity.EXTRA_LINK, article.getLink())
            .putExtra(ArticleDetailActivity.EXTRA_DATE, date)));
    }
}
