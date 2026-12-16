package com.faltenreich.diaguard;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityDoctorDetailsBinding;
import com.faltenreich.diaguard.feature.shortcut.Shortcut;

/** Contact of a doctor with shortcuts to get in touch. */
public class DoctorDetailsActivity extends CareActivity<ActivityDoctorDetailsBinding> {

    static final String EXTRA_EMAIL = "email";

    private final ActivityResultLauncher<Intent> editor = registerForActivityResult(
        new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                getIntent().putExtra(EXTRA_EMAIL, result.getData().getStringExtra(EXTRA_EMAIL));
                loadDoctor();
            }
        });

    private DoctorModle doctor;

    @Override
    protected ActivityDoctorDetailsBinding createBinding(LayoutInflater inflater) {
        return ActivityDoctorDetailsBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        DoctorModle loaded = DbQuery.findDoctor(getEmail());
        if (loaded != null) {
            showDoctor(loaded);
        } else {
            loadDoctor();
        }
    }

    private String getEmail() {
        return getIntent().getStringExtra(EXTRA_EMAIL);
    }

    private void loadDoctor() {
        DbQuery.loadDoctorsData(new MyCompleteListener() {
            @Override
            public void onSuccess() {
                onLoaded();
            }

            @Override
            public void onFailure() {
                onLoaded();
            }
        });
    }

    private void onLoaded() {
        if (isDestroyed()) {
            return;
        }
        DoctorModle loaded = DbQuery.findDoctor(getEmail());
        if (loaded != null) {
            showDoctor(loaded);
        } else {
            finishWith(R.string.doctor_missing);
        }
    }

    private void showDoctor(DoctorModle loaded) {
        doctor = loaded;
        ActivityDoctorDetailsBinding binding = getBinding();
        binding.avatar.setText(Initials.of(doctor.getDoctorName()));
        binding.name.setText(doctor.getDoctorName());
        boolean hasSpeciality = doctor.getDocSpeciality() != null && !doctor.getDocSpeciality().isEmpty();
        binding.speciality.setText(doctor.getDocSpeciality());
        binding.speciality.setVisibility(hasSpeciality ? View.VISIBLE : View.GONE);
        binding.call.setVisibility(TextUtils.isEmpty(doctor.getDocContact()) ? View.GONE : View.VISIBLE);
        binding.map.setVisibility(TextUtils.isEmpty(doctor.getDocAddress()) && TextUtils.isEmpty(doctor.getDocHospital()) ? View.GONE : View.VISIBLE);
        binding.call.setOnClickListener(view -> call());
        binding.mail.setOnClickListener(view -> mail());
        binding.map.setOnClickListener(view -> map());

        binding.info.removeAllViews();
        addInfo(binding.info, R.drawable.care_ic_local_hospital, R.string.doctor_hospital, doctor.getDocHospital(), null);
        addInfo(binding.info, R.drawable.care_ic_location_on, R.string.doctor_address, doctor.getDocAddress(), this::map);
        addInfo(binding.info, R.drawable.care_ic_call, R.string.doctor_phone, doctor.getDocContact(), this::call);
        addInfo(binding.info, R.drawable.care_ic_email, R.string.email, doctor.getDocEmail(), this::mail);

        binding.current.setOnCheckedChangeListener(null);
        binding.current.setChecked(doctor.isDocStatus());
        binding.current.setOnCheckedChangeListener((view, isChecked) -> setCurrent(isChecked));
        binding.report.setOnClickListener(view -> openDiary(Shortcut.OPEN_EXPORT));
    }

    private void call() {
        Links.call(this, doctor.getDocContact());
    }

    private void mail() {
        Links.mail(this, doctor.getDocEmail());
    }

    private void map() {
        Links.map(this, doctor.getDocHospital(), doctor.getDocAddress());
    }

    private void setCurrent(boolean isCurrent) {
        DoctorModle changed = doctor;
        changed.setDocStatus(isCurrent);
        DbQuery.updateDoctorStatus(changed.getDocEmail(), isCurrent).addOnFailureListener(this, exception -> {
            changed.setDocStatus(!isCurrent);
            showDoctor(changed);
            showMessage(R.string.error_save);
        });
    }

    @Override
    protected boolean onMenuItemClick(@NonNull MenuItem item) {
        if (doctor == null) {
            return true;
        }
        if (item.getItemId() == R.id.edit) {
            editor.launch(new Intent(this, EditDoctor.class).putExtra(EXTRA_EMAIL, doctor.getDocEmail()));
        } else {
            confirm(R.string.doctor_delete, getString(R.string.doctor_delete_text, doctor.getDoctorName()), R.string.delete, () ->
                store(DbQuery.deleteDoctor(doctor.getDocEmail()), R.string.doctor_deleting, R.string.error_save, () ->
                    finishWith(R.string.doctor_deleted)));
        }
        return true;
    }
}
