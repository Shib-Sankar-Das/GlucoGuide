package com.faltenreich.diaguard;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class AppointmentActivity extends AppCompatActivity {

    private RecyclerView appointmentRecyclerView;
    private List<AppointmentModel> appointmentList;
    private AppointmentAdapter appointmentAdapter;
    private TextView totalCostTextView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_appointment);

        totalCostTextView = findViewById(R.id.total_cost);
        appointmentRecyclerView = findViewById(R.id.appointment_recycler_view);
        appointmentRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        appointmentList = new ArrayList<>();
        appointmentAdapter = new AppointmentAdapter(appointmentList);
        appointmentRecyclerView.setAdapter(appointmentAdapter);

        appointmentAdapter.setOnItemClickListener(new AppointmentAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(AppointmentModel appointmentModel) {
                Intent intent = new Intent(AppointmentActivity.this, AppointmentDetailsActivity.class);
                intent.putExtra("APPOINTMENT_MODEL", appointmentModel);
                startActivity(intent);
            }

            @Override
            public void onCancelClick(AppointmentModel appointmentModel) {
                showCancelDialog(appointmentModel);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        fetchAppointments();
    }

    private void fetchAppointments() {
        DbQuery.userCollection("Appointments").get()
                .addOnSuccessListener(this, result -> {
                    appointmentList.clear();
                    appointmentList.addAll(result.toObjects(AppointmentModel.class));
                    appointmentAdapter.notifyDataSetChanged();
                    updateTotalCost();
                })
                .addOnFailureListener(this, e ->
                        Toast.makeText(this, "Failed to load appointments.", Toast.LENGTH_SHORT).show());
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
                .addOnSuccessListener(this, aVoid -> {
                    appointmentList.remove(appointmentModel);
                    appointmentAdapter.notifyDataSetChanged();
                    updateTotalCost();
                })
                .addOnFailureListener(this, e ->
                        Toast.makeText(this, "Failed to cancel appointment.", Toast.LENGTH_SHORT).show());
    }

    private void updateTotalCost() {
        int totalCost = 0;
        for (AppointmentModel appointment : appointmentList) {
            totalCost += appointment.getPrice();
        }
        totalCostTextView.setText("Total Cost: " + totalCost + " Rs.");
    }
}
