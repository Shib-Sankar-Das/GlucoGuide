package com.faltenreich.diaguard.shared.view;

import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.LayoutRes;
import androidx.appcompat.view.ContextThemeWrapper;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.faltenreich.diaguard.R;

import org.junit.Test;
import org.junit.runner.RunWith;

/** Small screens and the keyboard leave little space for a dialog, which must not cut off its content. */
@RunWith(AndroidJUnit4.class)
public class DialogLayoutTest {

    private static final int WIDTH_IN_DP = 280;
    private static final int HEIGHT_IN_DP = 60;

    @Test
    public void numberInSmallDialog_shouldNotBeCutOff() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() ->
            assertNotCutOff(R.layout.dialog_number, R.id.input, "12"));
    }

    @Test
    public void adviceOfCalculatorInSmallDialog_shouldNotBeCutOff() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() ->
            assertNotCutOff(R.layout.dialog_calculator_result, R.id.textViewInfo, "Advice\nwith\nmany\nlines"));
    }

    private static void assertNotCutOff(@LayoutRes int layout, int textViewId, String text) {
        Context context = new ContextThemeWrapper(
            InstrumentationRegistry.getInstrumentation().getTargetContext(), R.style.AppTheme);
        View dialog = LayoutInflater.from(context).inflate(layout, null);
        TextView textView = dialog.findViewById(textViewId);
        textView.setVisibility(View.VISIBLE);
        textView.setText(text);

        float density = context.getResources().getDisplayMetrics().density;
        dialog.measure(
            View.MeasureSpec.makeMeasureSpec((int) (WIDTH_IN_DP * density), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec((int) (HEIGHT_IN_DP * density), View.MeasureSpec.AT_MOST));

        int required = textView.getLayout().getHeight()
            + textView.getCompoundPaddingTop() + textView.getCompoundPaddingBottom();
        assertTrue(
            "Requires " + required + " px, but got " + textView.getMeasuredHeight(),
            textView.getMeasuredHeight() >= required);
    }
}
