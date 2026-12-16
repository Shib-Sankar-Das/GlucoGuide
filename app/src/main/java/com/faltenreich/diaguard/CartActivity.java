package com.faltenreich.diaguard;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityCartBinding;
import com.faltenreich.diaguard.databinding.ItemCartBinding;
import com.faltenreich.diaguard.shared.Helper;
import com.google.android.gms.tasks.Task;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;

import org.joda.time.DateTime;
import org.joda.time.LocalDate;

import java.util.ArrayList;
import java.util.List;

/** Cart and checkout. */
public class CartActivity extends CareActivity<ActivityCartBinding> {

    private static final String STATE_DATE = "date";
    private static final String STATE_HOUR = "hour";
    private static final String STATE_PAYMENT = "payment";
    private static final int DAYS_IN_ADVANCE = 30;
    private static final int NO_HOUR = -1;

    private final List<Medicine> cart = new ArrayList<>();
    private ItemAdapter<Medicine, ItemCartBinding> adapter;
    private ListState state;
    private LocalDate date;
    private int hour = NO_HOUR;
    private String payment;
    private boolean isOrdering;

    @Override
    protected ActivityCartBinding createBinding(LayoutInflater inflater) {
        return ActivityCartBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        ActivityCartBinding binding = getBinding();
        state = new ListState(binding.state, binding.content);
        adapter = new ItemAdapter<>(ItemCartBinding::inflate, Medicine::getName, this::bind);
        binding.list.setAdapter(adapter);
        if (savedInstanceState != null) {
            date = (LocalDate) savedInstanceState.getSerializable(STATE_DATE);
            hour = savedInstanceState.getInt(STATE_HOUR, NO_HOUR);
            payment = savedInstanceState.getString(STATE_PAYMENT);
        }
        if (date == null || !hasSlot(date)) {
            date = getFirstDate();
        }

        Inputs.clearErrorOnChange(binding.address);
        binding.date.setOnClickListener(view ->
            pickDate(R.string.cart_date, date, getFirstDate(), LocalDate.now().plusDays(DAYS_IN_ADVANCE), this::setDate));
        binding.payUpi.setOnClickListener(view -> setPayment(Orders.PAYMENT_UPI));
        binding.payCash.setOnClickListener(view -> setPayment(Orders.PAYMENT_CASH));
        binding.order.setOnClickListener(view -> order());
        setDate(date);
        setPayment(payment);
        state.showLoading();
        whenVisible(this::loadCart);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putSerializable(STATE_DATE, date);
        outState.putInt(STATE_HOUR, hour);
        outState.putString(STATE_PAYMENT, payment);
    }

    private void loadCart() {
        Cart.collection().addSnapshotListener(this, (documents, exception) -> {
            if (exception != null || documents == null) {
                state.showError(this::recreate);
            } else if (!isOrdering) {
                showCart(Cart.read(documents));
            }
        });
    }

    private void showCart(List<Medicine> medicines) {
        ActivityCartBinding binding = getBinding();
        cart.clear();
        cart.addAll(medicines);
        submit(binding.list, adapter, medicines);
        binding.total.setText(Money.format(Medicine.getTotal(medicines)));
        binding.bottomBar.setVisibility(medicines.isEmpty() ? View.GONE : View.VISIBLE);
        if (medicines.isEmpty()) {
            state.showMessage(R.drawable.care_ic_shopping_cart, R.string.cart_empty, R.string.cart_empty_text, R.string.store_title, () -> {
                startActivity(new Intent(this, StoreActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
                finish();
            });
        } else {
            state.showContent();
        }
    }

    private void bind(Medicine medicine, ItemCartBinding item) {
        CatalogueImage.load(item.image, medicine.getImagePath(), R.drawable.care_placeholder_medicine);
        item.name.setText(medicine.getName());
        item.price.setText(getString(R.string.price_each, Money.format(medicine.getPrice())));
        item.quantity.setText(String.valueOf(medicine.getQuantity()));
        item.total.setText(Money.format(medicine.getTotal()));
        item.less.setEnabled(medicine.getQuantity() > 1);
        item.more.setEnabled(medicine.getQuantity() < medicine.getMaxQuantity());
        item.less.setOnClickListener(view -> setQuantity(medicine, item, medicine.getQuantity() - 1));
        item.more.setOnClickListener(view -> setQuantity(medicine, item, medicine.getQuantity() + 1));
        item.remove.setContentDescription(getString(R.string.cart_remove_medicine, medicine.getName()));
        item.remove.setOnClickListener(view -> remove(medicine));
    }

    /** The new quantity is shown by the listener on the cart as soon as it has been stored. */
    private void setQuantity(Medicine medicine, ItemCartBinding item, int quantity) {
        item.less.setEnabled(false);
        item.more.setEnabled(false);
        Task<Medicine> task = Cart.setQuantity(medicine.getName(), quantity);
        task.addOnCompleteListener(this, result -> {
            if (!result.isSuccessful()) {
                showMessage(DbQuery.describe(result.getException()));
                bind(medicine, item);
            } else if (result.getResult() == null) {
                showMessage(getString(R.string.cart_sold_out, medicine.getName()));
                bind(medicine, item);
            }
        });
    }

    private void remove(Medicine medicine) {
        Cart.remove(medicine.getName());
        if (cart.size() <= 1) {
            // Otherwise the message would be attached to a bar that is about to disappear
            getBinding().bottomBar.setVisibility(View.GONE);
        }
        showMessage(getString(R.string.cart_removed, medicine.getName()), R.string.undo, () ->
            Cart.add(medicine.getName(), medicine.getQuantity()).addOnFailureListener(this, exception ->
                showMessage(DbQuery.describe(exception))));
    }

    private static boolean hasSlot(LocalDate date) {
        for (int startHour : Schedule.DELIVERY_HOURS) {
            if (Schedule.isDeliveryPossible(date, startHour, DateTime.now())) {
                return true;
            }
        }
        return false;
    }

    private static LocalDate getFirstDate() {
        LocalDate today = LocalDate.now();
        return hasSlot(today) ? today : today.plusDays(1);
    }

    private void setDate(LocalDate newDate) {
        date = newDate;
        ActivityCartBinding binding = getBinding();
        binding.date.setText(Schedule.describeDate(date, Helper.getLocale(this)));
        binding.times.removeAllViews();
        if (!Schedule.isDeliveryPossible(date, hour != NO_HOUR ? hour : 0, DateTime.now())) {
            hour = NO_HOUR;
        }
        for (int startHour : Schedule.DELIVERY_HOURS) {
            Chip chip = addChip(binding.times, Schedule.describeSlot(startHour), () -> { });
            chip.setEnabled(Schedule.isDeliveryPossible(date, startHour, DateTime.now()));
            chip.setChecked(startHour == hour);
            chip.setOnCheckedChangeListener((view, isChecked) -> {
                if (isChecked) {
                    hour = startHour;
                } else if (hour == startHour) {
                    hour = NO_HOUR;
                }
            });
        }
    }

    private void setPayment(@Nullable String newPayment) {
        payment = newPayment;
        select(getBinding().payUpi, Orders.PAYMENT_UPI.equals(payment));
        select(getBinding().payCash, Orders.PAYMENT_CASH.equals(payment));
    }

    private void select(MaterialCardView card, boolean isSelected) {
        card.setChecked(isSelected);
        card.setStrokeColor(getColor(isSelected ? R.color.care_primary : R.color.care_outline_light));
        card.setStrokeWidth(getResources().getDimensionPixelSize(isSelected ? R.dimen.care_stroke_selected : R.dimen.care_stroke));
    }

    private void order() {
        String address = Inputs.text(getBinding().address);
        if (address.length() < 10) {
            Inputs.reject(getBinding().address, getString(R.string.error_address));
        } else if (hour == NO_HOUR) {
            showMessage(R.string.cart_time_missing);
        } else if (!Schedule.isDeliveryPossible(date, hour, DateTime.now())) {
            showMessage(R.string.cart_time_over);
            setDate(hasSlot(date) ? date : getFirstDate());
        } else if (payment == null) {
            showMessage(R.string.cart_payment_missing);
        } else if (cart.size() > Cart.MAX_MEDICINES) {
            showMessage(getString(R.string.cart_too_many, Cart.MAX_MEDICINES));
        } else {
            place(address);
        }
    }

    private void place(String address) {
        isOrdering = true;
        showProgress(R.string.cart_ordering, null, null);
        Orders.place(new ArrayList<>(cart), address, Schedule.formatDelivery(date, hour), payment)
            .addOnCompleteListener(this, task -> {
                isOrdering = false;
                hideProgress();
                if (!task.isSuccessful()) {
                    showMessage(R.string.cart_order_failed);
                    return;
                }
                Orders.Result result = task.getResult();
                if (result.orderId != null) {
                    startActivity(new Intent(this, OrderDetailActivity.class)
                        .putExtra(OrderDetailActivity.EXTRA_ORDER_ID, result.orderId)
                        .putExtra(OrderDetailActivity.EXTRA_IS_NEW, true));
                    finish();
                } else if (result.shortage != null) {
                    int units = result.shortage.getAvailableUnits();
                    showMessage(units > 0
                        ? getString(R.string.cart_shortage, result.shortage.getName(), units)
                        : getString(R.string.cart_sold_out, result.shortage.getName()));
                } else if (result.changedCart != null) {
                    showCart(result.changedCart);
                    showMessage(R.string.cart_price_changed);
                }
            });
    }
}
