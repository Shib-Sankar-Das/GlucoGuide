package com.faltenreich.diaguard.shared.view.edittext;

import android.content.Context;
import android.content.res.TypedArray;
import android.os.Bundle;
import android.os.Parcelable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.util.SparseArray;
import android.view.LayoutInflater;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.faltenreich.diaguard.R;
import com.faltenreich.diaguard.databinding.ViewStickyHintInputBinding;
import com.faltenreich.diaguard.shared.view.ViewBindable;
import com.faltenreich.diaguard.shared.view.ViewUtils;

public class StickyHintInputView extends LinearLayout implements ViewBindable<ViewStickyHintInputBinding> {

    private static final int INPUT_TYPE_DEFAULT = InputType.TYPE_CLASS_NUMBER
        | InputType.TYPE_NUMBER_FLAG_DECIMAL
        | InputType.TYPE_NUMBER_FLAG_SIGNED;

    private static final String STATE_SUPER = "super";
    private static final String STATE_TEXT = "text";

    private ViewStickyHintInputBinding binding;

    private LocalizedNumberEditText inputField;
    private TextView hintLabel;

    private CharSequence hint;
    private int inputType = INPUT_TYPE_DEFAULT;

    public StickyHintInputView(Context context) {
        super(context);
        init(null);
    }

    public StickyHintInputView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(attrs);
    }

    public StickyHintInputView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(attrs);
    }

    @Override
    public ViewStickyHintInputBinding getBinding() {
        return binding;
    }

    private void init(@Nullable AttributeSet attributeSet) {
        if (!isInEditMode()) {
            if (attributeSet != null) {
                getAttributes(attributeSet);
            }
            bindView();
            initLayout();
        }
    }

    private void getAttributes(@NonNull AttributeSet attributeSet) {
        TypedArray typedArray = getContext().obtainStyledAttributes(
            attributeSet,
            new int[]{android.R.attr.hint, android.R.attr.inputType}
        );
        try {
            hint = typedArray.getText(0);
            inputType = typedArray.getInt(1, INPUT_TYPE_DEFAULT);
        } finally {
            typedArray.recycle();
        }
    }

    private void bindView() {
        LayoutInflater.from(getContext()).inflate(R.layout.view_sticky_hint_input, this);
        binding = ViewStickyHintInputBinding.bind(this);

        inputField = getBinding().editText;
        hintLabel = getBinding().hintLabel;
    }

    private void initLayout() {
        inputField.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) { }
            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) { }
            @Override
            public void afterTextChanged(Editable editable) {
                update();
            }
        });
        inputField.setHint(hint);
        inputField.setInputType(inputType);
        hintLabel.setText(hint);
        hintLabel.setOnClickListener(view -> ViewUtils.showKeyboard(inputField));
    }

    /**
     * The inner field has the same id in every view of this class. If the system saved it on its own,
     * all fields of a page would get the text of the last one, so this view saves the text with its own id.
     */
    @Override
    protected void dispatchSaveInstanceState(SparseArray<Parcelable> container) {
        dispatchFreezeSelfOnly(container);
    }

    @Override
    protected void dispatchRestoreInstanceState(SparseArray<Parcelable> container) {
        dispatchThawSelfOnly(container);
    }

    @Override
    protected Parcelable onSaveInstanceState() {
        Bundle state = new Bundle();
        state.putParcelable(STATE_SUPER, super.onSaveInstanceState());
        if (inputField.isSaveEnabled()) {
            state.putCharSequence(STATE_TEXT, String.valueOf(inputField.getText()));
        }
        return state;
    }

    @Override
    protected void onRestoreInstanceState(Parcelable parcelable) {
        Bundle state = (Bundle) parcelable;
        super.onRestoreInstanceState(state.getParcelable(STATE_SUPER));
        if (inputField.isSaveEnabled() && state.containsKey(STATE_TEXT)) {
            inputField.setText(state.getCharSequence(STATE_TEXT));
        }
    }

    private void update() {
        boolean isVisible = inputField.getText() != null && inputField.getText().toString().length() > 0;
        hintLabel.setVisibility(isVisible ? VISIBLE : GONE);
    }

    public LocalizedNumberEditText getEditText() {
        return inputField;
    }

    public String getText() {
        return inputField.getNonLocalizedText();
    }

    public void setText(String text) {
        inputField.setText(text);
    }

    public String getHint() {
        return inputField.getHint().toString();
    }

    public void setHint(String hint) {
        inputField.setHint(hint);
        hintLabel.setText(hint);
    }

    public void setError(String error) {
        inputField.setError(error);
        if (error != null) {
            // The platform explains the error only next to the focused field
            inputField.requestFocus();
        }
    }
}
