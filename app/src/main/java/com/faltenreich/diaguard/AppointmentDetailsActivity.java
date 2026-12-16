package com.faltenreich.diaguard;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class AppointmentDetailsActivity extends AppCompatActivity {

    private ImageView packageImageView;
    private TextView packageNameTextView, labNameTextView, packageDescriptionTextView, packagePrerequisitesTextView, packagePriceTextView, labAddressTextView, labPhoneTextView, dateTextView, timeTextView, appointmentIdTextView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_appointment_details);

        packageImageView = findViewById(R.id.package_image);
        packageNameTextView = findViewById(R.id.package_name);
        labNameTextView = findViewById(R.id.lab_name);
        packageDescriptionTextView = findViewById(R.id.package_description);
        packagePrerequisitesTextView = findViewById(R.id.package_prerequisites);
        packagePriceTextView = findViewById(R.id.package_price);
        labAddressTextView = findViewById(R.id.lab_address);
        labPhoneTextView = findViewById(R.id.lab_phone);
        dateTextView = findViewById(R.id.date_text);
        timeTextView = findViewById(R.id.time_text);
        appointmentIdTextView = findViewById(R.id.appointment_id);

        AppointmentModel appointmentModel = (AppointmentModel) getIntent().getSerializableExtra("APPOINTMENT_MODEL");
        if (appointmentModel != null) {
            packageNameTextView.setText(appointmentModel.getTestName());
            labNameTextView.setText(appointmentModel.getLabName());
            packageDescriptionTextView.setText(appointmentModel.getDescription());
            packagePrerequisitesTextView.setText(appointmentModel.getPrerequisites());
            packagePriceTextView.setText(String.valueOf(appointmentModel.getPrice()) + " Rs.");
            labAddressTextView.setText(appointmentModel.getLabAddress());
            labPhoneTextView.setText(appointmentModel.getLabPhoneNumber());
            dateTextView.setText(appointmentModel.getDate());
            timeTextView.setText(appointmentModel.getTime());
            appointmentIdTextView.setText(appointmentModel.getAppointmentId());

            CatalogueImage.load(packageImageView, appointmentModel.getTestImage(), R.drawable.lab);
        }

        findViewById(R.id.cancel_button).setOnClickListener(v -> showCancelDialog(appointmentModel));
    }

    private void showCancelDialog(AppointmentModel appointmentModel) {
        new AlertDialog.Builder(this)
                .setTitle("Cancel Appointment")
                .setMessage("Do you want to cancel the appointment?")
                .setPositiveButton("Yes", (dialog, which) -> removeAppointment(appointmentModel))
                .setNegativeButton("No", null)
                .show();
    }

    private void removeAppointment(AppointmentModel appointmentModel) {
        DbQuery.userCollection("Appointments").document(appointmentModel.getAppointmentId()).delete()
                .addOnSuccessListener(this, aVoid -> finish())
                .addOnFailureListener(this, e ->
                        Toast.makeText(this, "Failed to cancel appointment.", Toast.LENGTH_SHORT).show());
    }
}
