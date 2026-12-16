package com.faltenreich.diaguard.feature.datetime;

import android.content.Context;
import android.content.res.Configuration;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.joda.time.DateTimeConstants;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Locale;

@RunWith(AndroidJUnit4.class)
public class DateTimeIntervalTest {

    private Context context;

    @Before
    public void setup() {
        Configuration configuration = new Configuration();
        configuration.setLocale(Locale.ENGLISH);
        context = InstrumentationRegistry.getInstrumentation().getTargetContext().createConfigurationContext(configuration);
    }

    @Test
    public void namesTheExactInterval() {
        assertInterval("1 Minute", DateTimeConstants.MILLIS_PER_MINUTE);
        assertInterval("2 Minutes", 2L * DateTimeConstants.MILLIS_PER_MINUTE);
        assertInterval("90 Minutes", 90L * DateTimeConstants.MILLIS_PER_MINUTE);
        assertInterval("2 Hours", 2L * DateTimeConstants.MILLIS_PER_HOUR);
        assertInterval("2 Days", 2L * DateTimeConstants.MILLIS_PER_DAY);
    }

    private void assertInterval(String expected, long intervalInMillis) {
        Assert.assertEquals(expected, DateTimeUtils.parseInterval(context, intervalInMillis));
    }
}
