package com.faltenreich.diaguard;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityOrderBinding;
import com.faltenreich.diaguard.databinding.ItemOrderBinding;
import com.faltenreich.diaguard.shared.Helper;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import org.joda.time.LocalDate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Orders of the pharmacy, newest first. */
public class OrderActivity extends CareActivity<ActivityOrderBinding> {

    private ItemAdapter<Order, ItemOrderBinding> adapter;
    private ListState state;

    @Override
    protected ActivityOrderBinding createBinding(LayoutInflater inflater) {
        return ActivityOrderBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        state = ListState.of(getBinding().state, getBinding().refresh, this::loadOrders);
        adapter = new ItemAdapter<>(ItemOrderBinding::inflate, Order::getOrderId, this::bind);
        getBinding().list.setAdapter(adapter);
        whenVisible(this::loadOrders);
    }

    private void loadOrders() {
        state.showLoading();
        Orders.collection().get()
            .addOnSuccessListener(this, this::showOrders)
            .addOnFailureListener(this, exception -> state.showError(this::loadOrders));
    }

    private void showOrders(QuerySnapshot result) {
        if (DbQuery.isUnavailable(result)) {
            state.showError(this::loadOrders);
            return;
        }
        List<Order> orders = new ArrayList<>();
        for (DocumentSnapshot document : result) {
            Order order = Order.from(document);
            if (order != null) {
                orders.add(order);
            }
        }
        // Orders of previous versions do not know when they have been placed
        orders.sort(Comparator.comparing(Order::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())));
        submit(getBinding().list, adapter, orders);
        if (orders.isEmpty()) {
            state.showMessage(R.drawable.care_ic_receipt_long, R.string.orders_empty, R.string.orders_empty_text,
                R.string.store_title, () -> open(StoreActivity.class));
        } else {
            state.showContent();
        }
    }

    private void bind(Order order, ItemOrderBinding item) {
        item.date.setText(order.getCreatedAt() != null
            ? Schedule.describeDate(LocalDate.fromDateFields(order.getCreatedAt()), Helper.getLocale(this))
            : getString(R.string.order_number, order.getOrderId()));
        if (order.isDelivered()) {
            Tone.GOOD.applyTo(item.status, getString(R.string.order_delivered));
        } else {
            Tone.INFO.applyTo(item.status, getString(R.string.order_on_the_way));
        }
        StringBuilder medicines = new StringBuilder();
        for (Medicine medicine : order.getCartList()) {
            medicines.append(medicines.length() > 0 ? ", " : "")
                .append(medicine.getName())
                .append(medicine.getQuantity() > 1 ? " × " + medicine.getQuantity() : "");
        }
        item.medicines.setText(medicines);
        item.delivery.setText(getString(R.string.order_delivery, Schedule.describeDelivery(order.getDateTime(), Helper.getLocale(this))));
        item.total.setText(Money.format(Medicine.getTotal(order.getCartList())));
        item.getRoot().setOnClickListener(view -> startActivity(new Intent(this, OrderDetailActivity.class)
            .putExtra(OrderDetailActivity.EXTRA_ORDER_ID, order.getOrderId())));
    }
}
