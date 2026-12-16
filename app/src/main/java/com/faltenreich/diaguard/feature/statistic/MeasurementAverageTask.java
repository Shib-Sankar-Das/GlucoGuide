package com.faltenreich.diaguard.feature.statistic;

import android.content.Context;
import android.graphics.Color;
import android.util.Log;

import androidx.core.content.ContextCompat;

import com.faltenreich.diaguard.R;
import com.faltenreich.diaguard.feature.datetime.DateTimeUtils;
import com.faltenreich.diaguard.feature.preference.data.PreferenceStore;
import com.faltenreich.diaguard.shared.data.database.dao.MeasurementDao;
import com.faltenreich.diaguard.shared.data.database.entity.Category;
import com.faltenreich.diaguard.shared.data.database.entity.Measurement;
import com.faltenreich.diaguard.shared.view.chart.ChartUtils;
import com.faltenreich.diaguard.shared.data.primitive.FloatUtils;
import com.faltenreich.diaguard.feature.datetime.TimeSpan;
import com.faltenreich.diaguard.shared.data.async.BaseAsyncTask;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet;

import org.joda.time.DateTime;
import org.joda.time.Interval;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by Faltenreich on 16.03.2016.
 */

public class MeasurementAverageTask extends BaseAsyncTask<Void, Void, LineData> {

    private static final String TAG = MeasurementAverageTask.class.getSimpleName();
    private static final float CIRCLE_RADIUS = 5;

    private final Category category;
    private final TimeSpan timeSpan;
    private final int[] dataSetColors;
    private final boolean forceDrawing;
    private final boolean fillDrawing;

    public MeasurementAverageTask(
        Context context,
        Category category,
        TimeSpan timeSpan,
        boolean forceDrawing,
        boolean fillDrawing,
        OnAsyncProgressListener<LineData> onAsyncProgressListener
    ) {
        super(context, onAsyncProgressListener);
        this.category = category;
        this.timeSpan = timeSpan;
        this.forceDrawing = forceDrawing;
        this.fillDrawing = fillDrawing;
        this.dataSetColors = new int[] {
            ContextCompat.getColor(context, R.color.primary),
            ContextCompat.getColor(context, R.color.care_teal)
        };
    }

    @Override
    protected LineData doInBackground(Void... params) {
        // Every value of a measurement has its own line, for example the systolic and diastolic blood pressure
        List<List<Entry>> lines = new ArrayList<>();

        DateTime endDateTime = DateTimeUtils.atEndOfDay(DateTime.now());
        DateTime startDateTime = timeSpan.getInterval(endDateTime, -1).getStart();
        startDateTime = startDateTime.withTimeAtStartOfDay();

        int index = 0;
        float highestValue = 0;
        DateTime intervalStart = startDateTime;
        while (!intervalStart.isAfter(endDateTime)) {
            DateTime nextStart = timeSpan.getStep(intervalStart, 1);
            // The current week or month is not over yet, so only its past days may count for the average per day
            DateTime intervalEnd = nextStart.isAfter(endDateTime) ? endDateTime : nextStart.minusMillis(1);
            Measurement measurement = MeasurementDao
                .getInstance(category.toClass())
                .getAvgMeasurement(category, new Interval(intervalStart, intervalEnd));
            if (measurement != null) {
                float[] values = category.stackValues()
                    ? new float[] { sum(measurement.getValues()) }
                    : measurement.getValues();
                for (int line = 0; line < values.length; line++) {
                    if (lines.size() <= line) {
                        lines.add(new ArrayList<>());
                    }
                    float avg = values[line];
                    if (FloatUtils.isValid(avg) && avg > 0) {
                        float yValue = PreferenceStore.getInstance().formatDefaultToCustomUnit(category, avg);
                        lines.get(line).add(new Entry(index, yValue));
                        if (yValue > highestValue) {
                            highestValue = yValue;
                        }
                    }
                }
            }
            intervalStart = nextStart;
            index++;
        }

        ArrayList<ILineDataSet> dataSets = new ArrayList<>();
        // An area would cover the lines below it
        boolean isFilled = fillDrawing && lines.size() == 1;
        for (int line = 0; line < lines.size(); line++) {
            List<Entry> entries = lines.get(line);
            if (entries.isEmpty()) {
                continue;
            }
            int dataSetColor = dataSetColors[line % dataSetColors.length];
            LineDataSet dataSet = new LineDataSet(entries, getLabel(line));
            dataSet.setColor(dataSetColor);
            dataSet.setLineWidth(isFilled ? 0 : ChartUtils.LINE_WIDTH);
            dataSet.setCircleColor(dataSetColor);
            dataSet.setCircleRadius(CIRCLE_RADIUS);
            dataSet.setDrawCircles(entries.size() <= 1);
            dataSet.setDrawValues(false);
            dataSet.setDrawFilled(isFilled);
            dataSet.setFillColor(dataSetColor);
            dataSets.add(dataSet);
        }

        // Workaround to set visible area
        if (forceDrawing) {
            if (category == Category.BLOODSUGAR) {
                float targetValue = PreferenceStore.getInstance().
                        formatDefaultToCustomUnit(Category.BLOODSUGAR,
                                PreferenceStore.getInstance().getTargetValue());
                targetValue = targetValue * 2;
                if (highestValue == 0 || highestValue < targetValue) {
                    highestValue = targetValue;
                }
            }
            List<com.github.mikephil.charting.data.Entry> entriesMaximum = new ArrayList<>();
            entriesMaximum.add(new com.github.mikephil.charting.data.Entry(-1, highestValue));
            LineDataSet dataSetMaximum = new LineDataSet(entriesMaximum, "Fake");
            dataSetMaximum.setColor(Color.TRANSPARENT);
            dataSets.add(dataSetMaximum);
        }

        try {
            return new LineData(dataSets);
        } catch (IllegalArgumentException exception) {
            Log.e(TAG, exception.getMessage());
            return null;
        }
    }

    private String getLabel(int line) {
        if (category == Category.PRESSURE) {
            return getContext().getString(line == 0 ? R.string.systolic : R.string.diastolic);
        }
        return getContext().getString(category.getStringResId());
    }

    private static float sum(float[] values) {
        float sum = 0;
        for (float value : values) {
            sum += value;
        }
        return sum;
    }
}