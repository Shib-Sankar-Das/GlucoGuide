package com.faltenreich.diaguard;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityStoreBinding;
import com.faltenreich.diaguard.databinding.ItemMedicineBinding;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Catalogue of the pharmacy. */
public class StoreActivity extends CareActivity<ActivityStoreBinding> {

    private final List<Medicine> medicines = new ArrayList<>();
    private ItemAdapter<Medicine, ItemMedicineBinding> adapter;
    private ListState state;

    @Override
    protected ActivityStoreBinding createBinding(LayoutInflater inflater) {
        return ActivityStoreBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        ActivityStoreBinding binding = getBinding();
        state = ListState.of(binding.state, binding.refresh, this::loadMedicines);
        adapter = new ItemAdapter<>(ItemMedicineBinding::inflate, Medicine::getName, this::bind);
        binding.list.setAdapter(adapter);
        Inputs.onChange(binding.search, text -> showMedicines());
        binding.filterAvailable.setOnCheckedChangeListener((view, isChecked) -> showMedicines());
        binding.sortPrice.setOnCheckedChangeListener((view, isChecked) -> showMedicines());
        Cart.attachTo(this);
        // The stock changes with every order, so it is loaded whenever the screen becomes visible.
        whenVisible(this::loadMedicines);
    }

    private void loadMedicines() {
        state.showLoading();
        DbQuery.firestore().collection("MEDICINES").get()
            .addOnSuccessListener(this, this::onLoaded)
            .addOnFailureListener(this, exception -> state.showError(this::loadMedicines));
    }

    private void onLoaded(QuerySnapshot result) {
        if (DbQuery.isUnavailable(result)) {
            state.showError(this::loadMedicines);
            return;
        }
        medicines.clear();
        medicines.addAll(Cart.read(result));
        showMedicines();
    }

    private void showMedicines() {
        String query = Inputs.text(getBinding().search).toLowerCase(Locale.getDefault());
        List<Medicine> matches = new ArrayList<>();
        for (Medicine medicine : medicines) {
            boolean isAvailable = medicine.getAvailableUnits() > 0 || !getBinding().filterAvailable.isChecked();
            if (isAvailable && matches(medicine, query)) {
                matches.add(medicine);
            }
        }
        matches.sort(getBinding().sortPrice.isChecked()
            ? Comparator.comparingDouble(Medicine::getPrice)
            : Comparator.comparing(Medicine::getName, String.CASE_INSENSITIVE_ORDER));
        submit(getBinding().list, adapter, matches,
            Arrays.asList(query, getBinding().filterAvailable.isChecked(), getBinding().sortPrice.isChecked()));
        if (matches.isEmpty()) {
            state.showMessage(R.drawable.care_ic_medication, R.string.store_empty, R.string.store_empty_text);
        } else {
            state.showContent();
        }
    }

    private static boolean matches(Medicine medicine, String query) {
        if (medicine.getName().toLowerCase(Locale.getDefault()).contains(query)) {
            return true;
        }
        if (medicine.getUsedDrugs() != null) {
            for (String drug : medicine.getUsedDrugs()) {
                if (drug != null && drug.toLowerCase(Locale.getDefault()).contains(query)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void bind(Medicine medicine, ItemMedicineBinding item) {
        CatalogueImage.load(item.image, medicine.getImagePath(), R.drawable.care_placeholder_medicine);
        item.name.setText(medicine.getName());
        item.price.setText(Money.format(medicine.getPrice()));
        Stock.show(item.stock, medicine);
        item.add.setEnabled(medicine.getAvailableUnits() > 0);
        item.add.setContentDescription(getString(R.string.store_add_medicine, medicine.getName()));
        item.add.setOnClickListener(view -> Stock.confirmExpired(this, medicine, () -> {
            item.add.setEnabled(false);
            Cart.add(medicine.getName(), 1).addOnCompleteListener(this, task -> {
                item.add.setEnabled(true);
                Stock.onAdded(this, medicine.getName(), task);
            });
        }));
        item.getRoot().setOnClickListener(view -> startActivity(new Intent(this, MedicineDetailsActivity.class)
            .putExtra(MedicineDetailsActivity.EXTRA_MEDICINE, medicine.toBundle())));
    }
}
