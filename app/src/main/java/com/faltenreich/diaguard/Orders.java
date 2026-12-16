package com.faltenreich.diaguard;

import androidx.annotation.Nullable;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.Transaction;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Places and cancels orders. An order and the stock are always changed together in one transaction. The Firestore rules
 * verify this by means of the fields stockOrder, stockReturn and stockTime of a medicine.
 */
final class Orders {

    static final String PAYMENT_UPI = "UPI";
    static final String PAYMENT_CASH = "Cash on Delivery";

    /** Outcome of an attempt to order. Nothing has been ordered if there is no order id. */
    static final class Result {

        @Nullable final String orderId;
        /** Medicine which is not available in the wanted quantity */
        @Nullable final Medicine shortage;
        /** Cart with the current prices, if they have changed */
        @Nullable final List<Medicine> changedCart;

        private Result(@Nullable String orderId, @Nullable Medicine shortage, @Nullable List<Medicine> changedCart) {
            this.orderId = orderId;
            this.shortage = shortage;
            this.changedCart = changedCart;
        }
    }

    private Orders() {
    }

    static CollectionReference collection() {
        return DbQuery.userCollection("ORDERS");
    }

    static Task<Result> place(List<Medicine> cart, String address, String delivery, String paymentMethod) {
        DocumentReference order = collection().document();
        return DbQuery.firestore().runTransaction(transaction -> {
            List<Medicine> medicines = new ArrayList<>();
            boolean isPriceChanged = false;
            for (Medicine wanted : cart) {
                Medicine medicine = Medicine.from(transaction.get(Cart.catalogue(wanted.getName())));
                if (medicine == null || medicine.getAvailableUnits() < wanted.getQuantity()) {
                    wanted.setAvailableUnits(medicine != null ? medicine.getAvailableUnits() : 0);
                    return new Result(null, wanted, null);
                }
                medicine.setQuantity(wanted.getQuantity());
                isPriceChanged |= medicine.getPrice() != wanted.getPrice();
                medicines.add(medicine);
            }
            if (isPriceChanged) {
                for (Medicine medicine : medicines) {
                    transaction.set(Cart.collection().document(medicine.getName()), medicine);
                }
                return new Result(null, null, medicines);
            }
            for (Medicine medicine : medicines) {
                transaction.update(Cart.catalogue(medicine.getName()),
                    "availableUnits", medicine.getAvailableUnits() - medicine.getQuantity(),
                    "stockOrder", order.getId(),
                    "stockTime", FieldValue.serverTimestamp());
                transaction.delete(Cart.collection().document(medicine.getName()));
            }
            transaction.set(order, new Order(medicines, address, delivery, paymentMethod, order.getId()));
            return new Result(order.getId(), null, null);
        });
    }

    /** @param medicineName Cancels only this medicine, or the whole order if it is null or the last one */
    static Task<Void> cancel(String orderId, @Nullable String medicineName) {
        DocumentReference document = collection().document(orderId);
        return DbQuery.firestore().runTransaction(transaction -> {
            Order order = Order.from(transaction.get(document));
            if (order == null) {
                return null;
            }
            List<Medicine> remaining = new ArrayList<>();
            List<Medicine> cancelled = new ArrayList<>();
            for (Medicine medicine : order.getCartList()) {
                boolean isCancelled = medicineName == null || medicineName.equals(medicine.getName());
                (isCancelled ? cancelled : remaining).add(medicine);
            }
            boolean hasStock = order.getQuantities() != null;
            // A transaction has to read everything before it writes
            Map<DocumentReference, Long> stock = hasStock ? readStock(transaction, cancelled) : new LinkedHashMap<>();
            if (remaining.isEmpty()) {
                transaction.delete(document);
            } else if (hasStock) {
                transaction.update(document, "cartList", remaining, "quantities", Order.getQuantities(remaining));
            } else {
                transaction.update(document, "cartList", remaining);
            }
            for (Map.Entry<DocumentReference, Long> entry : stock.entrySet()) {
                transaction.update(entry.getKey(),
                    "availableUnits", entry.getValue(),
                    "stockOrder", "",
                    "stockReturn", orderId,
                    "stockTime", FieldValue.serverTimestamp());
            }
            return null;
        });
    }

    /** Returns the units that will be available after the medicines have been returned. */
    private static Map<DocumentReference, Long> readStock(Transaction transaction, List<Medicine> returned)
        throws com.google.firebase.firestore.FirebaseFirestoreException {
        Map<DocumentReference, Long> stock = new LinkedHashMap<>();
        for (Medicine medicine : returned) {
            DocumentReference reference = Cart.catalogue(medicine.getName());
            DocumentSnapshot document = transaction.get(reference);
            Long units = document.getLong("availableUnits");
            // Medicines can be taken out of the catalogue
            if (units != null) {
                stock.put(reference, units + medicine.getQuantity());
            }
        }
        return stock;
    }
}
