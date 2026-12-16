package com.faltenreich.diaguard;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Source;
import java.util.Calendar;
import java.util.Locale;
import java.util.UUID;

public class PackageDetailsActivity extends AppCompatActivity {

    private ImageView packageImageView;
    private TextView packageNameTextView, packagePriceTextView, packageDescriptionTextView, packagePrerequisitesTextView, dateTextView, timeTextView;
    private Button setDateButton, setTimeButton, setAppointmentButton;
    private String date, time;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_package_details);

        packageImageView = findViewById(R.id.package_image);
        packageNameTextView = findViewById(R.id.package_name);
        packagePriceTextView = findViewById(R.id.package_price);
        packageDescriptionTextView = findViewById(R.id.package_description);
        packagePrerequisitesTextView = findViewById(R.id.package_prerequisites);
        dateTextView = findViewById(R.id.date_text);
        timeTextView = findViewById(R.id.time_text);
        setDateButton = findViewById(R.id.set_date_button);
        setTimeButton = findViewById(R.id.set_time_button);
        setAppointmentButton = findViewById(R.id.set_appointment_button);

        PackageModel packageModel = (PackageModel) getIntent().getSerializableExtra("PACKAGE_MODEL");

        if (packageModel != null) {
            packageNameTextView.setText(packageModel.getPackageName());
            packagePriceTextView.setText(String.valueOf(packageModel.getPrice()) + " Rs.");
            packageDescriptionTextView.setText(packageModel.getDescription());
            packagePrerequisitesTextView.setText(packageModel.getPrerequisites());

            CatalogueImage.load(packageImageView, packageModel.getImage(), R.drawable.lab);
        }

        setDateButton.setOnClickListener(v -> showDatePicker());
        setTimeButton.setOnClickListener(v -> showTimePicker());
        setAppointmentButton.setOnClickListener(v -> setAppointment(packageModel));
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        DatePickerDialog datePickerDialog = new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            date = dayOfMonth + "/" + (month + 1) + "/" + year;
            dateTextView.setText(date);
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH));
        datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis());
        datePickerDialog.show();
    }

    private void showTimePicker() {
        Calendar calendar = Calendar.getInstance();
        TimePickerDialog timePickerDialog = new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            time = String.format(Locale.US, "%02d:%02d", hourOfDay, minute);
            timeTextView.setText(time);
        }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true);
        timePickerDialog.show();
    }

    private void setAppointment(PackageModel packageModel) {
        if (date == null || time == null) {
            Toast.makeText(this, "Please select both date and time", Toast.LENGTH_SHORT).show();
            return;
        }

        Calendar selectedDateTime = Calendar.getInstance();
        String[] dateParts = date.split("/");
        String[] timeParts = time.split(":");
        selectedDateTime.set(Calendar.DAY_OF_MONTH, Integer.parseInt(dateParts[0]));
        selectedDateTime.set(Calendar.MONTH, Integer.parseInt(dateParts[1]) - 1);
        selectedDateTime.set(Calendar.YEAR, Integer.parseInt(dateParts[2]));
        selectedDateTime.set(Calendar.HOUR_OF_DAY, Integer.parseInt(timeParts[0]));
        selectedDateTime.set(Calendar.MINUTE, Integer.parseInt(timeParts[1]));

        if (selectedDateTime.before(Calendar.getInstance())) {
            Toast.makeText(this, "Please select a future date and time", Toast.LENGTH_SHORT).show();
            return;
        }

        // The displayed price may be outdated, so the offer is read again before booking
        setAppointmentButton.setEnabled(false);
        DocumentReference lab = DbQuery.firestore().collection("LAB_TEST_DATA").document(getIntent().getStringExtra("LAB_ID"));
        Task<DocumentSnapshot> labRequest = lab.get(Source.SERVER);
        Task<DocumentSnapshot> offerRequest = lab.collection("LAB_INFO").document(packageModel.getPackageId()).get(Source.SERVER);
        Tasks.whenAllSuccess(labRequest, offerRequest)
                .addOnSuccessListener(this, results -> {
                    DocumentSnapshot labData = labRequest.getResult();
                    PackageModel offer = offerRequest.getResult().toObject(PackageModel.class);
                    if (!labData.exists() || offer == null) {
                        onAppointmentFailed("This package is no longer available");
                    } else if (offer.getPrice() != packageModel.getPrice()) {
                        packageModel.setPrice(offer.getPrice());
                        packagePriceTextView.setText(offer.getPrice() + " Rs.");
                        onAppointmentFailed("The price has changed. Please check it and try again.");
                    } else {
                        saveAppointment(labData, offer, packageModel.getPackageId());
                    }
                })
                .addOnFailureListener(this, e -> onAppointmentFailed("Failed to set the appointment. Please try again."));
    }

    private void saveAppointment(DocumentSnapshot lab, PackageModel offer, String packageId) {
        String appointmentId = UUID.randomUUID().toString();
        AppointmentModel appointmentModel = new AppointmentModel(
                lab.getString("NAME"),
                lab.getString("ADDRESS"),
                lab.getString("CONTACT"),
                offer.getPackageName(),
                offer.getImage(),
                offer.getDescription(),
                offer.getPrerequisites(),
                offer.getPrice(),
                date,
                time,
                appointmentId,
                lab.getId(),
                packageId
        );
        DbQuery.userCollection("Appointments").document(appointmentId).set(appointmentModel)
                .addOnSuccessListener(this, aVoid -> {
                    setAppointmentButton.setEnabled(true);
                    startActivity(new Intent(this, AppointmentActivity.class));
                })
                .addOnFailureListener(this, e -> onAppointmentFailed("Failed to set the appointment. Please try again."));
    }

    private void onAppointmentFailed(String message) {
        setAppointmentButton.setEnabled(true);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
