package com.faltenreich.diaguard.feature.calculator;

import android.view.View;
import android.widget.EditText;

import androidx.annotation.IdRes;
import androidx.fragment.app.testing.FragmentScenario;
import androidx.lifecycle.Lifecycle;
import androidx.test.espresso.Espresso;
import androidx.test.espresso.action.ViewActions;
import androidx.test.espresso.assertion.ViewAssertions;
import androidx.test.espresso.matcher.ViewMatchers;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.faltenreich.diaguard.R;
import com.faltenreich.diaguard.test.junit.rule.ApplyAppTheme;
import com.faltenreich.diaguard.test.junit.rule.CleanUpData;

import org.hamcrest.Matcher;
import org.hamcrest.core.AllOf;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.RuleChain;
import org.junit.rules.TestRule;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class CalculatorTest {

    @Rule
    public final TestRule rule = RuleChain
        .outerRule(new ApplyAppTheme())
        .around(new CleanUpData());

    /** All fields once showed the number of the last one, which would have led to a wrong amount of insulin. */
    @Test
    public void recreatingCalculator_shouldKeepEveryNumberInItsField() {
        try (FragmentScenario<CalculatorFragment> scenario =
                 FragmentScenario.launchInContainer(CalculatorFragment.class, null, R.style.AppTheme, Lifecycle.State.RESUMED)) {
            enter(R.id.bloodsugar_current_input, "250");
            enter(R.id.bloodsugar_target_input, "120");
            enter(R.id.correction_input, "40");
            enter(R.id.factor_input, "1");
            enter(R.id.food_input_view, "33");

            scenario.recreate();

            assertText(R.id.bloodsugar_current_input, "250");
            assertText(R.id.bloodsugar_target_input, "120");
            assertText(R.id.correction_input, "40");
            assertText(R.id.factor_input, "1");
            assertText(R.id.food_input_view, "33");
        }
    }

    private static void enter(@IdRes int parent, String text) {
        Espresso.onView(inputOf(parent)).perform(ViewActions.scrollTo(), ViewActions.replaceText(text));
    }

    private static void assertText(@IdRes int parent, String text) {
        Espresso.onView(inputOf(parent)).check(ViewAssertions.matches(ViewMatchers.withText(text)));
    }

    private static Matcher<View> inputOf(@IdRes int parent) {
        return AllOf.allOf(
            ViewMatchers.isDescendantOfA(ViewMatchers.withId(parent)),
            ViewMatchers.isAssignableFrom(EditText.class));
    }
}
