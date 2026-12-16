package com.faltenreich.diaguard.feature.timeline;

import androidx.fragment.app.testing.FragmentScenario;
import androidx.lifecycle.Lifecycle;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.viewpager.widget.ViewPager;

import com.faltenreich.diaguard.R;
import com.faltenreich.diaguard.test.junit.rule.ApplyAppTheme;
import com.faltenreich.diaguard.test.junit.rule.CleanUpData;
import com.faltenreich.diaguard.test.junit.rule.MockImageLoader;

import org.joda.time.DateTime;
import org.joda.time.LocalDate;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.RuleChain;
import org.junit.rules.TestRule;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class TimelineRecreationTest {

    @Rule
    public final TestRule rule = RuleChain
        .outerRule(new ApplyAppTheme())
        .around(new CleanUpData())
        .around(new MockImageLoader());

    @Test
    public void recreatingTimeline_shouldKeepTheDayOfTitleAndChart() {
        DateTime day = DateTime.now().minusDays(5).withTimeAtStartOfDay();
        try (FragmentScenario<TimelineFragment> scenario =
                 FragmentScenario.launchInContainer(TimelineFragment.class, null, R.style.AppTheme, Lifecycle.State.STARTED)) {
            String[] title = new String[1];
            scenario.onFragment(fragment -> {
                fragment.goToDay(day);
                title[0] = fragment.getToolbarProperties().getTitle();
                assertDay(fragment, day.toLocalDate());
            });

            scenario.recreate();

            scenario.onFragment(fragment -> {
                Assert.assertEquals(title[0], fragment.getToolbarProperties().getTitle());
                assertDay(fragment, day.toLocalDate());
            });
        }
    }

    private static void assertDay(TimelineFragment fragment, LocalDate day) {
        ViewPager viewPager = fragment.requireView().findViewById(R.id.view_pager);
        TimelinePagerAdapter adapter = (TimelinePagerAdapter) viewPager.getAdapter();
        Assert.assertNotNull(adapter);
        Assert.assertEquals(adapter.getMiddle(), viewPager.getCurrentItem());
        Assert.assertEquals(day.minusDays(1), adapter.getFragment(0).getDay().toLocalDate());
        Assert.assertEquals(day, adapter.getFragment(1).getDay().toLocalDate());
        Assert.assertEquals(day.plusDays(1), adapter.getFragment(2).getDay().toLocalDate());
    }
}
