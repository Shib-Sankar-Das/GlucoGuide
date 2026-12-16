package com.faltenreich.diaguard;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityLabTestBinding;
import com.faltenreich.diaguard.databinding.ItemLabBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Labs which offer blood tests. */
public class LabTestActivity extends CareActivity<ActivityLabTestBinding> {

    private ItemAdapter<TestModle, ItemLabBinding> adapter;
    private ListState state;

    @Override
    protected ActivityLabTestBinding createBinding(LayoutInflater inflater) {
        return ActivityLabTestBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        ActivityLabTestBinding binding = getBinding();
        state = ListState.of(binding.state, binding.refresh, this::loadLabs);
        adapter = new ItemAdapter<>(ItemLabBinding::inflate, TestModle::getLabID, this::bind);
        binding.list.setAdapter(adapter);
        Inputs.onChange(binding.search, text -> showLabs());
        binding.appointments.setOnClickListener(view -> open(AppointmentActivity.class));
        if (DbQuery.g_testList.isEmpty()) {
            loadLabs();
        } else {
            // Already loaded while the app has been started
            showLabs();
        }
    }

    private void loadLabs() {
        state.showLoading();
        DbQuery.loadTestData(new MyCompleteListener() {
            @Override
            public void onSuccess() {
                if (!isDestroyed()) {
                    showLabs();
                }
            }

            @Override
            public void onFailure() {
                if (!isDestroyed()) {
                    state.showError(LabTestActivity.this::loadLabs);
                }
            }
        });
    }

    private void showLabs() {
        String query = Inputs.text(getBinding().search).toLowerCase(Locale.getDefault());
        List<TestModle> labs = new ArrayList<>();
        for (TestModle lab : DbQuery.g_testList) {
            String text = lab.getLabName() + "\n" + lab.getAddress();
            if (text.toLowerCase(Locale.getDefault()).contains(query)) {
                labs.add(lab);
            }
        }
        submit(getBinding().list, adapter, labs, query);
        if (labs.isEmpty()) {
            state.showMessage(R.drawable.care_ic_science, R.string.labs_empty, R.string.labs_empty_text);
        } else {
            state.showContent();
        }
    }

    private void bind(TestModle lab, ItemLabBinding item) {
        item.name.setText(lab.getLabName());
        item.address.setText(lab.getAddress());
        item.call.setOnClickListener(view -> Links.call(this, lab.getContact()));
        item.map.setOnClickListener(view -> Links.map(this, lab.getLabName(), lab.getAddress()));
        item.getRoot().setOnClickListener(view -> startActivity(new Intent(this, LabPackagesActivity.class)
            .putExtra(LabPackagesActivity.EXTRA_LAB_ID, lab.getLabID())
            .putExtra(LabPackagesActivity.EXTRA_LAB_NAME, lab.getLabName())));
    }
}
