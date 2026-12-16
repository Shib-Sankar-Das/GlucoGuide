package com.faltenreich.diaguard;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityFindDoctorBinding;
import com.faltenreich.diaguard.databinding.ItemDoctorBinding;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Contacts of the own doctors. */
public class FindDoctorActivity extends CareActivity<ActivityFindDoctorBinding> {

    private ItemAdapter<DoctorModle, ItemDoctorBinding> adapter;
    private ListState state;

    @Override
    protected ActivityFindDoctorBinding createBinding(LayoutInflater inflater) {
        return ActivityFindDoctorBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        ActivityFindDoctorBinding binding = getBinding();
        state = ListState.of(binding.state, binding.refresh, this::loadDoctors);
        adapter = new ItemAdapter<>(ItemDoctorBinding::inflate, DoctorModle::getDocEmail, this::bind);
        binding.list.setAdapter(adapter);
        Inputs.onChange(binding.search, text -> showDoctors());
        binding.add.setOnClickListener(view -> open(AddDoctor.class));
        whenVisible(this::loadDoctors);
    }

    private void loadDoctors() {
        state.showLoading();
        DbQuery.loadDoctorsData(new MyCompleteListener() {
            @Override
            public void onSuccess() {
                if (!isDestroyed()) {
                    showDoctors();
                }
            }

            @Override
            public void onFailure() {
                if (!isDestroyed()) {
                    state.showError(FindDoctorActivity.this::loadDoctors);
                }
            }
        });
    }

    private void showDoctors() {
        String query = Inputs.text(getBinding().search).toLowerCase(Locale.getDefault());
        List<DoctorModle> doctors = new ArrayList<>();
        for (DoctorModle doctor : DbQuery.g_doctorList) {
            String text = doctor.getDoctorName() + "\n" + doctor.getDocSpeciality() + "\n" + doctor.getDocHospital();
            if (text.toLowerCase(Locale.getDefault()).contains(query)) {
                doctors.add(doctor);
            }
        }
        // Current doctors first
        doctors.sort(Comparator.comparing(DoctorModle::isDocStatus).reversed()
            .thenComparing(doctor -> String.valueOf(doctor.getDoctorName()), String.CASE_INSENSITIVE_ORDER));
        submit(getBinding().list, adapter, doctors, query);
        if (!doctors.isEmpty()) {
            state.showContent();
        } else if (query.isEmpty()) {
            state.showMessage(R.drawable.care_ic_medical_services, R.string.doctors_empty, R.string.doctors_empty_text);
        } else {
            state.showMessage(R.drawable.care_ic_search, R.string.doctors_not_found, R.string.doctors_not_found_text);
        }
    }

    private void bind(DoctorModle doctor, ItemDoctorBinding item) {
        item.avatar.setText(Initials.of(doctor.getDoctorName()));
        item.name.setText(doctor.getDoctorName());
        show(item.speciality, doctor.getDocSpeciality());
        show(item.hospital, doctor.getDocHospital());
        item.current.setVisibility(View.GONE);
        if (doctor.isDocStatus()) {
            Tone.GOOD.applyTo(item.current, getString(R.string.doctor_current));
        }
        item.call.setVisibility(TextUtils.isEmpty(doctor.getDocContact()) ? View.GONE : View.VISIBLE);
        item.call.setContentDescription(getString(R.string.call_named, doctor.getDoctorName()));
        item.call.setOnClickListener(view -> Links.call(this, doctor.getDocContact()));
        item.getRoot().setOnClickListener(view -> startActivity(new Intent(this, DoctorDetailsActivity.class)
            .putExtra(DoctorDetailsActivity.EXTRA_EMAIL, doctor.getDocEmail())));
    }

    private static void show(android.widget.TextView view, @Nullable String text) {
        view.setText(text);
        view.setVisibility(text != null && !text.trim().isEmpty() ? View.VISIBLE : View.GONE);
    }
}
