package com.faltenreich.diaguard;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.inputmethod.EditorInfo;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityNutritionBinding;
import com.faltenreich.diaguard.feature.shortcut.Shortcut;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;

/** Ways to find the nutrition values of food. */
public class NutritionActivity extends CareActivity<ActivityNutritionBinding> {

    /** Starts the code scanner right away */
    static final String EXTRA_SCAN = "scan";

    private final ActivityResultLauncher<ScanOptions> scanner = registerForActivityResult(new ScanContract(), result -> {
        if (result.getContents() != null) {
            showCode(result.getContents());
        } else if (getIntent().getBooleanExtra(EXTRA_SCAN, false)) {
            finish();
        }
    });

    @Override
    protected ActivityNutritionBinding createBinding(LayoutInflater inflater) {
        return ActivityNutritionBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        ActivityNutritionBinding binding = getBinding();
        binding.photo.setOnClickListener(view -> open(FoodScannetActivity.class));
        binding.barcode.setOnClickListener(view -> scan());
        binding.database.setOnClickListener(view -> openDiary(Shortcut.SEARCH_FOOD));
        binding.lookUp.setOnClickListener(view -> lookUp());
        Inputs.clearErrorOnChange(binding.code);
        binding.code.setOnEditorActionListener((view, action, event) -> {
            if (action == EditorInfo.IME_ACTION_SEARCH) {
                lookUp();
                return true;
            }
            return false;
        });
        if (savedInstanceState == null && getIntent().getBooleanExtra(EXTRA_SCAN, false)) {
            scan();
        }
    }

    private void scan() {
        scanner.launch(new ScanOptions()
            .setCaptureActivity(CaptureAct.class)
            .setPrompt(getString(R.string.scan_prompt))
            .setBeepEnabled(true)
            .setOrientationLocked(true));
    }

    private void lookUp() {
        String code = Inputs.text(getBinding().code);
        if (Barcode.isProduct(code)) {
            hideKeyboard();
            showCode(code);
        } else {
            Inputs.reject(getBinding().code, getString(R.string.nutrition_manual_error));
        }
    }

    private void showCode(String code) {
        // Going back leads to this screen and not to the scanner
        getIntent().removeExtra(EXTRA_SCAN);
        startActivity(new Intent(this, ScannerActivity.class).putExtra(ScannerActivity.EXTRA_BARCODE, code));
    }
}
