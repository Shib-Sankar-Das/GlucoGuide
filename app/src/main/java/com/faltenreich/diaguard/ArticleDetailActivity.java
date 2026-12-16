package com.faltenreich.diaguard;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.faltenreich.diaguard.shared.security.SafeLink;

public class ArticleDetailActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_article_detail);

        TextView tvArticleDetailTitle = findViewById(R.id.tvArticleDetailTitle);
        ImageView ivArticleDetailImage = findViewById(R.id.ivArticleDetailImage);
        TextView tvArticleDetailDescription = findViewById(R.id.tvArticleDetailDescription);
        Button btnMore = findViewById(R.id.btnMore);

        Intent intent = getIntent();
        String title = intent.getStringExtra("title");
        String imageUrl = intent.getStringExtra("imageUrl");
        String description = intent.getStringExtra("description");

        tvArticleDetailTitle.setText(title);
        tvArticleDetailDescription.setText(description);

        CatalogueImage.load(ivArticleDetailImage, imageUrl, R.drawable.medicine_1);

        // The feed is remote content, so it may only open websites
        String link = SafeLink.httpsOrNull(intent.getStringExtra("link"));
        btnMore.setOnClickListener(v -> {
            if (link == null) {
                Toast.makeText(this, "No link available", Toast.LENGTH_SHORT).show();
                return;
            }
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)));
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this, "No browser found", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
