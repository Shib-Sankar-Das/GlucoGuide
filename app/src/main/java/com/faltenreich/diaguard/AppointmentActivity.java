package com.faltenreich.diaguard;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityAppointmentBinding;
import com.faltenreich.diaguard.databinding.ItemAppointmentBinding;
import com.faltenreich.diaguard.shared.Helper;
import com.google.firebase.firestore.QuerySnapshot;

import org.joda.time.DateTime;
import org.joda.time.format.DateTimeFormat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Booked lab tests, separated into upcoming and past ones. */
public class AppointmentActivity extends CareActivity<ActivityAppointmentBinding> {

    private final List<AppointmentModel> appointments = new ArrayList<>();
    private ItemAdapter<AppointmentModel, ItemAppointmentBinding> adapter;
    private ListState state;

    @Override
    protected ActivityAppointmentBinding createBinding(LayoutInflater inflater) {
        return ActivityAppointmentBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        ActivityAppointmentBinding binding = getBinding();
        state = ListState.of(binding.state, binding.refresh, this::loadAppointments);
        adapter = new ItemAdapter<>(ItemAppointmentBinding::inflate, AppointmentModel::getAppointmentId, this::bind);
        binding.list.setAdapter(adapter);
        binding.period.addOnButtonCheckedListener((group, id, isChecked) -> {
            if (isChecked) {
                showAppointments();
            }
        });
        whenVisible(this::loadAppointments);
    }

    private void loadAppointments() {
        state.showLoading();
        DbQuery.userCollection("Appointments").get()
            .addOnSuccessListener(this, this::onLoaded)
            .addOnFailureListener(this, exception -> state.showError(this::loadAppointments));
    }

    private void onLoaded(QuerySnapshot result) {
        if (DbQuery.isUnavailable(result)) {
            getBinding().bottomBar.setVisibility(View.GONE);
            state.showError(this::loadAppointments);
            return;
        }
        appointments.clear();
        appointments.addAll(AppointmentModel.read(result));
        showAppointments();
    }

    private void showAppointments() {
        ActivityAppointmentBinding binding = getBinding();
        boolean isPast = binding.period.getCheckedButtonId() == R.id.past;
        List<AppointmentModel> matches = new ArrayList<>();
        int total = 0;
        for (AppointmentModel appointment : appointments) {
            DateTime date = Schedule.parse(appointment);
            // An appointment without a readable date must not get lost
            boolean isOver = date != null && date.isBeforeNow();
            if (isOver == isPast) {
                matches.add(appointment);
                total += appointment.getPrice();
            }
        }
        Comparator<DateTime> order = isPast ? Comparator.reverseOrder() : Comparator.naturalOrder();
        matches.sort(Comparator.comparing(Schedule::parse, Comparator.nullsLast(order)));
        submit(binding.list, adapter, matches, isPast);
        binding.total.setText(Money.format(total));
        binding.bottomBar.setVisibility(matches.isEmpty() ? View.GONE : View.VISIBLE);
        if (!matches.isEmpty()) {
            state.showContent();
        } else if (isPast) {
            state.showMessage(R.drawable.care_ic_event_available, R.string.appointments_past_empty, R.string.appointments_past_empty_text);
        } else {
            state.showMessage(R.drawable.care_ic_event, R.string.appointments_empty, R.string.appointments_empty_text,
                R.string.labs_title, () -> {
                    startActivity(new Intent(this, LabTestActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
                    finish();
                });
        }
    }

    private void bind(AppointmentModel appointment, ItemAppointmentBinding item) {
        DateTime date = Schedule.parse(appointment);
        boolean isOver = date != null && date.isBeforeNow();
        item.day.setText(date != null ? String.valueOf(date.getDayOfMonth()) : getString(R.string.placeholder));
        item.month.setText(date != null ? DateTimeFormat.forPattern("MMM").withLocale(Helper.getLocale(this)).print(date) : "");
        item.name.setText(appointment.getTestName());
        item.lab.setText(appointment.getLabName());
        item.time.setText(date != null ? Helper.getTimeFormat().print(date) : appointment.getDate());
        item.price.setText(Money.format(appointment.getPrice()));
        item.cancel.setVisibility(isOver ? View.GONE : View.VISIBLE);
        item.cancel.setContentDescription(getString(R.string.appointment_cancel_named, appointment.getTestName()));
        item.cancel.setOnClickListener(view -> cancel(this, appointment, () -> {
            appointments.remove(appointment);
            showAppointments();
            showMessage(R.string.appointment_cancelled);
        }));
        item.getRoot().setOnClickListener(view -> startActivity(new Intent(this, AppointmentDetailsActivity.class)
            .putExtra(AppointmentDetailsActivity.EXTRA_APPOINTMENT, appointment)));
    }

    static void cancel(CareActivity<?> activity, AppointmentModel appointment, Runnable onCancelled) {
        activity.confirm(
            R.string.appointment_cancel,
            activity.getString(R.string.appointment_cancel_text, appointment.getTestName()),
            R.string.appointment_cancel,
            () -> activity.store(
                DbQuery.userCollection("Appointments").document(appointment.getAppointmentId()).delete(),
                R.string.appointment_cancel_progress,
                R.string.appointment_cancel_failed,
                onCancelled
            )
        );
    }
}
