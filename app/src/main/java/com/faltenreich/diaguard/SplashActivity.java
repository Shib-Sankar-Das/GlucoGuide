package com.faltenreich.diaguard;

import android.annotation.SuppressLint;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.OvershootInterpolator;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;

import com.faltenreich.diaguard.databinding.ActivitySplashBinding;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {

    private static final int DURATION_IN_MILLIS = 900;

    private final Handler handler = new Handler(Looper.getMainLooper());

    @SuppressLint("SourceLockedOrientationActivity")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
        EdgeToEdge.enable(this, SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT));
        ActivitySplashBinding binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.logo.setScaleX(0.8f);
        binding.logo.setScaleY(0.8f);
        binding.logo.animate().scaleX(1).scaleY(1).setDuration(500).setInterpolator(new OvershootInterpolator());
        fadeIn(binding.name, 150);
        fadeIn(binding.slogan, 250);
        handler.postDelayed(this::checkSession, DURATION_IN_MILLIS);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private static void fadeIn(View view, long delayInMillis) {
        view.setAlpha(0);
        view.animate().alpha(1).setStartDelay(delayInMillis).setDuration(350);
    }

    private void checkSession() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            Session.openLogin(this, null);
            return;
        }
        // Detects accounts that have been disabled or deleted. Being offline is fine.
        user.reload().addOnCompleteListener(this, task -> {
            if (task.getException() instanceof FirebaseAuthInvalidUserException) {
                Session.signOut(this);
            } else if (Session.isSignedIn()) {
                Session.openHome(this, () -> { });
            } else {
                Session.openLogin(this, getString(R.string.login_verify));
            }
        });
    }
}
