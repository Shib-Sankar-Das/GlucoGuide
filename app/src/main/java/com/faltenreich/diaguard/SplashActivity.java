package com.faltenreich.diaguard;

import android.content.pm.ActivityInfo;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;

public class SplashActivity extends AppCompatActivity {

    private TextView App_name;
    private FirebaseAuth mAuth1;
    private final Handler handler = new Handler(Looper.getMainLooper());


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_splash);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        this.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);

        App_name = findViewById(R.id.App_name);
        Typeface typeface = ResourcesCompat.getFont(this,R.font.mouldy);
        App_name.setTypeface(typeface);

        Animation anim = AnimationUtils.loadAnimation(this,R.anim.myanim);
        App_name.setAnimation(anim);

        mAuth1 = FirebaseAuth.getInstance();

        handler.postDelayed(this::checkSession, 3000);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void checkSession()
    {
        FirebaseUser user = mAuth1.getCurrentUser();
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
                Session.openLogin(this, "Please verify your email address");
            }
        });
    }
}
