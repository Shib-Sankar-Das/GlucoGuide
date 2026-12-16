package com.faltenreich.diaguard;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityPackageDetailsBinding;
import com.faltenreich.diaguard.shared.Helper;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.chip.Chip;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Source;

import org.joda.time.DateTime;
import org.joda.time.LocalDate;
import org.joda.time.LocalTime;

import java.util.UUID;

/** Shows a test of a lab and books an appointment for it. */
public class PackageDetailsActivity extends CareActivity<ActivityPackageDetailsBinding> {

    static final String EXTRA_PACKAGE = "PACKAGE_MODEL";
    private static final String STATE_DATE = "date";
    private static final String STATE_TIME = "time";
    private static final int DAYS = 7;
    private static final int DAYS_IN_ADVANCE = 90;
    // Suggestions, every other time can be selected as well
    private static final int FIRST_HOUR = 8;
    private static final int LAST_HOUR = 17;

    private PackageModel model;
    private String labId;
    private LocalDate date;
    private LocalTime time;

    @Override
    protected ActivityPackageDetailsBinding createBinding(LayoutInflater inflater) {
        return ActivityPackageDetailsBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        model = (PackageModel) getIntent().getSerializableExtra(EXTRA_PACKAGE);
        labId = getIntent().getStringExtra(LabPackagesActivity.EXTRA_LAB_ID);
        if (model == null || labId == null) {
            finish();
            return;
        }
        if (savedInstanceState != null) {
            date = (LocalDate) savedInstanceState.getSerializable(STATE_DATE);
            time = (LocalTime) savedInstanceState.getSerializable(STATE_TIME);
        }
        ActivityPackageDetailsBinding binding = getBinding();
        CatalogueImage.load(binding.image, model.getImage(), R.drawable.care_placeholder_lab);
        binding.name.setText(model.getPackageName());
        binding.price.setText(Money.format(model.getPrice()));
        binding.description.setText(model.getDescription());
        boolean hasPrerequisites = model.getPrerequisites() != null && !model.getPrerequisites().trim().isEmpty();
        binding.prerequisitesCard.setVisibility(hasPrerequisites ? View.VISIBLE : View.GONE);
        binding.prerequisites.setText(model.getPrerequisites());
        binding.otherDate.setOnClickListener(view -> pickDate(R.string.booking_date, date != null ? date : LocalDate.now(),
            LocalDate.now(), LocalDate.now().plusDays(DAYS_IN_ADVANCE), this::setDate));
        binding.otherTime.setOnClickListener(view -> pickTime());
        binding.book.setOnClickListener(view -> book());
        showDates();
        showTimes();
        showSelection();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putSerializable(STATE_DATE, date);
        outState.putSerializable(STATE_TIME, time);
    }

    private void setDate(LocalDate newDate) {
        date = newDate;
        if (time != null && !isPossible(date, time)) {
            time = null;
        }
        showDates();
        showTimes();
        showSelection();
    }

    private void setTime(LocalTime newTime) {
        time = newTime;
        showTimes();
        showSelection();
    }

    private static boolean isPossible(LocalDate date, LocalTime time) {
        return date.toLocalDateTime(time).toDateTime().isAfterNow();
    }

    private void showDates() {
        ActivityPackageDetailsBinding binding = getBinding();
        binding.dates.removeAllViews();
        LocalDate today = LocalDate.now();
        boolean isListed = date == null || date.isBefore(today.plusDays(DAYS));
        for (int i = 0; i < DAYS; i++) {
            LocalDate day = today.plusDays(i);
            if (isPossible(day, new LocalTime(LAST_HOUR, 0))) {
                addDate(day);
            }
        }
        if (!isListed) {
            addDate(date);
            binding.datesScroll.post(() -> binding.datesScroll.fullScroll(View.FOCUS_RIGHT));
        }
    }

    private void addDate(LocalDate day) {
        Chip chip = addChip(getBinding().dates, Schedule.describeDate(day, Helper.getLocale(this)), () -> setDate(day));
        chip.setChecked(day.equals(date));
    }

    private void showTimes() {
        getBinding().times.removeAllViews();
        boolean isListed = time == null;
        for (int hour = FIRST_HOUR; hour <= LAST_HOUR; hour++) {
            LocalTime suggestion = new LocalTime(hour, 0);
            isListed |= suggestion.equals(time);
            addTime(suggestion);
        }
        if (!isListed) {
            addTime(time);
        }
    }

    private void addTime(LocalTime suggestion) {
        Chip chip = addChip(getBinding().times, Helper.getTimeFormat().print(suggestion), () -> setTime(suggestion));
        chip.setEnabled(date == null || isPossible(date, suggestion));
        chip.setChecked(suggestion.equals(time));
    }

    private void pickTime() {
        LocalTime selected = time != null ? time : new LocalTime(FIRST_HOUR, 0);
        MaterialTimePicker picker = new MaterialTimePicker.Builder()
            .setTitleText(R.string.booking_time)
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(selected.getHourOfDay())
            .setMinute(selected.getMinuteOfHour())
            .build();
        picker.addOnPositiveButtonClickListener(view -> {
            LocalTime picked = new LocalTime(picker.getHour(), picker.getMinute());
            if (date != null && !isPossible(date, picked)) {
                showMessage(R.string.booking_past);
            } else {
                setTime(picked);
            }
        });
        picker.show(getSupportFragmentManager(), "time");
    }

    private void showSelection() {
        boolean isComplete = date != null && time != null;
        getBinding().selection.setText(isComplete
            ? Schedule.describeDate(date, Helper.getLocale(this)) + ", " + Helper.getTimeFormat().print(time)
            : getString(R.string.booking_nothing_selected));
        getBinding().book.setEnabled(isComplete);
    }

    private void book() {
        if (!isPossible(date, time)) {
            showMessage(R.string.booking_past);
            setDate(date.isBefore(LocalDate.now()) ? LocalDate.now() : date);
            return;
        }
        showProgress(R.string.booking_progress, null, null);
        // The displayed price may be outdated, so the offer is read again before booking
        DocumentReference lab = DbQuery.firestore().collection("LAB_TEST_DATA").document(labId);
        Task<DocumentSnapshot> labRequest = lab.get(Source.SERVER);
        Task<DocumentSnapshot> offerRequest = lab.collection("LAB_INFO").document(model.getPackageId()).get(Source.SERVER);
        Tasks.whenAllSuccess(labRequest, offerRequest)
            .addOnSuccessListener(this, results -> {
                DocumentSnapshot labData = labRequest.getResult();
                PackageModel offer = LabPackagesActivity.read(offerRequest.getResult());
                if (!labData.exists() || offer == null) {
                    onFailed(R.string.booking_unavailable);
                } else if (offer.getPrice() != model.getPrice()) {
                    model = offer;
                    getBinding().price.setText(Money.format(offer.getPrice()));
                    onFailed(R.string.booking_price_changed);
                } else {
                    save(labData, offer);
                }
            })
            .addOnFailureListener(this, exception -> onFailed(R.string.booking_failed));
    }

    private void save(DocumentSnapshot lab, PackageModel offer) {
        AppointmentModel appointment = new AppointmentModel(
            lab.getString("NAME"),
            lab.getString("ADDRESS"),
            lab.getString("CONTACT"),
            offer.getPackageName(),
            offer.getImage(),
            offer.getDescription(),
            offer.getPrerequisites(),
            offer.getPrice(),
            Schedule.formatAppointmentDate(date),
            Schedule.formatTime(time.getHourOfDay(), time.getMinuteOfHour()),
            UUID.randomUUID().toString(),
            lab.getId(),
            offer.getPackageId()
        );
        DbQuery.userCollection("Appointments").document(appointment.getAppointmentId()).set(appointment)
            .addOnSuccessListener(this, result -> {
                hideProgress();
                startActivity(new Intent(this, AppointmentDetailsActivity.class)
                    .putExtra(AppointmentDetailsActivity.EXTRA_APPOINTMENT, appointment)
                    .putExtra(AppointmentDetailsActivity.EXTRA_IS_NEW, true));
                finish();
            })
            .addOnFailureListener(this, exception -> onFailed(R.string.booking_failed));
    }

    private void onFailed(int message) {
        hideProgress();
        showMessage(message);
    }
}
