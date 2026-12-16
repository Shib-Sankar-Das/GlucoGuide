package com.faltenreich.diaguard.feature.export.job.date;

import com.faltenreich.diaguard.feature.datetime.DateTimeUtils;

import org.joda.time.DateTime;
import org.joda.time.Days;

public class DemoDateStrategy implements DateStrategy {

    private final DateTime maxDate;

    public DemoDateStrategy(DateTime maxDate) {
        this.maxDate = maxDate;
    }

    @Override
    public DateTime convertDate(DateTime origin) {
        int differenceInDays = Days.daysBetween(origin.withTimeAtStartOfDay(), maxDate.withTimeAtStartOfDay()).getDays();
        return DateTimeUtils.withTime(DateTime.now().minusDays(differenceInDays), origin.toLocalTime());
    }
}
