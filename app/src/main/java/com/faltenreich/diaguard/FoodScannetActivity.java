package com.faltenreich.diaguard;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.faltenreich.diaguard.databinding.ActivityFoodScannetBinding;
import com.faltenreich.diaguard.databinding.ItemFoodBinding;
import com.faltenreich.diaguard.feature.food.networking.OpenFoodFactsService;
import com.faltenreich.diaguard.feature.preference.data.PreferenceStore;
import com.faltenreich.diaguard.shared.data.database.dao.FoodDao;
import com.faltenreich.diaguard.shared.data.database.entity.Food;
import com.faltenreich.diaguard.shared.security.DiaryAccess;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Recognizes a dish on a photo and looks for its nutrition values after the name has been confirmed. */
public class FoodScannetActivity extends CareActivity<ActivityFoodScannetBinding> {

    private static final String STATE_PHOTO = "photo";
    private static final String STATE_FILE = "file";
    private static final int PHOTO_SIZE = 1024;
    private static final int MAX_FOODS = 12;
    private static final int MIN_SURE_PERCENT = 25;
    /** Waits for the keyboard to close */
    private static final int SCROLL_DELAY = 250;

    private final FoodScanService service = new FoodScanService();

    /** Target of the camera app */
    private Uri file;
    private Uri photo;
    private String query;
    /** Scrolls to the food only once per search, since the list is updated while somebody may already use it */
    private boolean hasScrolled;

    private final ActivityResultLauncher<Uri> camera = registerForActivityResult(
        new ActivityResultContracts.TakePicture(), isSaved -> {
            if (isSaved && file != null) {
                showPhoto(file);
            }
        });

    private final ActivityResultLauncher<PickVisualMediaRequest> gallery = registerForActivityResult(
        new ActivityResultContracts.PickVisualMedia(), uri -> {
            if (uri != null) {
                showPhoto(uri);
            }
        });

    private final ActivityResultLauncher<String> permission = registerForActivityResult(
        new ActivityResultContracts.RequestPermission(), isGranted -> {
            if (isGranted) {
                openCamera();
            } else {
                showMessage(R.string.photo_no_permission);
            }
        });

    @Override
    protected ActivityFoodScannetBinding createBinding(LayoutInflater inflater) {
        return ActivityFoodScannetBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        ActivityFoodScannetBinding binding = getBinding();
        binding.privacy.setText(FoodScanService.isAvailable() ? R.string.photo_privacy_online : R.string.photo_privacy_device);
        binding.takePhoto.setOnClickListener(view -> takePhoto());
        binding.choosePhoto.setOnClickListener(view -> gallery.launch(new PickVisualMediaRequest.Builder()
            .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
            .build()));
        Inputs.onSubmit(binding.foodName, this::searchByName);
        binding.foodNameLayout.setStartIconOnClickListener(view -> searchByName());
        if (savedInstanceState != null) {
            file = savedInstanceState.getParcelable(STATE_FILE);
            Uri previous = savedInstanceState.getParcelable(STATE_PHOTO);
            if (previous != null) {
                showPhoto(previous);
            }
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putParcelable(STATE_FILE, file);
        outState.putParcelable(STATE_PHOTO, photo);
    }

    @Override
    protected void onDestroy() {
        service.cancel();
        if (isFinishing()) {
            getFile().delete();
        }
        super.onDestroy();
    }

    private void takePhoto() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            openCamera();
        } else {
            permission.launch(Manifest.permission.CAMERA);
        }
    }

    /** There is only one photo at a time, which is deleted when the screen gets closed. */
    private File getFile() {
        return new File(new File(getCacheDir(), "photos"), "food.jpg");
    }

    private void openCamera() {
        File target = getFile();
        File directory = target.getParentFile();
        if (directory == null || (!directory.exists() && !directory.mkdirs())) {
            showMessage(R.string.photo_no_camera);
            return;
        }
        file = FileProvider.getUriForFile(this, getPackageName() + ".provider", target);
        try {
            camera.launch(file);
        } catch (ActivityNotFoundException exception) {
            showMessage(R.string.photo_no_camera);
        }
    }

    private void showPhoto(Uri uri) {
        photo = uri;
        ActivityFoodScannetBinding binding = getBinding();
        binding.placeholder.setVisibility(View.GONE);
        binding.photo.setVisibility(View.VISIBLE);
        binding.serviceCard.setVisibility(View.GONE);
        binding.suggestionsView.setVisibility(View.GONE);
        clearFoods();
        setAnalyzing(true);
        load(() -> Glide.with(getApplicationContext())
            .asBitmap()
            .load(uri)
            .skipMemoryCache(true)
            .diskCacheStrategy(DiskCacheStrategy.NONE)
            .centerInside()
            .submit(PHOTO_SIZE, PHOTO_SIZE)
            .get(), bitmap -> {
                if (bitmap == null) {
                    setAnalyzing(false);
                    showMessage(R.string.photo_unreadable);
                    return;
                }
                binding.photo.setImageBitmap(bitmap);
                FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
                if (FoodScanService.isAvailable() && user != null) {
                    recognizeOnline(user, bitmap);
                } else {
                    recognizeOnDevice(bitmap);
                }
            });
    }

    private void setAnalyzing(boolean isAnalyzing) {
        getBinding().progress.setVisibility(isAnalyzing ? View.VISIBLE : View.INVISIBLE);
        getBinding().takePhoto.setEnabled(!isAnalyzing);
        getBinding().choosePhoto.setEnabled(!isAnalyzing);
    }

    private void recognizeOnline(FirebaseUser user, Bitmap bitmap) {
        service.recognize(user, bitmap, new FoodScanService.Listener() {
            @Override
            public void onRecognized(String name, String description) {
                setAnalyzing(false);
                getBinding().serviceCard.setVisibility(View.VISIBLE);
                getBinding().serviceResult.setText(description);
                if (!name.isEmpty()) {
                    choose(name);
                }
            }

            @Override
            public void onFailed(@StringRes int message) {
                showMessage(message);
                recognizeOnDevice(bitmap);
            }
        });
    }

    private void recognizeOnDevice(Bitmap bitmap) {
        load(() -> FoodRecognizer.recognize(getApplicationContext(), bitmap), suggestions -> {
            setAnalyzing(false);
            if (suggestions == null || suggestions.isEmpty()) {
                showMessage(R.string.photo_nothing_found);
                getBinding().foodName.requestFocus();
            } else {
                showSuggestions(suggestions);
            }
        });
    }

    private void showSuggestions(List<FoodRecognizer.Suggestion> suggestions) {
        ActivityFoodScannetBinding binding = getBinding();
        binding.suggestions.removeAllViews();
        boolean isSure = suggestions.get(0).percent >= MIN_SURE_PERCENT;
        binding.suggestionsHint.setText(isSure ? R.string.photo_suggestions_text : R.string.photo_suggestions_unsure);
        for (FoodRecognizer.Suggestion suggestion : suggestions) {
            addChip(binding.suggestions, getString(R.string.photo_suggestion, suggestion.name, suggestion.percent),
                () -> choose(suggestion.name));
        }
        binding.suggestionsView.setVisibility(View.VISIBLE);
    }

    /** A new photo shows another dish, so the previous name and its food do not belong to it. */
    private void clearFoods() {
        query = null;
        getBinding().foodName.setText(null);
        getBinding().foodsTitle.setVisibility(View.GONE);
        getBinding().foods.removeAllViews();
    }

    private void choose(String name) {
        getBinding().foodName.setText(name);
        hideKeyboard();
        search(name);
    }

    private void searchByName() {
        String name = Inputs.text(getBinding().foodName);
        if (name.isEmpty()) {
            getBinding().foodName.requestFocus();
            return;
        }
        hideKeyboard();
        getBinding().suggestions.clearCheck();
        search(name);
    }

    /** Looks for food in the local database first and then in Open Food Facts. */
    private void search(String name) {
        if (name.isEmpty()) {
            return;
        }
        query = name;
        hasScrolled = false;
        getBinding().foods.removeAllViews();
        getBinding().foodsTitle.setVisibility(View.VISIBLE);
        getBinding().foodsTitle.setText(getString(R.string.photo_foods_loading, name));
        // Food that has been created in the diary belongs to its owner
        boolean isOwner = DiaryAccess.isOwner(this);
        load(() -> FoodDao.getInstance().search(name, 0, isOwner, true, true), local -> {
            List<Food> foods = local != null ? local : new ArrayList<>();
            showFoods(name, foods, R.string.photo_foods_loading);
            OpenFoodFactsService.getInstance().search(name, 0, response -> load(
                () -> {
                    if (response == null) {
                        return foods;
                    }
                    List<Food> online = FoodDao.getInstance().createOrUpdate(response);
                    // Searching again sorts the new food, the rest has another name for the same dish
                    List<Food> all = new ArrayList<>(FoodDao.getInstance().search(name, 0, isOwner, true, true));
                    all.addAll(online);
                    return all;
                },
                all -> showFoods(name, all != null ? all : foods,
                    response != null ? R.string.photo_foods_none : R.string.food_service_error)));
        });
    }

    /** @param status Shown while the search goes on or if it has not found anything */
    private void showFoods(String name, List<Food> foods, @StringRes int status) {
        // Ignores the answer to a previous search
        if (!name.equals(query) || isDestroyed()) {
            return;
        }
        ActivityFoodScannetBinding binding = getBinding();
        binding.foods.removeAllViews();
        Set<String> names = new HashSet<>();
        for (Food food : foods) {
            boolean isNew = names.add(food.getName() + "|" + food.getBrand());
            if (isNew && names.size() <= MAX_FOODS) {
                addFood(food);
            }
        }
        boolean isLoading = status == R.string.photo_foods_loading;
        binding.foodsTitle.setText(getString(isLoading || names.isEmpty() ? status : R.string.photo_foods, name));
        if (!names.isEmpty() && !hasScrolled) {
            hasScrolled = true;
            binding.scroll.postDelayed(() -> binding.scroll.smoothScrollTo(0, binding.foodsTitle.getTop()), SCROLL_DELAY);
        }
    }

    private void addFood(Food food) {
        ItemFoodBinding item = ItemFoodBinding.inflate(getLayoutInflater(), getBinding().foods, true);
        String carbohydrates = food.getValueForUi() + " " + PreferenceStore.getInstance().getLabelForMealPer100g(this);
        boolean hasBrand = food.getBrand() != null && !food.getBrand().trim().isEmpty();
        item.name.setText(food.getName());
        item.details.setText(hasBrand ? carbohydrates + " · " + food.getBrand() : carbohydrates);
        item.getRoot().setOnClickListener(view ->
            startActivity(new Intent(this, ScannerActivity.class).putExtra(ScannerActivity.EXTRA_FOOD_ID, food.getId())));
    }
}
