package com.faltenreich.diaguard;

import android.os.Bundle;
import android.util.Log;

import androidx.annotation.Nullable;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Exclude;
import com.google.firebase.firestore.IgnoreExtraProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Medicine of the catalogue. Copies of it are part of the cart and of orders, where they have a quantity.
 *
 * It must not implement Parcelable: Firestore stores every getter, and that interface has a hidden one on newer devices.
 * The Firestore rules reject unknown fields.
 */
@IgnoreExtraProperties
public class Medicine {

    private static final String TAG = Medicine.class.getSimpleName();

    private String name;
    private String description;
    private int availableUnits;
    private double price;
    private Timestamp manufacturingDate;
    private Timestamp expiryDate;
    private List<String> usedDrugs;
    private String imagePath;
    private int quantity = 1;

    /** Required by Firestore */
    public Medicine() {
    }

    /** Returns null if the medicine does not exist or cannot be read. */
    @Nullable
    static Medicine from(DocumentSnapshot document) {
        Medicine medicine;
        try {
            medicine = document.toObject(Medicine.class);
        } catch (RuntimeException exception) {
            Log.e(TAG, "Invalid medicine: " + document.getId(), exception);
            return null;
        }
        if (medicine == null) {
            return null;
        }
        // The name is the key of the cart and checked against the document id by the Firestore rules
        medicine.name = document.getId();
        if (medicine.imagePath == null && document.get("ImagePath") instanceof String) {
            // Spelling of some entries in the catalogue
            medicine.imagePath = document.getString("ImagePath");
        }
        return medicine;
    }

    /** Restores a medicine that has been passed to another screen. */
    @Nullable
    static Medicine from(@Nullable Bundle bundle) {
        if (bundle == null || bundle.getString("name") == null) {
            return null;
        }
        Medicine medicine = new Medicine();
        medicine.name = bundle.getString("name");
        medicine.description = bundle.getString("description");
        medicine.availableUnits = bundle.getInt("availableUnits");
        medicine.price = bundle.getDouble("price");
        medicine.manufacturingDate = bundle.getParcelable("manufacturingDate");
        medicine.expiryDate = bundle.getParcelable("expiryDate");
        medicine.usedDrugs = bundle.getStringArrayList("usedDrugs");
        medicine.imagePath = bundle.getString("imagePath");
        medicine.quantity = bundle.getInt("quantity", 1);
        return medicine;
    }

    Bundle toBundle() {
        Bundle bundle = new Bundle();
        bundle.putString("name", name);
        bundle.putString("description", description);
        bundle.putInt("availableUnits", availableUnits);
        bundle.putDouble("price", price);
        bundle.putParcelable("manufacturingDate", manufacturingDate);
        bundle.putParcelable("expiryDate", expiryDate);
        bundle.putStringArrayList("usedDrugs", usedDrugs != null ? new ArrayList<>(usedDrugs) : null);
        bundle.putString("imagePath", imagePath);
        bundle.putInt("quantity", quantity);
        return bundle;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getAvailableUnits() {
        return availableUnits;
    }

    public void setAvailableUnits(int availableUnits) {
        this.availableUnits = availableUnits;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public Timestamp getManufacturingDate() {
        return manufacturingDate;
    }

    public void setManufacturingDate(Timestamp manufacturingDate) {
        this.manufacturingDate = manufacturingDate;
    }

    public Timestamp getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(Timestamp expiryDate) {
        this.expiryDate = expiryDate;
    }

    public List<String> getUsedDrugs() {
        return usedDrugs;
    }

    public void setUsedDrugs(List<String> usedDrugs) {
        this.usedDrugs = usedDrugs;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    /** Packages in the cart or order. Always one for the catalogue and for orders of previous versions. */
    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    /** Most packages that can be ordered at once. */
    @Exclude
    int getMaxQuantity() {
        return Math.min(Cart.MAX_QUANTITY, availableUnits);
    }

    @Exclude
    double getTotal() {
        return price * quantity;
    }

    @Exclude
    static double getTotal(List<Medicine> medicines) {
        double total = 0;
        for (Medicine medicine : medicines) {
            total += medicine.getTotal();
        }
        return total;
    }
}
