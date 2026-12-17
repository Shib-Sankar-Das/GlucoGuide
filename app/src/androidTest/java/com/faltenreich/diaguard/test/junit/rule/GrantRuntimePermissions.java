package com.faltenreich.diaguard.test.junit.rule;

import android.Manifest;
import android.os.Build;
import android.os.ParcelFileDescriptor;

import androidx.test.platform.app.InstrumentationRegistry;

import com.faltenreich.diaguard.BuildConfig;

import java.io.IOException;
import java.io.InputStream;

public class GrantRuntimePermissions extends TestRule {

    @Override
    public void applyBeforeTest() {
        if (android.os.Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            // Exports and backups are stored in a public directory. Android only allows writing together with reading.
            // Users grant both at once, because they belong to the same group.
            run("pm grant " + BuildConfig.APPLICATION_ID + " " + Manifest.permission.READ_EXTERNAL_STORAGE);
            run("pm grant " + BuildConfig.APPLICATION_ID + " " + Manifest.permission.WRITE_EXTERNAL_STORAGE);
        }
        if (android.os.Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            InstrumentationRegistry.getInstrumentation().getUiAutomation().grantRuntimePermission(
                BuildConfig.APPLICATION_ID,
                Manifest.permission.POST_NOTIFICATIONS);
        }
        if (android.os.Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Otherwise the app asks for it as soon as a reminder has been set
            run("appops set " + BuildConfig.APPLICATION_ID + " SCHEDULE_EXACT_ALARM allow");
        }
    }

    private void run(String command) {
        ParcelFileDescriptor output = InstrumentationRegistry.getInstrumentation().getUiAutomation().executeShellCommand(command);
        try (InputStream stream = new ParcelFileDescriptor.AutoCloseInputStream(output)) {
            // The command has finished at the end of its output
            while (stream.read() != -1);
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }

    @Override
    public void applyAfterTest() {

    }
}
