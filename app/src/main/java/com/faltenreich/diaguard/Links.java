package com.faltenreich.diaguard;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.provider.CalendarContract;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.shared.security.SafeLink;

import org.joda.time.DateTime;

/** Opens other apps. The data can come from a catalogue or a scanned code, so it never decides on the kind of action. */
final class Links {

    private Links() {
    }

    /** Shows the number in the phone app, which then has to be dialed by the user. */
    static void call(CareActivity<?> activity, @Nullable String number) {
        if (number == null || number.trim().isEmpty()) {
            activity.showMessage(R.string.error_no_phone);
            return;
        }
        open(activity, new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number.trim(), null)));
    }

    static void mail(CareActivity<?> activity, String address) {
        open(activity, new Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", address, null)));
    }

    static void map(CareActivity<?> activity, @Nullable String... address) {
        StringBuilder query = new StringBuilder();
        for (String part : address) {
            if (part != null && !part.trim().isEmpty()) {
                query.append(query.length() > 0 ? ", " : "").append(part.trim());
            }
        }
        if (query.length() == 0) {
            activity.showMessage(R.string.error_no_address);
            return;
        }
        open(activity, new Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(query.toString()))));
    }

    static void web(CareActivity<?> activity, @Nullable String link) {
        String safeLink = SafeLink.httpsOrNull(link);
        if (safeLink == null) {
            activity.showMessage(R.string.error_no_link);
            return;
        }
        open(activity, new Intent(Intent.ACTION_VIEW, Uri.parse(safeLink)));
    }

    static void share(CareActivity<?> activity, String title, String text) {
        Intent intent = new Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, title)
            .putExtra(Intent.EXTRA_TEXT, text);
        open(activity, Intent.createChooser(intent, title));
    }

    /** Fills a new event of the calendar app, which then has to be saved by the user. */
    static void calendar(CareActivity<?> activity, String title, String location, DateTime start) {
        open(activity, new Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, title)
            .putExtra(CalendarContract.Events.EVENT_LOCATION, location)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start.getMillis())
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start.plusMinutes(30).getMillis()));
    }

    private static void open(CareActivity<?> activity, Intent intent) {
        try {
            activity.startActivity(intent);
        } catch (ActivityNotFoundException exception) {
            activity.showMessage(R.string.error_app_missing);
        }
    }
}
