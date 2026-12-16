package com.faltenreich.diaguard;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/** Shows one row for every ordered medicine. */
public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.OrderViewHolder> {

    static class Item {
        final Order order;
        final Medicine medicine;

        Item(Order order, Medicine medicine) {
            this.order = order;
            this.medicine = medicine;
        }
    }

    interface Listener {
        void onOpen(Item item);
        void onCancel(Item item);
    }

    private final List<Item> items;
    private final Listener listener;

    OrderAdapter(List<Item> items, Listener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public OrderViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.order_item, parent, false);
        return new OrderViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull OrderViewHolder holder, int position) {
        Item item = items.get(position);
        holder.medicineName.setText(item.medicine.getName());
        holder.medicinePrice.setText(String.valueOf(item.medicine.getPrice()));
        holder.deliveryDate.setText(item.order.getDateTime());
        holder.cancelButton.setVisibility(item.order.isDelivered() ? View.GONE : View.VISIBLE);
        holder.cancelButton.setOnClickListener(v -> listener.onCancel(item));
        holder.itemView.setOnClickListener(v -> listener.onOpen(item));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class OrderViewHolder extends RecyclerView.ViewHolder {
        final TextView medicineName;
        final TextView medicinePrice;
        final TextView deliveryDate;
        final Button cancelButton;

        OrderViewHolder(@NonNull View itemView) {
            super(itemView);
            medicineName = itemView.findViewById(R.id.medicine_name);
            medicinePrice = itemView.findViewById(R.id.medicine_price);
            deliveryDate = itemView.findViewById(R.id.delivery_date);
            cancelButton = itemView.findViewById(R.id.cancel_button);
        }
    }
}
