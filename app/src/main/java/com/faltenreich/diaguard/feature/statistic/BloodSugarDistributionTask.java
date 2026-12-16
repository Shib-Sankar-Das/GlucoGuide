package com.faltenreich.diaguard.feature.statistic;

import android.content.Context;

import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;

import com.faltenreich.diaguard.R;
import com.faltenreich.diaguard.feature.preference.data.PreferenceStore;
import com.faltenreich.diaguard.shared.data.database.dao.EntryDao;
import com.faltenreich.diaguard.feature.datetime.TimeSpan;
import com.faltenreich.diaguard.shared.data.async.BaseAsyncTask;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;

import org.joda.time.DateTime;
import org.joda.time.Interval;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by Faltenreich on 16.03.2016.
 */

public class BloodSugarDistributionTask extends BaseAsyncTask<Void, Void, PieData> {

    private final TimeSpan timeSpan;

    public BloodSugarDistributionTask(Context context, TimeSpan timeSpan, OnAsyncProgressListener<PieData> onAsyncProgressListener) {
        super(context, onAsyncProgressListener);
        this.timeSpan = timeSpan;
    }

    @Override
    protected PieData doInBackground(Void... params) {
        List<PieEntry> entries = new ArrayList<>();

        float limitHypo = PreferenceStore.getInstance().getLimitHypoglycemia();
        float limitHyper = PreferenceStore.getInstance().getLimitHyperglycemia();

        Interval interval = timeSpan.getInterval(DateTime.now(), -1);
        long targetCount = EntryDao.getInstance().countBetween(interval.getStart(), interval.getEnd(), limitHypo,  limitHyper);
        long hypoCount = EntryDao.getInstance().countBelow(interval.getStart(), interval.getEnd(), limitHypo);
        long hyperCount = EntryDao.getInstance().countAbove(interval.getStart(), interval.getEnd(), limitHyper);

        long totalCount = targetCount + hypoCount + hyperCount;
        List<Integer> colors = new ArrayList<>();

        if (targetCount > 0) {
            entries.add(new PieEntry(targetCount, getLabel(R.string.target_area, targetCount, totalCount), entries.size()));
            colors.add(ContextCompat.getColor(getContext(), R.color.value_target));
        }

        if (hypoCount > 0) {
            entries.add(new PieEntry(hypoCount, getLabel(R.string.hypo, hypoCount, totalCount), entries.size()));
            colors.add(ContextCompat.getColor(getContext(), R.color.value_low));
        }

        if (hyperCount > 0) {
            entries.add(new PieEntry(hyperCount, getLabel(R.string.hyper, hyperCount, totalCount), entries.size()));
            colors.add(ContextCompat.getColor(getContext(), R.color.value_high));
        }

        PieDataSet dataSet = new PieDataSet(entries, null);
        dataSet.setColors(colors);
        // The shares are part of the legend, since they would overlap within small slices
        dataSet.setDrawValues(false);

        return new PieData(dataSet);
    }

    private String getLabel(@StringRes int title, long count, long totalCount) {
        return getContext().getString(title) + " " + getShare(count, totalCount);
    }

    static String getShare(long count, long totalCount) {
        long percent = Math.round(100d * count / totalCount);
        return percent == 0 ? "<1%" : percent + "%";
    }
}