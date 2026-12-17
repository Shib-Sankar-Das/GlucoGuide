package com.faltenreich.diaguard.feature.entry.edit;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.Espresso;
import androidx.test.espresso.action.ViewActions;
import androidx.test.espresso.assertion.ViewAssertions;
import androidx.test.espresso.matcher.RootMatchers;
import androidx.test.espresso.matcher.ViewMatchers;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.faltenreich.diaguard.R;
import com.faltenreich.diaguard.feature.navigation.MainActivity;
import com.faltenreich.diaguard.test.junit.rule.ApplyAppTheme;
import com.faltenreich.diaguard.test.junit.rule.CleanUpData;
import com.faltenreich.diaguard.test.junit.rule.GrantRuntimePermissions;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestRule;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class EntryEditAlarmTest {

    @Rule public final ApplyAppTheme applyAppTheme = new ApplyAppTheme();
    @Rule public final TestRule dataCleanUp = new CleanUpData();
    @Rule public final TestRule grantRuntimePermissions = new GrantRuntimePermissions();

    @Before
    public void setup() {
        ActivityScenario.launch(MainActivity.class);
        Espresso.onView(ViewMatchers.withId(R.id.fab_primary))
            .perform(ViewActions.click());
    }

    @Test
    public void clickingAlarmButton_shouldOpenNumberPicker() {
        openPicker();
        Espresso.onView(ViewMatchers.withId(R.id.input))
            .inRoot(RootMatchers.isDialog())
            .check(ViewAssertions.matches(ViewMatchers.isDisplayed()));
        Espresso.onView(ViewMatchers.withText(R.string.ok))
            .inRoot(RootMatchers.isDialog())
            .check(ViewAssertions.matches(ViewMatchers.isNotEnabled()));
    }

    @Test
    public void pickingNumber_shouldUpdateEntryForm() {
        openPicker();
        enter("12");
        Espresso.onView(ViewMatchers.withText(R.string.ok))
            .inRoot(RootMatchers.isDialog())
            .perform(ViewActions.click());
        Espresso.onView(ViewMatchers.withId(R.id.alarm_button))
            .check(ViewAssertions.matches(ViewMatchers.withText("Reminder in 12 Minutes")));
    }

    @Test
    public void enteringTooManyMinutes_shouldNotBeAllowed() {
        openPicker();
        enter("99999");
        Espresso.onView(ViewMatchers.withText(R.string.ok))
            .inRoot(RootMatchers.isDialog())
            .check(ViewAssertions.matches(ViewMatchers.isNotEnabled()));
    }

    private static void openPicker() {
        Espresso.onView(ViewMatchers.withId(R.id.alarm_button))
            .perform(ViewActions.scrollTo(), ViewActions.click());
    }

    private static void enter(String number) {
        Espresso.onView(ViewMatchers.withId(R.id.input))
            .inRoot(RootMatchers.isDialog())
            // The dialog moves as soon as the keyboard appears
            .perform(ViewActions.replaceText(number), ViewActions.closeSoftKeyboard());
    }
}
