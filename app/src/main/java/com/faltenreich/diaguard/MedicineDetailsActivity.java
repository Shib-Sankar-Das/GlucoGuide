// MedicineDetailsActivity.java
package com.faltenreich.diaguard;

import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.os.Parcelable;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;


public class MedicineDetailsActivity extends AppCompatActivity {

    private ImageView medicineImage;
    private TextView medicineName;
    private TextView medicineDescription;
    private TextView medicinePrice;
    private TextView medicineAvailability;
    private Button addToCartButton;
    private Button buyNowButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medicine_details);

        this.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);

        medicineImage = findViewById(R.id.medicine_image);
        medicineName = findViewById(R.id.medicine_name);
        medicineDescription = findViewById(R.id.medicine_description);
        medicinePrice = findViewById(R.id.medicine_price);
        medicineAvailability = findViewById(R.id.medicine_availability);
        addToCartButton = findViewById(R.id.add_to_cart_button);
        buyNowButton = findViewById(R.id.buy_now_button);

        // Assuming medicine is passed as a Parcelable extra
        Medicine medicine = getIntent().getParcelableExtra("medicine");

        if (medicine != null) {
            CatalogueImage.load(medicineImage, medicine.getImagePath(), R.drawable.medicine_1);

            medicineName.setText(medicine.getName());
            medicineDescription.setText(medicine.getDescription());
            medicinePrice.setText("Price: " + medicine.getPrice());
            medicineAvailability.setText("Available: " + medicine.getAvailableUnits());

            // Also enforced by the Firestore rules
            boolean isAvailable = medicine.getAvailableUnits() > 0;
            addToCartButton.setEnabled(isAvailable);
            buyNowButton.setEnabled(isAvailable);

            addToCartButton.setOnClickListener(v -> addToCart(medicine, () ->
                    Toast.makeText(this, medicine.getName() + " added to cart", Toast.LENGTH_SHORT).show()));
            buyNowButton.setOnClickListener(v -> addToCart(medicine, () ->
                    startActivity(new Intent(this, CartActivity.class))));
        }
    }

    private void addToCart(Medicine medicine, Runnable onSuccess) {
        DbQuery.userCollection("CART").document(medicine.getName()).set(medicine)
                .addOnSuccessListener(this, aVoid -> onSuccess.run())
                .addOnFailureListener(this, e ->
                        Toast.makeText(this, "Failed to add item to cart", Toast.LENGTH_SHORT).show());
    }
}
