package com.faltenreich.diaguard;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityDoctorFormBinding;

/** Returns the address of the doctor, since it identifies the doctor and can be changed here. */
public class EditDoctor extends CareActivity<ActivityDoctorFormBinding> {

    @Override
    protected ActivityDoctorFormBinding createBinding(LayoutInflater inflater) {
        return ActivityDoctorFormBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        String email = getIntent().getStringExtra(DoctorDetailsActivity.EXTRA_EMAIL);
        DoctorModle original = DbQuery.findDoctor(email);
        if (original == null) {
            // The list gets lost when the system stops the app, so it has to be loaded by the previous screen
            finish();
            return;
        }
        DoctorForm form = new DoctorForm(getBinding());
        if (savedInstanceState == null) {
            form.show(original);
        }
        getBinding().submit.setOnClickListener(view -> {
            DoctorModle doctor = form.read(email);
            if (doctor != null) {
                store(DbQuery.updateDoctor(email, doctor), R.string.doctor_saving, R.string.error_save, () -> {
                    setResult(RESULT_OK, new Intent().putExtra(DoctorDetailsActivity.EXTRA_EMAIL, doctor.getDocEmail()));
                    finishWith(R.string.doctor_saved);
                });
            }
        });
    }
}
