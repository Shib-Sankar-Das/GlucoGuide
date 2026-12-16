package com.faltenreich.diaguard.feature.statistic;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class BloodSugarDistributionTaskTest {

    @Test
    public void sharesAreRounded() {
        assertEquals("100%", BloodSugarDistributionTask.getShare(5, 5));
        assertEquals("67%", BloodSugarDistributionTask.getShare(2, 3));
        assertEquals("33%", BloodSugarDistributionTask.getShare(1, 3));
        assertEquals("4%", BloodSugarDistributionTask.getShare(1, 28));
    }

    @Test
    public void rareValuesAreNotShownAsZero() {
        assertEquals("<1%", BloodSugarDistributionTask.getShare(1, 1000));
    }
}
