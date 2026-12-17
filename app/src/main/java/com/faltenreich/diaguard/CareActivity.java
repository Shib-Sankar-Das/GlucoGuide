package com.faltenreich.diaguard;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.ActivityManager;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewbinding.ViewBinding;

import com.faltenreich.diaguard.databinding.DialogProgressBinding;
import com.faltenreich.diaguard.databinding.ItemInfoBinding;
import com.faltenreich.diaguard.feature.navigation.MainActivity;
import com.faltenreich.diaguard.feature.shortcut.Shortcut;
import com.faltenreich.diaguard.shared.security.DiaryAccess;
import com.faltenreich.diaguard.shared.view.ViewUtils;
import com.google.android.gms.tasks.Task;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.CompositeDateValidator;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.DateValidatorPointForward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import org.joda.time.DateTimeZone;
import org.joda.time.LocalDate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** Base of all screens outside of the diary. Takes care of the account, window insets, toolbar, messages and progress. */
public abstract class CareActivity<B extends ViewBinding> extends AppCompatActivity {

    private static final String TAG = CareActivity.class.getSimpleName();
    private static final int OFFLINE_DELAY_IN_MILLIS = 8_000;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final List<Runnable> visibleActions = new ArrayList<>();
    private B binding;
    private AlertDialog progress;

    protected abstract B createBinding(LayoutInflater inflater);

    /** Called after the layout has been created and, if required, an account is signed in. */
    protected abstract void onReady(@Nullable Bundle savedInstanceState);

    protected boolean requiresAccount() {
        return true;
    }

    protected B getBinding() {
        return binding;
    }

    @SuppressLint("SourceLockedOrientationActivity")
    @Override
    protected final void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (requiresAccount() && !Session.require(this)) {
            return;
        }
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        EdgeToEdge.enable(this);
        binding = createBinding(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (view, insets) -> {
            Insets space = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                | WindowInsetsCompat.Type.displayCutout()
                | WindowInsetsCompat.Type.ime());
            view.setPadding(space.left, space.top, space.right, space.bottom);
            return insets;
        });
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setTitle(getTitle());
            toolbar.setNavigationOnClickListener(view -> getOnBackPressedDispatcher().onBackPressed());
            toolbar.setOnMenuItemClickListener(this::onMenuItemClick);
        }
        if (savedInstanceState != null) {
            closePickers();
        }
        onReady(savedInstanceState);
    }

    /**
     * Runs an action whenever the screen becomes visible. Firestore stops listeners of a screen in the background, so
     * they have to be started here in order to show changes after a return.
     */
    protected void whenVisible(Runnable action) {
        visibleActions.add(action);
    }

    @Override
    protected void onStart() {
        super.onStart();
        visibleActions.forEach(Runnable::run);
    }

    /** Pickers are restored by the system, but without the listeners for their result. */
    private void closePickers() {
        for (Fragment fragment : getSupportFragmentManager().getFragments()) {
            if (fragment instanceof DialogFragment) {
                getSupportFragmentManager().beginTransaction().remove(fragment).commit();
            }
        }
    }

    @Override
    protected void onDestroy() {
        hideProgress();
        executor.shutdown();
        super.onDestroy();
    }

    protected boolean onMenuItemClick(@NonNull MenuItem item) {
        return false;
    }

    /** Does the work in the background and passes its result, or null if it failed, to the visible screen. */
    protected <T> void load(Callable<T> work, Consumer<T> onResult) {
        if (executor.isShutdown()) {
            return;
        }
        executor.execute(() -> {
            T result = null;
            try {
                result = work.call();
            } catch (Exception | LinkageError exception) {
                // The latter means that the device cannot run a native library
                Log.e(TAG, "Background work failed", exception);
            }
            T finalResult = result;
            runOnUiThread(() -> {
                if (!isDestroyed()) {
                    onResult.accept(finalResult);
                }
            });
        });
    }

    protected void open(Class<? extends Activity> screen) {
        startActivity(new Intent(this, screen));
    }

    /** Opens the diary, optionally at one of its screens. It stays locked for other accounts. */
    protected void openDiary(@Nullable Shortcut shortcut) {
        Intent intent = new Intent(this, MainActivity.class);
        if (shortcut != null) {
            intent.setAction(shortcut.action);
        }
        openDiary(intent);
    }

    protected void openDiary(Intent intent) {
        if (DiaryAccess.check(this) == DiaryAccess.Result.OTHER_ACCOUNT) {
            showDiaryLocked();
        } else {
            startActivity(intent);
        }
    }

    /** The diary is stored on this device and may only be opened by the account it belongs to. */
    protected void showDiaryLocked() {
        new MaterialAlertDialogBuilder(this)
            .setIcon(R.drawable.care_ic_lock)
            .setTitle(R.string.diary_locked_title)
            .setMessage(R.string.diary_locked_text)
            .setPositiveButton(R.string.cancel, null)
            .setNegativeButton(R.string.diary_locked_erase, (dialog, which) ->
                ((ActivityManager) getSystemService(ACTIVITY_SERVICE)).clearApplicationUserData())
            .show();
    }

    protected void confirm(@StringRes int title, String text, @StringRes int action, Runnable onConfirm) {
        new MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(text)
            .setPositiveButton(action, (dialog, which) -> onConfirm.run())
            .setNegativeButton(R.string.back, null)
            .show();
    }

    protected <T> void submit(RecyclerView list, ItemAdapter<T, ?> adapter, List<T> items) {
        submit(list, adapter, items, "");
    }

    /**
     * Submits the items and lets them slide in if the list has been empty before.
     *
     * @param filter What has been searched for and how it is sorted. The list returns to the top when it changes.
     */
    protected <T> void submit(RecyclerView list, ItemAdapter<T, ?> adapter, List<T> items, Object filter) {
        boolean isFiltered = list.getTag() != null && !list.getTag().equals(filter);
        list.setTag(filter);
        boolean isFirst = adapter.getItemCount() == 0 && !items.isEmpty();
        boolean areAnimationsEnabled = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled();
        adapter.submitList(items, () -> {
            if (isFirst && areAnimationsEnabled) {
                list.setLayoutAnimation(AnimationUtils.loadLayoutAnimation(this, R.anim.care_list_in));
                list.scheduleLayoutAnimation();
            }
            if (isFiltered) {
                list.scrollToPosition(0);
            }
        });
    }

    protected void showMessage(@StringRes int message) {
        showMessage(getString(message));
    }

    protected void showMessage(String message) {
        showMessage(message, 0, null);
    }

    protected void showMessage(String message, @StringRes int action, @Nullable Runnable onAction) {
        hideKeyboard();
        Snackbar snackbar = Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG);
        snackbar.setTextMaxLines(4);
        if (onAction != null) {
            snackbar.setAction(action, view -> onAction.run());
            snackbar.setDuration(ViewUtils.ACTION_DURATION_IN_MILLIS);
        }
        View bottomBar = findViewById(R.id.bottomBar);
        if (bottomBar != null && bottomBar.getVisibility() == View.VISIBLE) {
            snackbar.setAnchorView(bottomBar);
        }
        snackbar.show();
    }

    /** Closes the screen with a message that remains visible on the previous one. */
    protected void finishWith(@StringRes int message) {
        Toast.makeText(getApplicationContext(), message, Toast.LENGTH_LONG).show();
        finish();
    }

    protected void hideKeyboard() {
        View focused = getCurrentFocus();
        if (focused != null) {
            InputMethodManager manager = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            manager.hideSoftInputFromWindow(focused.getWindowToken(), 0);
        }
    }

    /** Blocks the screen until hideProgress() is called. It can only be left if there is a listener for it. */
    protected void showProgress(@StringRes int title, @Nullable String text, @Nullable Runnable onCancel) {
        hideKeyboard();
        hideProgress();
        DialogProgressBinding content = DialogProgressBinding.inflate(getLayoutInflater());
        content.progressTitle.setText(title);
        content.progressText.setText(text);
        content.progressText.setVisibility(text != null ? View.VISIBLE : View.GONE);
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
            .setView(content.getRoot())
            .setCancelable(false);
        if (onCancel != null) {
            builder.setNegativeButton(R.string.cancel, (dialog, which) -> onCancel.run());
        }
        progress = builder.show();
    }

    protected void hideProgress() {
        if (progress != null) {
            progress.dismiss();
            progress = null;
        }
    }

    /**
     * Shows the progress of a change until it has been stored online. Without a connection, Firestore keeps the change
     * on the device and sends it later, but it does not call any listener until then.
     */
    protected void store(Task<?> task, @StringRes int title, @StringRes int error, Runnable onStored) {
        showProgress(title, null, null);
        boolean[] isDone = { false };
        Runnable onOffline = () -> {
            if (!isDone[0] && !isDestroyed()) {
                isDone[0] = true;
                hideProgress();
                Toast.makeText(getApplicationContext(), R.string.saved_offline, Toast.LENGTH_LONG).show();
                onStored.run();
            }
        };
        binding.getRoot().postDelayed(onOffline, OFFLINE_DELAY_IN_MILLIS);
        task.addOnCompleteListener(this, result -> {
            if (isDone[0] || isDestroyed()) {
                return;
            }
            isDone[0] = true;
            binding.getRoot().removeCallbacks(onOffline);
            hideProgress();
            if (result.isSuccessful()) {
                onStored.run();
            } else {
                showMessage(error);
            }
        });
    }

    /** Adds a row with an icon to the card. Empty values are skipped. */
    protected void addInfo(ViewGroup parent, @DrawableRes int icon, @StringRes int label, @Nullable String value, @Nullable Runnable onClick) {
        if (value == null || value.trim().isEmpty()) {
            return;
        }
        ItemInfoBinding item = ItemInfoBinding.inflate(getLayoutInflater(), parent, true);
        item.icon.setImageResource(icon);
        item.label.setText(label);
        item.value.setText(value);
        item.action.setVisibility(onClick != null ? View.VISIBLE : View.GONE);
        if (onClick != null) {
            item.getRoot().setOnClickListener(view -> onClick.run());
        } else {
            item.getRoot().setBackground(null);
        }
    }

    protected Chip addChip(ChipGroup parent, String text, Runnable onClick) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_filter, parent, false);
        chip.setId(View.generateViewId());
        chip.setText(text);
        chip.setOnClickListener(view -> onClick.run());
        parent.addView(chip);
        return chip;
    }

    /** Both limits can be selected as well. */
    protected void pickDate(@StringRes int title, LocalDate selected, LocalDate first, LocalDate last, Consumer<LocalDate> onPicked) {
        long start = toPicker(first);
        long end = toPicker(last);
        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
            .setTitleText(title)
            .setSelection(toPicker(selected))
            .setCalendarConstraints(new CalendarConstraints.Builder()
                .setStart(start)
                .setEnd(end)
                .setOpenAt(toPicker(selected))
                .setValidator(CompositeDateValidator.allOf(Arrays.asList(
                    DateValidatorPointForward.from(start),
                    DateValidatorPointBackward.before(end)
                )))
                .build())
            .build();
        picker.addOnPositiveButtonClickListener(date -> onPicked.accept(new LocalDate(date, DateTimeZone.UTC)));
        picker.show(getSupportFragmentManager(), "date");
    }

    /** The picker works with the start of a day in UTC, regardless of the time zone of the device. */
    private static long toPicker(LocalDate date) {
        return date.toDateTimeAtStartOfDay(DateTimeZone.UTC).getMillis();
    }
}
