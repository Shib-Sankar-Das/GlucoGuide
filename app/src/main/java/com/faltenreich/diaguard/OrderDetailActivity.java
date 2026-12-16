package com.faltenreich.diaguard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityOrderDetailBinding;
import com.faltenreich.diaguard.databinding.ItemOrderMedicineBinding;
import com.faltenreich.diaguard.shared.Helper;
import com.google.firebase.firestore.DocumentSnapshot;

import org.joda.time.LocalDate;

/** Progress and content of an order, which can be cancelled until it has been delivered. */
public class OrderDetailActivity extends CareActivity<ActivityOrderDetailBinding> {

    static final String EXTRA_ORDER_ID = "orderId";
    static final String EXTRA_IS_NEW = "isNew";

    private ListState state;
    private String orderId;
    private boolean isCancelling;

    @Override
    protected ActivityOrderDetailBinding createBinding(LayoutInflater inflater) {
        return ActivityOrderDetailBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        state = new ListState(getBinding().state, getBinding().content);
        orderId = getIntent().getStringExtra(EXTRA_ORDER_ID);
        if (orderId == null) {
            finish();
            return;
        }
        state.showLoading();
        // The order changes when it gets delivered
        whenVisible(() -> Orders.collection().document(orderId)
            .addSnapshotListener(this, (document, exception) -> showOrder(document)));
        if (savedInstanceState == null && getIntent().getBooleanExtra(EXTRA_IS_NEW, false)) {
            showMessage(R.string.order_done);
        }
    }

    private void showOrder(@Nullable DocumentSnapshot document) {
        if (isCancelling) {
            return;
        }
        if (document == null || (!document.exists() && document.getMetadata().isFromCache())) {
            state.showError(this::recreate);
            return;
        }
        Order order = Order.from(document);
        if (order == null) {
            state.showMessage(R.drawable.care_ic_receipt_long, R.string.order_missing, R.string.order_missing_text);
            return;
        }
        state.showContent();
        showProgress(order.isDelivered());
        showMedicines(order);
        showDetails(order);
        getBinding().cancelOrder.setVisibility(order.isDelivered() ? View.GONE : View.VISIBLE);
        getBinding().cancelOrder.setOnClickListener(view ->
            confirm(R.string.order_cancel, getString(R.string.order_cancel_text), R.string.order_cancel, () -> cancel(null, true)));
    }

    private void showProgress(boolean isDelivered) {
        ActivityOrderDetailBinding binding = getBinding();
        Tone.GOOD.applyTo(binding.placedIcon, R.drawable.care_ic_receipt_long);
        (isDelivered ? Tone.GOOD : Tone.INFO).applyTo(binding.wayIcon, R.drawable.care_ic_local_shipping);
        (isDelivered ? Tone.GOOD : Tone.NEUTRAL).applyTo(binding.deliveredIcon, R.drawable.care_ic_check_circle);
        binding.progress.setProgressCompat(isDelivered ? 100 : 50, true);
        binding.progress.setContentDescription(getString(isDelivered ? R.string.order_delivered : R.string.order_on_the_way));
    }

    private void showMedicines(Order order) {
        getBinding().items.removeAllViews();
        boolean isLast = order.getCartList().size() == 1;
        for (Medicine medicine : order.getCartList()) {
            ItemOrderMedicineBinding item = ItemOrderMedicineBinding.inflate(getLayoutInflater(), getBinding().items, true);
            CatalogueImage.load(item.image, medicine.getImagePath(), R.drawable.care_placeholder_medicine);
            item.name.setText(medicine.getName());
            item.price.setText(String.format("%s × %s", medicine.getQuantity(), Money.format(medicine.getPrice())));
            // The last medicine is cancelled together with the order
            item.cancel.setVisibility(order.isDelivered() || isLast ? View.GONE : View.VISIBLE);
            item.cancel.setContentDescription(getString(R.string.order_cancel_medicine, medicine.getName()));
            item.cancel.setOnClickListener(view -> confirm(
                R.string.order_cancel_medicine_title,
                getString(R.string.order_cancel_medicine_text, medicine.getName()),
                R.string.order_cancel_medicine_title,
                () -> cancel(medicine.getName(), false)
            ));
        }
    }

    private void showDetails(Order order) {
        ActivityOrderDetailBinding binding = getBinding();
        binding.info.removeAllViews();
        addInfo(binding.info, R.drawable.care_ic_payments, R.string.cart_total,
            Money.format(Medicine.getTotal(order.getCartList())) + " · " + getPayment(order.getPaymentMethod()), null);
        addInfo(binding.info, R.drawable.care_ic_local_shipping, R.string.cart_delivery,
            Schedule.describeDelivery(order.getDateTime(), Helper.getLocale(this)), null);
        addInfo(binding.info, R.drawable.care_ic_location_on, R.string.cart_address, order.getAddress(), null);
        if (order.getCreatedAt() != null) {
            addInfo(binding.info, R.drawable.care_ic_event, R.string.order_placed,
                Schedule.describeDate(LocalDate.fromDateFields(order.getCreatedAt()), Helper.getLocale(this)), null);
        }
        addInfo(binding.info, R.drawable.care_ic_badge, R.string.order_id, order.getOrderId(), null);
    }

    private String getPayment(@Nullable String payment) {
        if (Orders.PAYMENT_UPI.equals(payment)) {
            return getString(R.string.payment_upi);
        }
        return Orders.PAYMENT_CASH.equals(payment) ? getString(R.string.payment_cash) : String.valueOf(payment);
    }

    private void cancel(@Nullable String medicineName, boolean isWholeOrder) {
        isCancelling = isWholeOrder;
        showProgress(R.string.order_cancel_progress, null, null);
        Orders.cancel(orderId, medicineName).addOnCompleteListener(this, task -> {
            hideProgress();
            if (!task.isSuccessful()) {
                isCancelling = false;
                showMessage(R.string.order_cancel_failed);
            } else if (isWholeOrder) {
                finishWith(R.string.order_cancelled);
            } else {
                showMessage(getString(R.string.order_medicine_cancelled, medicineName));
            }
        });
    }
}
