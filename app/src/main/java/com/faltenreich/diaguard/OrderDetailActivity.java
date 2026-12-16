package com.faltenreich.diaguard;

import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class OrderDetailActivity extends AppCompatActivity {

    private View cancelButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_detail);

        this.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);

        cancelButton = findViewById(R.id.cancel_button);
        cancelButton.setVisibility(View.GONE);

        String orderId = getIntent().getStringExtra("orderId");
        if (orderId != null) {
            loadOrderDetails(orderId, getIntent().getStringExtra("medicineName"));
        } else {
            close("Order ID is missing.");
        }
    }

    private void loadOrderDetails(String orderId, String medicineName) {
        DbQuery.userCollection("ORDERS").document(orderId).get()
                .addOnSuccessListener(this, document -> {
                    Order order = document.toObject(Order.class);
                    if (order != null && order.getCartList() != null) {
                        order.setOrderId(orderId);
                        for (Medicine medicine : order.getCartList()) {
                            if (medicine.getName().equals(medicineName)) {
                                show(order, medicine);
                                return;
                            }
                        }
                    }
                    close("Order not found.");
                })
                .addOnFailureListener(this, e -> close("Failed to load order details."));
    }

    private void show(Order order, Medicine medicine) {
        CatalogueImage.load(findViewById(R.id.medicine_image), medicine.getImagePath(), R.drawable.medicine_1);
        setText(R.id.medicine_name, medicine.getName());
        setText(R.id.medicine_description, medicine.getDescription());
        setText(R.id.medicine_price, String.valueOf(medicine.getPrice()));
        setText(R.id.address, order.getAddress());
        setText(R.id.date_time, order.getDateTime());
        setText(R.id.payment_method, order.getPaymentMethod());
        setText(R.id.order_id, order.getOrderId());
        cancelButton.setVisibility(order.isDelivered() ? View.GONE : View.VISIBLE);
        cancelButton.setOnClickListener(v -> cancel(order, medicine));
    }

    private void setText(int viewId, String text) {
        ((TextView) findViewById(viewId)).setText(text);
    }

    /** Cancels the medicine on this screen. Others from the same order are kept. */
    private void cancel(Order order, Medicine medicine) {
        DbQuery.cancelOrderItem(order, medicine.getName(), new MyCompleteListener() {
            @Override
            void onSuccess() {
                close("Order cancelled successfully.");
            }

            @Override
            void onFailure() {
                Toast.makeText(OrderDetailActivity.this, "Failed to cancel order.", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void close(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        finish();
    }
}
