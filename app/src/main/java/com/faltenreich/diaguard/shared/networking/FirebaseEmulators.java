package com.faltenreich.diaguard.shared.networking;

import com.faltenreich.diaguard.BuildConfig;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Points debug builds to the local Firebase emulators, so that testing never touches production data.
 * Enable with: ./gradlew installStoreDebug -PfirebaseEmulatorHost=10.0.2.2
 */
public final class FirebaseEmulators {

    private FirebaseEmulators() {
    }

    public static void connectAuth() {
        if (isEnabled()) {
            FirebaseAuth.getInstance().useEmulator(BuildConfig.FIREBASE_EMULATOR_HOST, 9099);
        }
    }

    /** Must be called for every new instance, for example after the previous one has been terminated. */
    public static void connectFirestore() {
        if (isEnabled()) {
            FirebaseFirestore.getInstance().useEmulator(BuildConfig.FIREBASE_EMULATOR_HOST, 8080);
        }
    }

    private static boolean isEnabled() {
        return BuildConfig.DEBUG && !BuildConfig.FIREBASE_EMULATOR_HOST.isEmpty();
    }
}
