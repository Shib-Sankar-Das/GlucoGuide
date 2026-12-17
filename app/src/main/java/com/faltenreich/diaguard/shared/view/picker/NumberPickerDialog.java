package com.faltenreich.diaguard.shared.view.picker;

import android.content.Context;
import android.text.Editable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;

import com.faltenreich.diaguard.R;
import com.faltenreich.diaguard.databinding.DialogNumberBinding;
import com.faltenreich.diaguard.shared.view.edittext.EditTextUtils;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Asks for a whole number, which can be entered or chosen from suggestions. */
public class NumberPickerDialog {

    private final Context context;
    private final int title;
    private final int unit;
    private final int minValue;
    private final int maxValue;
    private final Listener listener;

    private int initialValue;
    private int[] suggestions = {};
    @Nullable private Preview preview;
    @StringRes private int resetTitle;

    public NumberPickerDialog(
        Context context,
        @StringRes int title,
        @StringRes int unit,
        int minValue,
        int maxValue,
        Listener listener
    ) {
        this.context = context;
        this.title = title;
        this.unit = unit;
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.listener = listener;
    }

    public NumberPickerDialog setInitialValue(int initialValue) {
        this.initialValue = initialValue;
        return this;
    }

    public NumberPickerDialog setSuggestions(int... suggestions) {
        this.suggestions = suggestions;
        return this;
    }

    /** Explains the consequence of the current number below the input */
    public NumberPickerDialog setPreview(Preview preview) {
        this.preview = preview;
        return this;
    }

    /** Adds a button that picks zero */
    public NumberPickerDialog setReset(@StringRes int resetTitle) {
        this.resetTitle = resetTitle;
        return this;
    }

    public void show() {
        DialogNumberBinding binding = DialogNumberBinding.inflate(LayoutInflater.from(context));
        // Leaves more space for the content while the keyboard is open
        int inset = context.getResources().getDimensionPixelSize(R.dimen.padding_end);
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context)
            .setBackgroundInsetTop(inset)
            .setBackgroundInsetBottom(inset)
            .setTitle(title)
            .setView(binding.getRoot())
            .setPositiveButton(R.string.ok, (dialog, which) -> listener.onNumberPicked(getNumber(binding)))
            .setNegativeButton(R.string.cancel, null);
        if (resetTitle != 0) {
            builder.setNeutralButton(resetTitle, (dialog, which) -> listener.onNumberPicked(0));
        }
        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(
                WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dialog.show();

        String unitName = context.getString(unit);
        binding.inputLayout.setSuffixText(unitName);
        for (int suggestion : suggestions) {
            Chip chip = (Chip) LayoutInflater.from(context).inflate(R.layout.chip_filter, binding.suggestions, false);
            chip.setId(View.generateViewId());
            chip.setTag(suggestion);
            chip.setText(String.format("%s %s", suggestion, unitName));
            chip.setOnClickListener(view -> {
                binding.input.setText(String.valueOf(suggestion));
                binding.input.setSelection(binding.input.length());
            });
            binding.suggestions.addView(chip);
        }

        Button confirm = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        EditTextUtils.afterTextChanged(binding.input, () -> invalidate(binding, confirm));
        binding.input.setOnEditorActionListener((view, action, event) -> {
            if (action == EditorInfo.IME_ACTION_DONE && confirm.isEnabled()) {
                confirm.performClick();
            }
            return true;
        });
        if (initialValue > 0) {
            binding.input.setText(String.valueOf(initialValue));
            binding.input.selectAll();
        }
        binding.input.requestFocus();
        invalidate(binding, confirm);
    }

    private void invalidate(DialogNumberBinding binding, Button confirm) {
        Editable text = binding.input.getText();
        boolean isEmpty = text == null || text.length() == 0;
        int number = getNumber(binding);
        boolean isValid = !isEmpty && number >= minValue && number <= maxValue;
        confirm.setEnabled(isValid);
        binding.inputLayout.setError(isEmpty || isValid ? null : context.getString(R.string.number_range, minValue, maxValue));
        if (isEmpty || isValid) {
            // The blank keeps the height of the dialog
            binding.inputLayout.setHelperText(isValid && preview != null ? preview.describe(number) : " ");
        }
        for (int index = 0; index < binding.suggestions.getChildCount(); index++) {
            Chip chip = (Chip) binding.suggestions.getChildAt(index);
            chip.setChecked(!isEmpty && (int) chip.getTag() == number);
        }
    }

    private static int getNumber(DialogNumberBinding binding) {
        try {
            return Integer.parseInt(String.valueOf(binding.input.getText()));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    public interface Listener {

        void onNumberPicked(int number);
    }

    public interface Preview {

        String describe(int number);
    }
}
