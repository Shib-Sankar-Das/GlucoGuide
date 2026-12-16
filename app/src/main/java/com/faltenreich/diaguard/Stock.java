package com.faltenreich.diaguard;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import com.faltenreich.diaguard.shared.Helper;
import com.google.android.gms.tasks.Task;

import org.joda.time.LocalDate;
import org.joda.time.format.DateTimeFormat;

/** Describes whether a medicine is available. */
final class Stock {

    private static final int FEW_UNITS = 10;
    private static final int MONTHS_OF_WARNING = 3;

    private Stock() {
    }

    static void show(TextView pill, Medicine medicine) {
        int units = medicine.getAvailableUnits();
        if (units <= 0) {
            Tone.NEUTRAL.applyTo(pill, pill.getContext().getString(R.string.stock_none));
        } else if (isExpired(medicine)) {
            Tone.BAD.applyTo(pill, pill.getContext().getString(R.string.stock_expired));
        } else if (units <= FEW_UNITS) {
            Tone.WARNING.applyTo(pill, pill.getContext().getString(R.string.stock_few, units));
        } else {
            Tone.GOOD.applyTo(pill, pill.getContext().getString(R.string.stock_available));
        }
    }

    static boolean isExpired(Medicine medicine) {
        return medicine.getExpiryDate() != null && getExpiryDate(medicine).isBefore(LocalDate.now());
    }

    private static LocalDate getExpiryDate(Medicine medicine) {
        return LocalDate.fromDateFields(medicine.getExpiryDate().toDate());
    }

    private static String formatExpiryDate(Context context, Medicine medicine) {
        return DateTimeFormat.forPattern("MMM yyyy").withLocale(Helper.getLocale(context)).print(getExpiryDate(medicine));
    }

    static void showExpiry(TextView pill, Medicine medicine) {
        if (medicine.getExpiryDate() == null) {
            pill.setVisibility(View.GONE);
            return;
        }
        LocalDate date = getExpiryDate(medicine);
        LocalDate today = LocalDate.now();
        String text = formatExpiryDate(pill.getContext(), medicine);
        if (date.isBefore(today)) {
            Tone.BAD.applyTo(pill, pill.getContext().getString(R.string.medicine_expired, text));
        } else {
            boolean isSoon = date.isBefore(today.plusMonths(MONTHS_OF_WARNING));
            (isSoon ? Tone.WARNING : Tone.NEUTRAL).applyTo(pill, pill.getContext().getString(R.string.medicine_expires, text));
        }
    }

    /** Asks before something is added to the cart that should not be used anymore. */
    static void confirmExpired(CareActivity<?> activity, Medicine medicine, Runnable onConfirm) {
        if (isExpired(medicine)) {
            activity.confirm(
                R.string.medicine_expired_title,
                activity.getString(R.string.medicine_expired_text, medicine.getName(), formatExpiryDate(activity, medicine)),
                R.string.medicine_expired_add,
                onConfirm);
        } else {
            onConfirm.run();
        }
    }

    /** Tells whether the medicine has been added to the cart. Returns true if so. */
    static boolean onAdded(CareActivity<?> activity, String medicineName, Task<Medicine> task) {
        if (!task.isSuccessful()) {
            activity.showMessage(DbQuery.describe(task.getException()));
            return false;
        }
        if (task.getResult() == null) {
            activity.showMessage(activity.getString(R.string.cart_sold_out, medicineName));
            return false;
        }
        activity.showMessage(
            activity.getString(R.string.cart_added, medicineName, task.getResult().getQuantity()),
            R.string.cart_title,
            () -> activity.open(CartActivity.class));
        return true;
    }
}
