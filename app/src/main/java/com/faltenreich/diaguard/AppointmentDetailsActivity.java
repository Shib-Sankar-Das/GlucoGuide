package com.faltenreich.diaguard;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityAppointmentDetailsBinding;
import com.faltenreich.diaguard.shared.Helper;

import org.joda.time.DateTime;

/** Everything needed to get to an appointment, which can also be cancelled. */
public class AppointmentDetailsActivity extends CareActivity<ActivityAppointmentDetailsBinding> {

    static final String EXTRA_APPOINTMENT = "APPOINTMENT_MODEL";
    static final String EXTRA_IS_NEW = "isNew";

    @Override
    protected ActivityAppointmentDetailsBinding createBinding(LayoutInflater inflater) {
        return ActivityAppointmentDetailsBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        AppointmentModel appointment = (AppointmentModel) getIntent().getSerializableExtra(EXTRA_APPOINTMENT);
        if (appointment == null) {
            finish();
            return;
        }
        ActivityAppointmentDetailsBinding binding = getBinding();
        DateTime date = Schedule.parse(appointment);
        binding.name.setText(appointment.getTestName());
        binding.lab.setText(appointment.getLabName());
        binding.date.setText(date != null
            ? Schedule.describeDate(date.toLocalDate(), Helper.getLocale(this)) + ", " + Helper.getTimeFormat().print(date)
            : appointment.getDate() + " " + appointment.getTime());
        showCountdown(date);

        binding.call.setOnClickListener(view -> Links.call(this, appointment.getLabPhoneNumber()));
        binding.map.setOnClickListener(view -> Links.map(this, appointment.getLabName(), appointment.getLabAddress()));
        binding.calendar.setVisibility(date != null ? View.VISIBLE : View.GONE);
        binding.calendar.setOnClickListener(view ->
            Links.calendar(this, appointment.getTestName(), appointment.getLabName() + ", " + appointment.getLabAddress(), date));

        binding.description.setText(appointment.getDescription());
        boolean hasPrerequisites = appointment.getPrerequisites() != null && !appointment.getPrerequisites().trim().isEmpty();
        binding.prerequisitesCard.setVisibility(hasPrerequisites ? View.VISIBLE : View.GONE);
        binding.prerequisites.setText(appointment.getPrerequisites());
        addInfo(binding.info, R.drawable.care_ic_payments, R.string.appointment_price, Money.format(appointment.getPrice()), null);
        addInfo(binding.info, R.drawable.care_ic_location_on, R.string.doctor_address, appointment.getLabAddress(),
            () -> Links.map(this, appointment.getLabName(), appointment.getLabAddress()));
        addInfo(binding.info, R.drawable.care_ic_call, R.string.doctor_phone, appointment.getLabPhoneNumber(),
            () -> Links.call(this, appointment.getLabPhoneNumber()));
        addInfo(binding.info, R.drawable.care_ic_badge, R.string.appointment_id, appointment.getAppointmentId(), null);

        binding.cancel.setVisibility(date != null && date.isBeforeNow() ? View.GONE : View.VISIBLE);
        binding.cancel.setOnClickListener(view ->
            AppointmentActivity.cancel(this, appointment, () -> finishWith(R.string.appointment_cancelled)));
        if (savedInstanceState == null && getIntent().getBooleanExtra(EXTRA_IS_NEW, false)) {
            showMessage(R.string.booking_done);
        }
    }

    private void showCountdown(@Nullable DateTime date) {
        ActivityAppointmentDetailsBinding binding = getBinding();
        if (date == null) {
            binding.countdown.setVisibility(View.GONE);
            return;
        }
        int days = Schedule.daysUntil(date, DateTime.now());
        if (date.isBeforeNow()) {
            Tone.NEUTRAL.applyTo(binding.countdown, getString(R.string.appointment_over));
        } else if (days == 0) {
            Tone.WARNING.applyTo(binding.countdown, getString(R.string.appointment_today));
        } else if (days == 1) {
            Tone.INFO.applyTo(binding.countdown, getString(R.string.appointment_tomorrow));
        } else {
            Tone.INFO.applyTo(binding.countdown, getString(R.string.appointment_in_days, days));
        }
    }
}
