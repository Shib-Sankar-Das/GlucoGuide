package com.faltenreich.diaguard;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewParent;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;

import androidx.annotation.Nullable;

import com.google.android.material.textfield.TextInputLayout;

import java.util.function.Consumer;

/** Text inputs with a label, which show an error below the input. */
final class Inputs {

    private Inputs() {
    }

    static String text(EditText input) {
        return input.getText().toString().trim();
    }

    static void setError(EditText input, @Nullable String error) {
        TextInputLayout layout = getLayout(input);
        if (layout != null) {
            layout.setError(error);
            // Keeps the space for the helper text only
            layout.setErrorEnabled(error != null);
        }
    }

    /** Shows the error and moves to the input. */
    static void reject(EditText input, String error) {
        setError(input, error);
        input.requestFocus();
        View target = getLayout(input);
        if (target != null) {
            target.post(() -> target.requestRectangleOnScreen(
                new android.graphics.Rect(0, 0, target.getWidth(), target.getHeight()), false));
        }
    }

    static void clearErrorOnChange(EditText input) {
        onChange(input, text -> setError(input, null));
    }

    static void onChange(EditText input, Consumer<String> listener) {
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                listener.accept(text.toString().trim());
            }
        });
    }

    /** Reacts to the key for "Search" or "Done" on the screen as well as to the Enter key of a connected keyboard. */
    static void onSubmit(EditText input, Runnable listener) {
        input.setOnEditorActionListener((view, action, event) -> {
            boolean isEnter = action == EditorInfo.IME_NULL && event != null && event.getAction() == KeyEvent.ACTION_DOWN;
            if (action == EditorInfo.IME_ACTION_SEARCH || action == EditorInfo.IME_ACTION_DONE || isEnter) {
                listener.run();
                return true;
            }
            return false;
        });
    }

    @Nullable
    private static TextInputLayout getLayout(EditText input) {
        ViewParent parent = input.getParent();
        while (parent != null && !(parent instanceof TextInputLayout)) {
            parent = parent.getParent();
        }
        return (TextInputLayout) parent;
    }
}
