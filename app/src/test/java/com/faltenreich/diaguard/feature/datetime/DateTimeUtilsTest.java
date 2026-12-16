package com.faltenreich.diaguard.feature.datetime;

import org.joda.time.DateTime;
import org.joda.time.DateTimeZone;
import org.joda.time.LocalDate;
import org.joda.time.LocalDateTime;
import org.joda.time.LocalTime;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;

public class DateTimeUtilsTest {

    private final DateTimeZone timeZone = DateTimeZone.getDefault();

    @After
    public void restoreTimeZone() {
        DateTimeZone.setDefault(timeZone);
    }

    @Test
    public void datePickerKeepsTheDayInEveryTimeZone() {
        for (String id : new String[] { "Pacific/Kiritimati", "Asia/Kolkata", "UTC", "America/Los_Angeles", "Pacific/Pago_Pago" }) {
            DateTimeZone.setDefault(DateTimeZone.forID(id));
            for (int hour : new int[] { 0, 5, 12, 23 }) {
                DateTime dateTime = new DateTime(2026, 12, 17, hour, 30);
                long millis = DateTimeUtils.toPicker(dateTime);
                Assert.assertEquals(id, new LocalDate(2026, 12, 17), new LocalDate(millis, DateTimeZone.UTC));
                Assert.assertEquals(id, new LocalDate(2026, 12, 17), DateTimeUtils.fromPicker(millis).toLocalDate());
            }
        }
    }

    @Test
    public void timesThatAreSkippedByTheClocksAreMoved() {
        DateTimeZone berlin = DateTimeZone.forID("Europe/Berlin");
        DateTime date = new DateTime(2026, 3, 29, 12, 0, berlin);
        Assert.assertEquals(
            new LocalDateTime(2026, 3, 29, 3, 30),
            DateTimeUtils.withTime(date, new LocalTime(2, 30)).toLocalDateTime());
        Assert.assertEquals(
            new LocalDateTime(2026, 3, 29, 1, 30),
            DateTimeUtils.withTime(date, new LocalTime(1, 30)).toLocalDateTime());
    }

    @Test
    public void calculatesQuarterCorrectly() {
        DateTime dateTime = new DateTime(2026, 1, 15, 12, 0);
        DateTime startOfQuarter = DateTimeUtils.withStartOfQuarter(dateTime.withMonthOfYear(2));
        Assert.assertEquals(1, startOfQuarter.monthOfYear().get());

        startOfQuarter = DateTimeUtils.withStartOfQuarter(dateTime.withMonthOfYear(5));
        Assert.assertEquals(4, startOfQuarter.monthOfYear().get());

        startOfQuarter = DateTimeUtils.withStartOfQuarter(dateTime.withMonthOfYear(8));
        Assert.assertEquals(7, startOfQuarter.monthOfYear().get());

        startOfQuarter = DateTimeUtils.withStartOfQuarter(dateTime.withMonthOfYear(11));
        Assert.assertEquals(10, startOfQuarter.monthOfYear().get());
    }
}
