package com.faltenreich.diaguard;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityArticleDetailBinding;
import com.faltenreich.diaguard.shared.security.SafeLink;

/** Summary of an article with a link to the website it comes from. */
public class ArticleDetailActivity extends CareActivity<ActivityArticleDetailBinding> {

    static final String EXTRA_TITLE = "title";
    static final String EXTRA_IMAGE = "imageUrl";
    static final String EXTRA_DESCRIPTION = "description";
    static final String EXTRA_LINK = "link";
    static final String EXTRA_DATE = "date";

    private String link;

    @Override
    protected ActivityArticleDetailBinding createBinding(LayoutInflater inflater) {
        return ActivityArticleDetailBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        ActivityArticleDetailBinding binding = getBinding();
        link = SafeLink.httpsOrNull(getIntent().getStringExtra(EXTRA_LINK));
        String date = getIntent().getStringExtra(EXTRA_DATE);
        String image = getIntent().getStringExtra(EXTRA_IMAGE);
        if (TextUtils.isEmpty(image)) {
            binding.frame.setVisibility(View.GONE);
        } else {
            CatalogueImage.load(binding.image, image, R.drawable.care_placeholder_article);
        }
        binding.title.setText(getIntent().getStringExtra(EXTRA_TITLE));
        binding.date.setText(date);
        binding.date.setVisibility(date == null || date.isEmpty() ? View.GONE : View.VISIBLE);
        binding.description.setText(getIntent().getStringExtra(EXTRA_DESCRIPTION));
        binding.bottomBar.setVisibility(link != null ? View.VISIBLE : View.GONE);
        binding.more.setOnClickListener(view -> Links.web(this, link));
        binding.toolbar.getMenu().findItem(R.id.share).setVisible(link != null);
    }

    @Override
    protected boolean onMenuItemClick(@NonNull MenuItem item) {
        Links.share(this, getIntent().getStringExtra(EXTRA_TITLE), link);
        return true;
    }
}
