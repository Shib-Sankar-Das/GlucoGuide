package com.faltenreich.diaguard;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityLabPackagesBinding;
import com.faltenreich.diaguard.databinding.ItemPackageBinding;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Tests that are offered by a lab. */
public class LabPackagesActivity extends CareActivity<ActivityLabPackagesBinding> {

    static final String EXTRA_LAB_ID = "LAB_ID";
    static final String EXTRA_LAB_NAME = "LAB_NAME";

    private ItemAdapter<PackageModel, ItemPackageBinding> adapter;
    private ListState state;
    private String labId;

    @Override
    protected ActivityLabPackagesBinding createBinding(LayoutInflater inflater) {
        return ActivityLabPackagesBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        labId = getIntent().getStringExtra(EXTRA_LAB_ID);
        if (labId == null) {
            finish();
            return;
        }
        String labName = getIntent().getStringExtra(EXTRA_LAB_NAME);
        getBinding().toolbar.setTitle(labName != null ? labName : getTitle());
        state = ListState.of(getBinding().state, getBinding().refresh, this::loadPackages);
        adapter = new ItemAdapter<>(ItemPackageBinding::inflate, PackageModel::getPackageId, this::bind);
        getBinding().list.setAdapter(adapter);
        loadPackages();
    }

    private void loadPackages() {
        state.showLoading();
        DbQuery.firestore().collection("LAB_TEST_DATA").document(labId).collection("LAB_INFO").get()
            .addOnSuccessListener(this, this::showPackages)
            .addOnFailureListener(this, exception -> state.showError(this::loadPackages));
    }

    private void showPackages(QuerySnapshot result) {
        if (DbQuery.isUnavailable(result)) {
            state.showError(this::loadPackages);
            return;
        }
        List<PackageModel> packages = new ArrayList<>();
        for (DocumentSnapshot document : result) {
            PackageModel model = read(document);
            if (model != null) {
                packages.add(model);
            }
        }
        packages.sort(Comparator.comparingInt(PackageModel::getPrice));
        submit(getBinding().list, adapter, packages);
        if (packages.isEmpty()) {
            state.showMessage(R.drawable.care_ic_science, R.string.packages_empty, R.string.packages_empty_text);
        } else {
            state.showContent();
        }
    }

    /** Returns null if the package does not exist or cannot be read. */
    @Nullable
    static PackageModel read(DocumentSnapshot document) {
        try {
            PackageModel model = document.toObject(PackageModel.class);
            if (model == null || model.getPackageName() == null) {
                return null;
            }
            model.setPackageId(document.getId());
            return model;
        } catch (RuntimeException exception) {
            Log.e(LabPackagesActivity.class.getSimpleName(), "Invalid package: " + document.getId(), exception);
            return null;
        }
    }

    private void bind(PackageModel model, ItemPackageBinding item) {
        item.name.setText(model.getPackageName());
        item.description.setText(model.getDescription());
        item.price.setText(Money.format(model.getPrice()));
        item.getRoot().setOnClickListener(view -> startActivity(new Intent(this, PackageDetailsActivity.class)
            .putExtra(PackageDetailsActivity.EXTRA_PACKAGE, model)
            .putExtra(EXTRA_LAB_ID, labId)));
    }
}
