package com.faltenreich.diaguard;

import android.app.Activity;
import android.content.Intent;

import com.faltenreich.diaguard.shared.networking.FirebaseEmulators;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

/** Entry to and exit from the part of the app that requires an account. */
public final class Session {

    private Session() {
    }

    static boolean isSignedIn() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null && user.isEmailVerified();
    }

    /** Returns false and opens the login if there is no verified user. Call first in onCreate. */
    static boolean require(Activity activity) {
        if (isSignedIn()) {
            return true;
        }
        openLogin(activity, null);
        return false;
    }

    public static void openLogin(Activity activity, String message) {
        Intent intent = new Intent(activity, LoginPage.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        if (message != null) {
            intent.putExtra("text", message);
        }
        activity.startActivity(intent);
        activity.finish();
    }

    /** Opens the home screen, even if online data is unavailable, since the diary works offline. */
    static void openHome(Activity activity, Runnable onReady) {
        DbQuery.loadTestData(whenDone(() ->
            DbQuery.loadUserData(whenDone(() -> {
                if (activity.isFinishing() || activity.isDestroyed()) {
                    return;
                }
                onReady.run();
                activity.startActivity(new Intent(activity, HomeScreenActivity.class));
                activity.finish();
            }))
        ));
    }

    /** Signs out and removes everything that has been loaded for the account from this device. */
    static void signOut(Activity activity) {
        DbQuery.clear();
        User.setEmail(null);
        User.setName(null);
        FirebaseAuth.getInstance().signOut();

        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        googleClient(activity).signOut()
            .continueWithTask(task -> firestore.terminate())
            .continueWithTask(task -> firestore.clearPersistence())
            .addOnCompleteListener(task -> {
                FirebaseEmulators.connectFirestore();
                openLogin(activity, null);
            });
    }

    static GoogleSignInClient googleClient(Activity activity) {
        return GoogleSignIn.getClient(activity, new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(activity.getString(R.string.default_web_client_id))
            .requestEmail()
            .build());
    }

    private static MyCompleteListener whenDone(Runnable runnable) {
        return new MyCompleteListener() {
            @Override
            public void onSuccess() {
                runnable.run();
            }

            @Override
            public void onFailure() {
                runnable.run();
            }
        };
    }
}
