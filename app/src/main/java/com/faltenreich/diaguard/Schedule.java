package com.faltenreich.diaguard;

import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import org.joda.time.DateTime;
import org.joda.time.Days;
import org.joda.time.LocalDate;
import org.joda.time.format.DateTimeFormat;
import org.joda.time.format.DateTimeFormatter;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Dates of appointments and deliveries, which are stored as text. */
final class Schedule {

    /** Start of the time slots for a delivery, each of them is three hours long */
    static final int[] DELIVERY_HOURS = { 9, 12, 15, 18 };
    private static final int DELIVERY_DURATION_IN_HOURS = 3;

    private static final DateTimeFormatter APPOINTMENT = DateTimeFormat.forPattern("d/M/yyyy H:m").withLocale(Locale.ROOT);
    private static final DateTimeFormatter APPOINTMENT_DATE = DateTimeFormat.forPattern("d/M/yyyy").withLocale(Locale.ROOT);
    private static final DateTimeFormatter DELIVERY_DATE = DateTimeFormat.forPattern("yyyy-MM-dd").withLocale(Locale.ROOT);
    private static final Pattern DELIVERY = Pattern.compile("(\\d{4}-\\d{2}-\\d{2}) (\\d{2}:\\d{2})-(\\d{2}:\\d{2})");

    private Schedule() {
    }

    /** Returns null if the date has been stored in an unknown format. */
    @Nullable
    static DateTime parse(@Nullable AppointmentModel appointment) {
        return appointment != null ? parse(appointment.getDate(), appointment.getTime()) : null;
    }

    @Nullable
    @VisibleForTesting
    static DateTime parse(@Nullable String date, @Nullable String time) {
        if (date == null || time == null) {
            return null;
        }
        try {
            return APPOINTMENT.parseDateTime(date.trim() + " " + time.trim());
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    static String formatAppointmentDate(LocalDate date) {
        return APPOINTMENT_DATE.print(date);
    }

    static String formatTime(int hour, int minute) {
        return String.format(Locale.ROOT, "%02d:%02d", hour, minute);
    }

    static String formatDelivery(LocalDate date, int startHour) {
        return DELIVERY_DATE.print(date) + " " + formatTime(startHour, 0) + "-" + formatTime(startHour + DELIVERY_DURATION_IN_HOURS, 0);
    }

    static String describeSlot(int startHour) {
        return formatTime(startHour, 0) + "–" + formatTime(startHour + DELIVERY_DURATION_IN_HOURS, 0);
    }

    /** A delivery has to be ordered at least one hour before its time slot starts. */
    static boolean isDeliveryPossible(LocalDate date, int startHour, DateTime now) {
        return date.toDateTimeAtStartOfDay().withHourOfDay(startHour).isAfter(now.plusHours(1));
    }

    /** Orders of previous versions contain whatever has been entered as date, so it is returned unchanged. */
    static String describeDelivery(@Nullable String delivery, Locale locale) {
        Matcher matcher = DELIVERY.matcher(delivery != null ? delivery.trim() : "");
        if (!matcher.matches()) {
            return delivery != null ? delivery : "";
        }
        try {
            LocalDate date = DELIVERY_DATE.parseLocalDate(matcher.group(1));
            return describeDate(date, locale) + ", " + matcher.group(2) + "–" + matcher.group(3);
        } catch (IllegalArgumentException exception) {
            return delivery;
        }
    }

    /** For example "Sun, 20 Dec" */
    static String describeDate(LocalDate date, Locale locale) {
        return DateTimeFormat.forPattern("EEE, d MMM").withLocale(locale).print(date);
    }

    /** Returns 0 for today, 1 for tomorrow and a negative number for the past. */
    static int daysUntil(DateTime date, DateTime now) {
        return Days.daysBetween(now.toLocalDate(), date.toLocalDate()).getDays();
    }
}
