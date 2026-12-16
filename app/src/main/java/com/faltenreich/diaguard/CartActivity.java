package com.faltenreich.diaguard;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Source;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.List;

public class CartActivity extends AppCompatActivity implements CartAdapter.OnItemRemoveListener {

    // Also enforced by the Firestore rules
    private static final int MAX_ITEMS_PER_ORDER = 10;

    private final List<Medicine> cartList = new ArrayList<>();
    private CartAdapter cartAdapter;
    private TextView totalCost;
    private EditText addressInput;
    private EditText dateTimeInput;
    private RadioGroup paymentMethodGroup;
    private Button orderButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);

        RecyclerView cartRecyclerView = findViewById(R.id.cart_recycler_view);
        totalCost = findViewById(R.id.total_cost);
        addressInput = findViewById(R.id.address_input);
        dateTimeInput = findViewById(R.id.date_time_input);
        paymentMethodGroup = findViewById(R.id.payment_method_group);
        orderButton = findViewById(R.id.order_button);

        cartRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        cartAdapter = new CartAdapter(cartList);
        cartAdapter.setOnItemRemoveListener(this);
        cartRecyclerView.setAdapter(cartAdapter);

        loadCartItems();

        orderButton.setOnClickListener(v -> placeOrder());
    }

    private CollectionReference cart() {
        return DbQuery.userCollection("CART");
    }

    private void loadCartItems() {
        cart().get()
                .addOnSuccessListener(this, result -> showCart(result.toObjects(Medicine.class)))
                .addOnFailureListener(this, e -> showMessage("Failed to load cart items."));
    }

    private void showCart(List<Medicine> medicines) {
        cartList.clear();
        cartList.addAll(medicines);
        cartAdapter.notifyDataSetChanged();
        calculateTotalCost();
    }

    @Override
    public void onItemRemove(Medicine medicine) {
        cart().document(medicine.getName()).delete()
                .addOnSuccessListener(this, aVoid -> {
                    cartList.remove(medicine);
                    cartAdapter.notifyDataSetChanged();
                    calculateTotalCost();
                    showMessage("Item removed from cart");
                })
                .addOnFailureListener(this, e -> showMessage("Failed to remove item from cart"));
    }

    private void calculateTotalCost() {
        double total = 0;
        for (Medicine medicine : cartList) {
            total += medicine.getPrice();
        }
        totalCost.setText(String.format("%.2f Rs.", total));
    }

    private void placeOrder() {
        String address = addressInput.getText().toString().trim();
        String dateTime = dateTimeInput.getText().toString().trim();
        RadioButton paymentMethod = findViewById(paymentMethodGroup.getCheckedRadioButtonId());

        if (cartList.isEmpty()) {
            showMessage("Your cart is empty");
        } else if (cartList.size() > MAX_ITEMS_PER_ORDER) {
            showMessage("An order can contain up to " + MAX_ITEMS_PER_ORDER + " medicines");
        } else if (address.isEmpty()) {
            addressInput.setError("Enter Address");
            addressInput.requestFocus();
        } else if (dateTime.isEmpty()) {
            dateTimeInput.setError("Enter Date and Time");
            dateTimeInput.requestFocus();
        } else if (paymentMethod == null) {
            showMessage("Please select a payment method");
        } else {
            orderButton.setEnabled(false);
            checkCatalogue(address, dateTime, paymentMethod.getText().toString());
        }
    }

    /** The cart holds copies of the medicines, so price and availability are read from the catalogue again. */
    private void checkCatalogue(String address, String dateTime, String paymentMethod) {
        List<Task<DocumentSnapshot>> requests = new ArrayList<>();
        for (Medicine medicine : cartList) {
            requests.add(DbQuery.firestore().collection("MEDICINES").document(medicine.getName()).get(Source.SERVER));
        }
        Tasks.whenAllSuccess(requests)
                .addOnSuccessListener(this, documents -> {
                    List<Medicine> medicines = new ArrayList<>();
                    boolean isPriceChanged = false;
                    for (int i = 0; i < documents.size(); i++) {
                        DocumentSnapshot document = (DocumentSnapshot) documents.get(i);
                        Medicine medicine = document.toObject(Medicine.class);
                        if (medicine == null || medicine.getAvailableUnits() <= 0) {
                            orderButton.setEnabled(true);
                            showMessage(document.getId() + " is no longer available. Please remove it from your cart.");
                            return;
                        }
                        medicine.setName(document.getId());
                        isPriceChanged |= medicine.getPrice() != cartList.get(i).getPrice();
                        medicines.add(medicine);
                    }
                    if (isPriceChanged) {
                        orderButton.setEnabled(true);
                        showCart(medicines);
                        showMessage("Prices have changed. Please check your cart and order again.");
                    } else {
                        saveOrder(medicines, address, dateTime, paymentMethod);
                    }
                })
                .addOnFailureListener(this, e -> onOrderFailed());
    }

    private void saveOrder(List<Medicine> medicines, String address, String dateTime, String paymentMethod) {
        DocumentReference document = DbQuery.userCollection("ORDERS").document();
        WriteBatch batch = DbQuery.firestore().batch();
        batch.set(document, new Order(medicines, address, dateTime, paymentMethod, false, document.getId()));
        for (Medicine medicine : medicines) {
            batch.delete(cart().document(medicine.getName()));
        }
        batch.commit()
                .addOnSuccessListener(this, aVoid -> {
                    showMessage("Order placed successfully!");
                    orderButton.setEnabled(true);
                    showCart(new ArrayList<>());
                    addressInput.setText("");
                    dateTimeInput.setText("");
                    paymentMethodGroup.clearCheck();
                    startActivity(new Intent(this, OrderActivity.class));
                })
                .addOnFailureListener(this, e -> onOrderFailed());
    }

    private void onOrderFailed() {
        orderButton.setEnabled(true);
        showMessage("Failed to place order. Please try again.");
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
