package com.faltenreich.diaguard;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;


import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class ArticleActivity extends AppCompatActivity {

    private static final String RSS_URL = "https://www.healthshots.com/rss-feeds/preventive-care/";
    private static final long MAX_FEED_BYTES = 2 * 1024 * 1024;

    private RecyclerView recyclerView;
    private ArticleAdapter articleAdapter;
    private List<Article> articleList = new ArrayList<>();
    private List<Article> filteredList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_article);

        TextView tvArticles = findViewById(R.id.tvArticles);
        EditText etSearch = findViewById(R.id.etSearch);
        recyclerView = findViewById(R.id.recyclerView);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        articleAdapter = new ArticleAdapter(this, filteredList);
        recyclerView.setAdapter(articleAdapter);

        fetchRSSFeed();

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterArticles(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void fetchRSSFeed() {
        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder().url(RSS_URL).build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                showError();
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (response) {
                    List<Article> articles = response.isSuccessful()
                            ? ArticleFeed.parse(response.peekBody(MAX_FEED_BYTES).string())
                            : new ArrayList<>();
                    if (articles.isEmpty()) {
                        showError();
                        return;
                    }
                    runOnUiThread(() -> {
                        articleList.clear();
                        articleList.addAll(articles);
                        filterArticles(((EditText) findViewById(R.id.etSearch)).getText().toString());
                    });
                }
            }
        });
    }

    private void showError() {
        runOnUiThread(() -> Toast.makeText(this, "Failed to load articles", Toast.LENGTH_SHORT).show());
    }

    private void filterArticles(String query) {
        filteredList.clear();
        for (Article article : articleList) {
            if (article.getTitle().toLowerCase().contains(query.toLowerCase())) {
                filteredList.add(article);
            }
        }
        articleAdapter.notifyDataSetChanged();
    }
}
