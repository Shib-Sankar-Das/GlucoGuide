package com.faltenreich.diaguard;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class OrderActivity extends AppCompatActivity implements OrderAdapter.Listener {

    private final List<OrderAdapter.Item> items = new ArrayList<>();
    private final OrderAdapter orderAdapter = new OrderAdapter(items, this);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order);

        RecyclerView orderRecyclerView = findViewById(R.id.order_recycler_view);
        orderRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        orderRecyclerView.setAdapter(orderAdapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadOrders();
    }

    private void loadOrders() {
        DbQuery.userCollection("ORDERS").get()
                .addOnSuccessListener(this, result -> {
                    items.clear();
                    for (DocumentSnapshot document : result) {
                        Order order = document.toObject(Order.class);
                        if (order == null || order.getCartList() == null) {
                            continue;
                        }
                        order.setOrderId(document.getId());
                        for (Medicine medicine : order.getCartList()) {
                            items.add(new OrderAdapter.Item(order, medicine));
                        }
                    }
                    orderAdapter.notifyDataSetChanged();
                    if (items.isEmpty()) {
                        Toast.makeText(this, "No orders found.", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(this, e ->
                        Toast.makeText(this, "Failed to load orders.", Toast.LENGTH_SHORT).show());
    }

    @Override
    public void onOpen(OrderAdapter.Item item) {
        Intent intent = new Intent(this, OrderDetailActivity.class);
        intent.putExtra("medicineName", item.medicine.getName());
        intent.putExtra("orderId", item.order.getOrderId());
        startActivity(intent);
    }

    @Override
    public void onCancel(OrderAdapter.Item item) {
        DbQuery.cancelOrderItem(item.order, item.medicine.getName(), new MyCompleteListener() {
            @Override
            void onSuccess() {
                loadOrders();
            }

            @Override
            void onFailure() {
                Toast.makeText(OrderActivity.this, "Failed to cancel order.", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
