package com.faltenreich.diaguard.feature.entry.edit;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.Espresso;
import androidx.test.espresso.action.ViewActions;
import androidx.test.espresso.assertion.ViewAssertions;
import androidx.test.espresso.matcher.ViewMatchers;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.faltenreich.diaguard.R;
import com.faltenreich.diaguard.feature.entry.edit.measurement.EntryEditMeasurementTestUtils;
import com.faltenreich.diaguard.feature.navigation.MainActivity;
import com.faltenreich.diaguard.shared.data.database.dao.EntryDao;
import com.faltenreich.diaguard.shared.data.database.entity.BloodSugar;
import com.faltenreich.diaguard.shared.data.database.entity.Category;
import com.faltenreich.diaguard.shared.data.database.entity.Entry;
import com.faltenreich.diaguard.shared.data.database.entity.Measurement;
import com.faltenreich.diaguard.test.junit.rule.ApplyAppTheme;
import com.faltenreich.diaguard.test.junit.rule.CleanUpData;

import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.RuleChain;
import org.junit.rules.TestRule;
import org.junit.runner.RunWith;

import java.util.List;

@RunWith(AndroidJUnit4.class)
public class EntryEditRecreationTest {

    @Rule
    public final TestRule rule = RuleChain
        .outerRule(new ApplyAppTheme())
        .around(new CleanUpData());

    /** The system recreates the page, for example after the language has been changed or while another app was open. */
    @Test
    public void recreatingForm_shouldKeepAndStoreInput() {
        long countBefore = EntryDao.getInstance().getAll().size();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            Espresso.onView(ViewMatchers.withId(R.id.fab_primary))
                .perform(ViewActions.click());
            Espresso.onView(ViewMatchers.withId(R.id.note_input))
                .perform(ViewActions.scrollTo(), ViewActions.replaceText("Recreated"));
            EntryEditMeasurementTestUtils.addCategory(Category.BLOODSUGAR);
            Espresso.onView(ViewMatchers.withId(R.id.edit_text))
                .perform(ViewActions.replaceText("123"));

            scenario.recreate();

            Espresso.onView(ViewMatchers.withId(R.id.note_input))
                .check(ViewAssertions.matches(ViewMatchers.withText("Recreated")));
            Espresso.onView(ViewMatchers.withId(R.id.edit_text))
                .check(ViewAssertions.matches(ViewMatchers.withText("123")));
            Espresso.onView(ViewMatchers.withId(R.id.fab_primary))
                .perform(ViewActions.click());
            Espresso.onView(ViewMatchers.withId(R.id.note_input))
                .check(ViewAssertions.doesNotExist());
        }
        List<Entry> entries = EntryDao.getInstance().getAll();
        Assert.assertEquals(countBefore + 1, entries.size());
        for (Entry entry : entries) {
            if ("Recreated".equals(entry.getNote())) {
                List<Measurement> measurements = EntryDao.getInstance().getMeasurements(entry);
                Assert.assertEquals(1, measurements.size());
                Assert.assertEquals(123, ((BloodSugar) measurements.get(0)).getMgDl(), 0);
                return;
            }
        }
        Assert.fail("Entry has not been stored");
    }
}
