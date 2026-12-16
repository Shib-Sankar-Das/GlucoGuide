package com.faltenreich.diaguard.test;

import android.app.Application;

import androidx.test.runner.AndroidJUnitRunner;

import com.faltenreich.diaguard.shared.security.DiaryAccess;

/** Opens the diary without an account, since the tests run offline. */
public class TestRunner extends AndroidJUnitRunner {

    @Override
    public void callApplicationOnCreate(Application app) {
        DiaryAccess.setAccountProvider(() -> "test");
        super.callApplicationOnCreate(app);
    }
}
