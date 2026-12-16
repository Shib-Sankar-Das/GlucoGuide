package com.faltenreich.diaguard;

import android.annotation.SuppressLint;

import androidx.annotation.Nullable;

import com.google.android.gms.tasks.Task;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.badge.BadgeUtils;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/** Cart of the signed-in user, which is stored online. */
final class Cart {

    // Also enforced by the Firestore rules
    static final int MAX_MEDICINES = 10;
    static final int MAX_QUANTITY = 10;

    private Cart() {
    }

    static CollectionReference collection() {
        return DbQuery.userCollection("CART");
    }

    static DocumentReference catalogue(String medicineName) {
        return DbQuery.firestore().collection("MEDICINES").document(medicineName);
    }

    static List<Medicine> read(QuerySnapshot documents) {
        List<Medicine> medicines = new ArrayList<>();
        for (DocumentSnapshot document : documents) {
            Medicine medicine = Medicine.from(document);
            if (medicine != null) {
                medicines.add(medicine);
            }
        }
        return medicines;
    }

    /** Adds packages to those that are already in the cart. The result is null if the medicine is sold out. */
    static Task<Medicine> add(String medicineName, int quantity) {
        return change(medicineName, previous -> previous + quantity);
    }

    static Task<Medicine> setQuantity(String medicineName, int quantity) {
        return change(medicineName, previous -> quantity);
    }

    static Task<Void> remove(String medicineName) {
        return collection().document(medicineName).delete();
    }

    /** Always stores the current price, since the Firestore rules compare it with the catalogue. */
    private static Task<Medicine> change(String medicineName, IntUnaryOperator quantity) {
        DocumentReference item = collection().document(medicineName);
        return DbQuery.firestore().runTransaction(transaction -> {
            Medicine medicine = Medicine.from(transaction.get(catalogue(medicineName)));
            Medicine previous = Medicine.from(transaction.get(item));
            if (medicine == null || medicine.getMaxQuantity() < 1) {
                return null;
            }
            int wanted = quantity.applyAsInt(previous != null ? previous.getQuantity() : 0);
            medicine.setQuantity(Math.max(1, Math.min(wanted, medicine.getMaxQuantity())));
            transaction.set(item, medicine);
            return medicine;
        });
    }

    /** Opens the cart from the toolbar and shows there how many packages are in it. */
    @SuppressLint("UnsafeOptInUsageError")
    static void attachTo(CareActivity<?> activity) {
        MaterialToolbar toolbar = activity.findViewById(R.id.toolbar);
        toolbar.setOnMenuItemClickListener(item -> {
            activity.open(CartActivity.class);
            return true;
        });
        BadgeDrawable badge = BadgeDrawable.create(activity);
        badge.setVisible(false);
        toolbar.post(() -> BadgeUtils.attachBadgeDrawable(badge, toolbar, R.id.cart));
        activity.whenVisible(() -> collection().addSnapshotListener(activity, (documents, exception) ->
            showCount(activity, badge, documents)));
    }

    private static void showCount(CareActivity<?> activity, BadgeDrawable badge, @Nullable QuerySnapshot documents) {
        if (documents == null) {
            return;
        }
        int count = 0;
        for (Medicine medicine : read(documents)) {
            count += medicine.getQuantity();
        }
        badge.setNumber(count);
        badge.setVisible(count > 0);
        badge.setContentDescriptionNumberless(activity.getString(R.string.cart_title));
        MaterialToolbar toolbar = activity.findViewById(R.id.toolbar);
        toolbar.getMenu().findItem(R.id.cart).setTitle(count > 0
            ? activity.getResources().getQuantityString(R.plurals.cart_count, count, count)
            : activity.getString(R.string.cart_title));
    }
}
