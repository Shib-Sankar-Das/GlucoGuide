package com.faltenreich.diaguard;

import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.faltenreich.diaguard.databinding.ActivityHomeScreenBinding;
import com.faltenreich.diaguard.databinding.SheetProfileBinding;
import com.faltenreich.diaguard.feature.preference.data.PreferenceStore;
import com.faltenreich.diaguard.feature.shortcut.Shortcut;
import com.faltenreich.diaguard.shared.Helper;
import com.faltenreich.diaguard.shared.data.database.dao.EntryDao;
import com.faltenreich.diaguard.shared.data.database.entity.BloodSugar;
import com.faltenreich.diaguard.shared.data.database.entity.Category;
import com.faltenreich.diaguard.shared.data.database.entity.Entry;
import com.faltenreich.diaguard.shared.data.database.entity.Measurement;
import com.faltenreich.diaguard.shared.security.DiaryAccess;
import com.faltenreich.diaguard.shared.view.theme.Theme;
import com.faltenreich.diaguard.shared.view.theme.ThemeUtils;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import org.joda.time.DateTime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HomeScreenActivity extends CareActivity<ActivityHomeScreenBinding> {

    public static final String EXTRA_DIARY_LOCKED = "diary_locked";
    private static final int READINGS_IN_TREND = 14;

    @Override
    protected ActivityHomeScreenBinding createBinding(LayoutInflater inflater) {
        return ActivityHomeScreenBinding.inflate(inflater);
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        ActivityHomeScreenBinding binding = getBinding();
        binding.profile.setText(Initials.of(getName()));
        binding.profile.setContentDescription(getString(R.string.profile_title));
        binding.profile.setOnClickListener(view -> showProfile());

        binding.glucoseCard.setOnClickListener(view -> openDiary((Shortcut) null));
        binding.openDiary.setOnClickListener(view -> openDiary((Shortcut) null));
        binding.addEntry.setOnClickListener(view -> openDiary(Shortcut.CREATE_ENTRY));
        binding.diary.setOnClickListener(view -> openDiary((Shortcut) null));
        binding.risk.setOnClickListener(view -> open(PradictorActivity.class));
        binding.nutrition.setOnClickListener(view -> open(NutritionActivity.class));
        binding.medicare.setOnClickListener(view -> open(MedicineActivity.class));

        binding.quickBarcode.setOnClickListener(view ->
            startActivity(new Intent(this, NutritionActivity.class).putExtra(NutritionActivity.EXTRA_SCAN, true)));
        binding.quickPhoto.setOnClickListener(view -> open(FoodScannetActivity.class));
        binding.quickFood.setOnClickListener(view -> openDiary(Shortcut.SEARCH_FOOD));
        binding.quickLabs.setOnClickListener(view -> open(LabTestActivity.class));
        binding.quickStore.setOnClickListener(view -> open(StoreActivity.class));
        binding.quickOrders.setOnClickListener(view -> open(OrderActivity.class));
        binding.quickDoctors.setOnClickListener(view -> open(FindDoctorActivity.class));
        binding.quickArticles.setOnClickListener(view -> open(ArticleActivity.class));

        if (getIntent().getBooleanExtra(EXTRA_DIARY_LOCKED, false) && savedInstanceState == null) {
            showDiaryLocked();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        showGreeting();
        loadGlucose();
        loadAppointment();
    }

    @Nullable
    private static String getName() {
        FirebaseUser account = FirebaseAuth.getInstance().getCurrentUser();
        String name = User.getName();
        return name != null && !name.trim().isEmpty() ? name : account != null ? account.getDisplayName() : null;
    }

    private void showGreeting() {
        int hour = DateTime.now().getHourOfDay();
        @StringRes int greeting = hour >= 5 && hour < 12
            ? R.string.greeting_morning
            : hour >= 12 && hour < 18 ? R.string.greeting_afternoon : R.string.greeting_evening;
        String name = getName();
        String firstName = name != null ? name.trim().split("\\s+")[0] : "";
        getBinding().greeting.setText(firstName.isEmpty() ? getString(greeting) : getString(greeting) + ", " + firstName);
    }

    /** Only shows readings if the diary has already been opened with this account. */
    private void loadGlucose() {
        if (!DiaryAccess.isOwner(this)) {
            showGlucose(new ArrayList<>());
            return;
        }
        load(() -> {
            List<TrendView.Reading> readings = new ArrayList<>();
            for (Entry entry : EntryDao.getInstance().getLatestWithMeasurement(BloodSugar.class, READINGS_IN_TREND)) {
                for (Measurement measurement : EntryDao.getInstance().getMeasurements(entry, new Category[] { Category.BLOODSUGAR })) {
                    readings.add(new TrendView.Reading(entry.getDate(), ((BloodSugar) measurement).getMgDl()));
                }
            }
            Collections.reverse(readings);
            return readings;
        }, readings -> showGlucose(readings != null ? readings : new ArrayList<>()));
    }

    private void showGlucose(List<TrendView.Reading> readings) {
        ActivityHomeScreenBinding binding = getBinding();
        PreferenceStore preferences = PreferenceStore.getInstance();
        binding.glucoseUnit.setText(preferences.getUnitAcronym(Category.BLOODSUGAR));
        binding.trend.setVisibility(readings.size() > 1 ? View.VISIBLE : View.GONE);
        if (readings.isEmpty()) {
            binding.glucoseValue.setText(R.string.placeholder);
            binding.glucoseStatus.setVisibility(View.GONE);
            binding.glucoseTime.setText(R.string.home_no_measurement);
            return;
        }
        TrendView.Reading latest = readings.get(readings.size() - 1);
        float low = preferences.getLimitHypoglycemia();
        float high = preferences.getLimitHyperglycemia();
        binding.glucoseValue.setText(preferences.getMeasurementForUi(Category.BLOODSUGAR, latest.mgDl));
        binding.glucoseTime.setText(DateUtils.getRelativeTimeSpanString(
            latest.date.getMillis(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS));
        if (latest.mgDl < low) {
            Tone.BAD.applyTo(binding.glucoseStatus, getString(R.string.level_low));
        } else if (latest.mgDl > high) {
            Tone.WARNING.applyTo(binding.glucoseStatus, getString(R.string.level_high));
        } else {
            Tone.GOOD.applyTo(binding.glucoseStatus, getString(R.string.home_in_range));
        }
        binding.trend.show(readings, low, high);
    }

    private void loadAppointment() {
        DbQuery.userCollection("Appointments").get().addOnSuccessListener(this, result -> {
            AppointmentModel next = null;
            for (AppointmentModel appointment : AppointmentModel.read(result)) {
                DateTime date = Schedule.parse(appointment);
                boolean isUpcoming = date != null && date.isAfterNow();
                if (isUpcoming && (next == null || date.isBefore(Schedule.parse(next)))) {
                    next = appointment;
                }
            }
            showAppointment(next);
        });
    }

    private void showAppointment(@Nullable AppointmentModel appointment) {
        ActivityHomeScreenBinding binding = getBinding();
        binding.appointment.setVisibility(appointment != null ? View.VISIBLE : View.GONE);
        if (appointment != null) {
            DateTime date = Schedule.parse(appointment);
            binding.appointmentTitle.setText(appointment.getTestName());
            binding.appointmentTime.setText(String.format("%s, %s · %s",
                Schedule.describeDate(date.toLocalDate(), Helper.getLocale(this)),
                Helper.getTimeFormat().print(date),
                appointment.getLabName()));
            binding.appointment.setOnClickListener(view -> startActivity(new Intent(this, AppointmentDetailsActivity.class)
                .putExtra(AppointmentDetailsActivity.EXTRA_APPOINTMENT, appointment)));
        }
    }

    private void showProfile() {
        FirebaseUser account = FirebaseAuth.getInstance().getCurrentUser();
        if (account == null) {
            Session.openLogin(this, null);
            return;
        }
        SheetProfileBinding content = SheetProfileBinding.inflate(getLayoutInflater());
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        sheet.setContentView(content.getRoot());
        content.avatar.setText(Initials.of(getName()));
        content.name.setText(getName());
        content.email.setText(account.getEmail());

        Theme theme = PreferenceStore.getInstance().getTheme();
        if (theme != Theme.TIME_BASED) {
            content.themes.check(theme == Theme.LIGHT ? R.id.themeLight : theme == Theme.DARK ? R.id.themeDark : R.id.themeSystem);
        }
        content.themes.addOnButtonCheckedListener((group, id, isChecked) -> {
            if (isChecked) {
                sheet.dismiss();
                setTheme(id == R.id.themeLight ? Theme.LIGHT : id == R.id.themeDark ? Theme.DARK : Theme.SYSTEM);
            }
        });
        content.settings.setOnClickListener(view -> {
            sheet.dismiss();
            openDiary(Shortcut.OPEN_SETTINGS);
        });
        content.logout.setOnClickListener(view -> {
            sheet.dismiss();
            confirm(R.string.profile_logout, getString(R.string.profile_logout_text), R.string.profile_logout, () -> {
                showProgress(R.string.profile_logout_progress, null, null);
                Session.signOut(this);
            });
        });
        sheet.show();
    }

    private void setTheme(Theme theme) {
        PreferenceStore.getInstance().setTheme(theme);
        ThemeUtils.setUiMode(this, theme);
        ThemeUtils.setDefaultNightMode(theme);
    }
}
