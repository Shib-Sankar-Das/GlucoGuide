package com.faltenreich.diaguard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityMedicineDetailsBinding;
import com.google.android.gms.tasks.Task;
import com.google.android.material.chip.Chip;

import java.util.function.Consumer;

/** Shows a medicine and puts it into the cart. */
public class MedicineDetailsActivity extends CareActivity<ActivityMedicineDetailsBinding> {

    static final String EXTRA_MEDICINE = "medicine";
    private static final String STATE_QUANTITY = "quantity";

    private Medicine medicine;
    private int quantity = 1;

    @Override
    protected ActivityMedicineDetailsBinding createBinding(LayoutInflater inflater) {
        return ActivityMedicineDetailsBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        medicine = Medicine.from(getIntent().getBundleExtra(EXTRA_MEDICINE));
        if (medicine == null) {
            finish();
            return;
        }
        if (savedInstanceState != null) {
            quantity = savedInstanceState.getInt(STATE_QUANTITY, 1);
        }
        ActivityMedicineDetailsBinding binding = getBinding();
        binding.less.setOnClickListener(view -> setQuantity(quantity - 1));
        binding.more.setOnClickListener(view -> setQuantity(quantity + 1));
        binding.addToCart.setOnClickListener(view -> add(task -> Stock.onAdded(this, medicine.getName(), task)));
        binding.buyNow.setOnClickListener(view -> add(task -> {
            if (task.isSuccessful() && task.getResult() != null) {
                open(CartActivity.class);
            } else {
                Stock.onAdded(this, medicine.getName(), task);
            }
        }));
        showMedicine();
        Cart.attachTo(this);
        // Keeps price and stock up to date while the screen is open
        whenVisible(() -> Cart.catalogue(medicine.getName()).addSnapshotListener(this, (document, exception) -> {
            Medicine current = document != null && document.exists() ? Medicine.from(document) : null;
            if (current != null) {
                medicine = current;
                showMedicine();
            }
        }));
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_QUANTITY, quantity);
    }

    private void showMedicine() {
        ActivityMedicineDetailsBinding binding = getBinding();
        CatalogueImage.load(binding.image, medicine.getImagePath(), R.drawable.care_placeholder_medicine);
        binding.name.setText(medicine.getName());
        binding.description.setText(medicine.getDescription());
        Stock.show(binding.stock, medicine);
        Stock.showExpiry(binding.expiry, medicine);
        showIngredients();
        setQuantity(quantity);
        boolean isAvailable = medicine.getAvailableUnits() > 0;
        binding.addToCart.setEnabled(isAvailable);
        binding.buyNow.setEnabled(isAvailable);
    }

    private void showIngredients() {
        ActivityMedicineDetailsBinding binding = getBinding();
        boolean hasIngredients = medicine.getUsedDrugs() != null && !medicine.getUsedDrugs().isEmpty();
        binding.ingredientsTitle.setVisibility(hasIngredients ? View.VISIBLE : View.GONE);
        binding.ingredients.removeAllViews();
        if (hasIngredients) {
            for (String ingredient : medicine.getUsedDrugs()) {
                Chip chip = addChip(binding.ingredients, ingredient, () -> { });
                chip.setCheckable(false);
                chip.setClickable(false);
            }
        }
    }

    private void setQuantity(int newQuantity) {
        ActivityMedicineDetailsBinding binding = getBinding();
        int max = Math.max(1, medicine.getMaxQuantity());
        quantity = Math.max(1, Math.min(newQuantity, max));
        binding.quantity.setText(String.valueOf(quantity));
        binding.less.setEnabled(quantity > 1);
        binding.more.setEnabled(quantity < max);
        binding.price.setText(Money.format(medicine.getPrice() * quantity));
    }

    private void add(Consumer<Task<Medicine>> onAdded) {
        Stock.confirmExpired(this, medicine, () -> addConfirmed(onAdded));
    }

    private void addConfirmed(Consumer<Task<Medicine>> onAdded) {
        getBinding().addToCart.setEnabled(false);
        getBinding().buyNow.setEnabled(false);
        Cart.add(medicine.getName(), quantity).addOnCompleteListener(this, task -> {
            boolean isAvailable = medicine.getAvailableUnits() > 0;
            getBinding().addToCart.setEnabled(isAvailable);
            getBinding().buyNow.setEnabled(isAvailable);
            onAdded.accept(task);
        });
    }
}
