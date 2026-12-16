package com.faltenreich.diaguard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.joda.time.DateTime;
import org.joda.time.LocalDate;
import org.junit.Test;

import java.util.Locale;

public class ScheduleTest {

    @Test
    public void appointmentsAreReadAsTheyAreStored() {
        LocalDate date = new LocalDate(2026, 3, 5);
        assertEquals("5/3/2026", Schedule.formatAppointmentDate(date));
        assertEquals("09:05", Schedule.formatTime(9, 5));
        assertEquals(
            new DateTime(2026, 3, 5, 9, 5),
            Schedule.parse(Schedule.formatAppointmentDate(date), Schedule.formatTime(9, 5)));
        // Format of previous versions
        assertEquals(new DateTime(2026, 3, 5, 9, 5), Schedule.parse("05/03/2026", "9:5"));
    }

    @Test
    public void unknownAppointmentsAreSkipped() {
        assertNull(Schedule.parse(null));
        assertNull(Schedule.parse(null, "09:00"));
        assertNull(Schedule.parse("5/3/2026", null));
        assertNull(Schedule.parse("31/2/2026", "09:00"));
        assertNull(Schedule.parse("tomorrow", "09:00"));
    }

    @Test
    public void deliveriesAreDescribedInTheLanguageOfTheUser() {
        String delivery = Schedule.formatDelivery(new LocalDate(2026, 12, 20), 9);
        assertEquals("2026-12-20 09:00-12:00", delivery);
        assertEquals("Sun, 20 Dec, 09:00–12:00", Schedule.describeDelivery(delivery, Locale.ENGLISH));
        assertTrue(Schedule.describeDelivery(delivery, Locale.GERMAN).startsWith("So"));
    }

    @Test
    public void deliveriesOfPreviousVersionsStayUnchanged() {
        assertEquals("Tomorrow at noon", Schedule.describeDelivery("Tomorrow at noon", Locale.ENGLISH));
        assertEquals("2026-13-45 09:00-12:00", Schedule.describeDelivery("2026-13-45 09:00-12:00", Locale.ENGLISH));
        assertEquals("", Schedule.describeDelivery(null, Locale.ENGLISH));
    }

    @Test
    public void deliveriesNeedAnHour() {
        LocalDate today = new LocalDate(2026, 12, 17);
        assertTrue(Schedule.isDeliveryPossible(today, 12, today.toDateTimeAtStartOfDay().withTime(10, 59, 0, 0)));
        assertFalse(Schedule.isDeliveryPossible(today, 12, today.toDateTimeAtStartOfDay().withTime(11, 0, 0, 0)));
        assertTrue(Schedule.isDeliveryPossible(today.plusDays(1), 9, today.toDateTimeAtStartOfDay().withTime(23, 0, 0, 0)));
        assertFalse(Schedule.isDeliveryPossible(today.minusDays(1), 18, today.toDateTimeAtStartOfDay()));
    }

    @Test
    public void daysAreCountedByTheCalendar() {
        DateTime now = new DateTime(2026, 12, 17, 23, 0);
        assertEquals(0, Schedule.daysUntil(new DateTime(2026, 12, 17, 8, 0), now));
        assertEquals(1, Schedule.daysUntil(new DateTime(2026, 12, 18, 1, 0), now));
        assertEquals(-1, Schedule.daysUntil(new DateTime(2026, 12, 16, 23, 30), now));
    }
}
