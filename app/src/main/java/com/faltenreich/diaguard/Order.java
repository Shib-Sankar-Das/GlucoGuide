package com.faltenreich.diaguard;

import android.util.Log;

import androidx.annotation.Nullable;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Order {

    private static final String TAG = Order.class.getSimpleName();

    private List<Medicine> cartList;
    private Map<String, Integer> quantities;
    private String address;
    private String dateTime;
    private String paymentMethod;
    private boolean isDelivered;
    private String orderId;
    private Date createdAt;

    /** Required by Firestore */
    public Order() {
    }

    public Order(List<Medicine> cartList, String address, String dateTime, String paymentMethod, String orderId) {
        this.cartList = cartList;
        this.quantities = getQuantities(cartList);
        this.address = address;
        this.dateTime = dateTime;
        this.paymentMethod = paymentMethod;
        this.orderId = orderId;
    }

    /** Returns null if the order does not exist or cannot be read. */
    @Nullable
    static Order from(DocumentSnapshot document) {
        try {
            Order order = document.toObject(Order.class);
            if (order == null || order.cartList == null || order.cartList.isEmpty()) {
                return null;
            }
            order.orderId = document.getId();
            return order;
        } catch (RuntimeException exception) {
            Log.e(TAG, "Invalid order: " + document.getId(), exception);
            return null;
        }
    }

    static Map<String, Integer> getQuantities(List<Medicine> medicines) {
        Map<String, Integer> quantities = new HashMap<>();
        for (Medicine medicine : medicines) {
            quantities.put(medicine.getName(), medicine.getQuantity());
        }
        return quantities;
    }

    public List<Medicine> getCartList() {
        return cartList;
    }

    public void setCartList(List<Medicine> cartList) {
        this.cartList = cartList;
    }

    /**
     * Quantities by the name of the medicine. The same as in the list, but the Firestore rules can only look up names
     * in a map. Missing in orders of previous versions, which did not change the stock.
     */
    public Map<String, Integer> getQuantities() {
        return quantities;
    }

    public void setQuantities(Map<String, Integer> quantities) {
        this.quantities = quantities;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getDateTime() {
        return dateTime;
    }

    public void setDateTime(String dateTime) {
        this.dateTime = dateTime;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public boolean isDelivered() {
        return isDelivered;
    }

    public void setDelivered(boolean delivered) {
        isDelivered = delivered;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    /** Set by the server. Missing in orders of previous versions. */
    @ServerTimestamp
    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }
}
