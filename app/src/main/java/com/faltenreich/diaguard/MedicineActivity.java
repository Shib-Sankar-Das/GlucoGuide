package com.faltenreich.diaguard;

import android.os.Bundle;
import android.view.LayoutInflater;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityMedicineBinding;

/** Overview of labs, pharmacy, doctors and articles. */
public class MedicineActivity extends CareActivity<ActivityMedicineBinding> {

    @Override
    protected ActivityMedicineBinding createBinding(LayoutInflater inflater) {
        return ActivityMedicineBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        ActivityMedicineBinding binding = getBinding();
        binding.labs.setOnClickListener(view -> open(LabTestActivity.class));
        binding.store.setOnClickListener(view -> open(StoreActivity.class));
        binding.doctors.setOnClickListener(view -> open(FindDoctorActivity.class));
        binding.articles.setOnClickListener(view -> open(ArticleActivity.class));
        binding.orders.setOnClickListener(view -> open(OrderActivity.class));
        binding.appointments.setOnClickListener(view -> open(AppointmentActivity.class));
    }
}
