package com.faltenreich.diaguard;

import android.os.Bundle;
import android.view.LayoutInflater;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityDoctorFormBinding;

public class AddDoctor extends CareActivity<ActivityDoctorFormBinding> {

    @Override
    protected ActivityDoctorFormBinding createBinding(LayoutInflater inflater) {
        return ActivityDoctorFormBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        DoctorForm form = new DoctorForm(getBinding());
        getBinding().submit.setOnClickListener(view -> {
            DoctorModle doctor = form.read(null);
            if (doctor != null) {
                store(DbQuery.createDoctor(doctor), R.string.doctor_saving, R.string.error_save, () ->
                    finishWith(R.string.doctor_added));
            }
        });
    }
}
