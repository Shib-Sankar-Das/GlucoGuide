package com.faltenreich.diaguard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.ColorRes;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.faltenreich.diaguard.feature.preference.data.PreferenceStore;
import com.faltenreich.diaguard.shared.Helper;
import com.faltenreich.diaguard.shared.data.database.entity.Category;

import org.joda.time.DateTime;

import java.util.ArrayList;
import java.util.List;

/** Line of the latest blood sugar readings in front of the target range. Touching it shows the closest reading. */
public class TrendView extends View {

    static final class Reading {

        final DateTime date;
        final float mgDl;

        Reading(DateTime date, float mgDl) {
            this.date = date;
            this.mgDl = mgDl;
        }
    }

    private static final int NONE = -1;

    private final Paint linePaint = createPaint(R.color.care_primary);
    private final Paint pointPaint = createPaint(R.color.care_primary);
    private final Paint outsidePaint = createPaint(R.color.care_rose);
    private final Paint surfacePaint = createPaint(R.color.care_surface);
    private final Paint targetPaint = createPaint(R.color.care_teal_container);
    private final Paint bubblePaint = createPaint(R.color.care_text);
    private final Paint textPaint = createPaint(R.color.care_background);
    private final Path path = new Path();
    private final RectF rectangle = new RectF();

    private List<Reading> readings = new ArrayList<>();
    private float low;
    private float high;
    private float minimum;
    private float maximum;
    private int selected = NONE;

    public TrendView(Context context, @Nullable AttributeSet attributes) {
        super(context, attributes);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(dp(2.5f));
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        textPaint.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 12, getResources().getDisplayMetrics()));
    }

    /** @param readings Sorted by their date */
    void show(List<Reading> readings, float low, float high) {
        this.readings = readings;
        this.low = low;
        this.high = high;
        selected = NONE;
        minimum = low;
        maximum = high;
        int inRange = 0;
        for (Reading reading : readings) {
            minimum = Math.min(minimum, reading.mgDl);
            maximum = Math.max(maximum, reading.mgDl);
            inRange += isInRange(reading) ? 1 : 0;
        }
        setContentDescription(getContext().getString(R.string.home_trend, readings.size(), inRange));
        invalidate();
    }

    private boolean isInRange(Reading reading) {
        return reading.mgDl >= low && reading.mgDl <= high;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (readings.isEmpty()) {
            return;
        }
        rectangle.set(0, getY(high), getWidth(), getY(low));
        canvas.drawRoundRect(rectangle, dp(8), dp(8), targetPaint);

        path.reset();
        for (int i = 0; i < readings.size(); i++) {
            float x = getX(i);
            float y = getY(readings.get(i).mgDl);
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        canvas.drawPath(path, linePaint);

        for (int i = 0; i < readings.size(); i++) {
            Reading reading = readings.get(i);
            boolean isHighlighted = i == selected || (selected == NONE && i == readings.size() - 1);
            float radius = dp(isHighlighted ? 6 : 3.5f);
            canvas.drawCircle(getX(i), getY(reading.mgDl), radius + dp(1.5f), surfacePaint);
            canvas.drawCircle(getX(i), getY(reading.mgDl), radius, isInRange(reading) ? pointPaint : outsidePaint);
        }
        if (selected != NONE) {
            drawBubble(canvas, readings.get(selected));
        }
    }

    private void drawBubble(Canvas canvas, Reading reading) {
        String text = describe(reading);
        float width = textPaint.measureText(text) + dp(20);
        float height = textPaint.getTextSize() + dp(12);
        float left = Math.max(0, Math.min(getX(selected) - width / 2, getWidth() - width));
        // Below the reading, if there is not enough space above it
        float y = getY(reading.mgDl);
        float top = y - dp(12) - height >= 0 ? y - dp(12) - height : Math.min(y + dp(12), getHeight() - height);
        rectangle.set(left, top, left + width, top + height);
        canvas.drawRoundRect(rectangle, dp(8), dp(8), bubblePaint);
        canvas.drawText(text, left + dp(10), top + height / 2 - (textPaint.ascent() + textPaint.descent()) / 2, textPaint);
    }

    private String describe(Reading reading) {
        PreferenceStore preferences = PreferenceStore.getInstance();
        return String.format("%s %s · %s, %s",
            preferences.getMeasurementForUi(Category.BLOODSUGAR, reading.mgDl),
            preferences.getUnitAcronym(Category.BLOODSUGAR),
            Schedule.describeDate(reading.date.toLocalDate(), Helper.getLocale(getContext())),
            Helper.getTimeFormat().print(reading.date));
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (readings.isEmpty()) {
            return super.onTouchEvent(event);
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_MOVE:
                select(event.getX());
                return true;
            case MotionEvent.ACTION_UP:
                performClick();
                return true;
            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public boolean performClick() {
        super.performClick();
        if (selected != NONE) {
            announceForAccessibility(describe(readings.get(selected)));
        }
        return true;
    }

    private void select(float x) {
        int closest = 0;
        for (int i = 1; i < readings.size(); i++) {
            if (Math.abs(getX(i) - x) < Math.abs(getX(closest) - x)) {
                closest = i;
            }
        }
        if (closest != selected) {
            selected = closest;
            invalidate();
        }
    }

    private float getX(int index) {
        float padding = dp(10);
        return readings.size() < 2 ? getWidth() / 2f : padding + index * (getWidth() - 2 * padding) / (readings.size() - 1);
    }

    private float getY(float mgDl) {
        float padding = dp(10);
        return getHeight() - padding - (mgDl - minimum) / Math.max(1, maximum - minimum) * (getHeight() - 2 * padding);
    }

    private Paint createPaint(@ColorRes int color) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(ContextCompat.getColor(getContext(), color));
        return paint;
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
