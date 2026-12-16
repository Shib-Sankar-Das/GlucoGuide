package com.faltenreich.diaguard;

import android.app.ActivityManager;
import android.app.Dialog;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.faltenreich.diaguard.feature.navigation.MainActivity;
import com.faltenreich.diaguard.shared.security.DiaryAccess;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class HomeScreenActivity extends AppCompatActivity {

    public static final String EXTRA_DIARY_LOCKED = "diary_locked";

    private CardView AI, tracker, food, doc;
    private Dialog dialog;
    private Button logout;
    private TextView name , email;
    private ImageView close, user;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.require(this)) {
            return;
        }
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_home_screen);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        this.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);

        AI = findViewById(R.id.homecard1);
        tracker = findViewById(R.id.homecard2);
        food = findViewById(R.id.homecard3);
        doc = findViewById(R.id.homecard4);
        user = findViewById(R.id.user);

        dialog = new Dialog(HomeScreenActivity.this);
        dialog.setContentView(R.layout.custom_dialog_box);
        dialog.getWindow().setLayout(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dialog.getWindow().setBackgroundDrawable(getDrawable(R.drawable.dialog_bg));
        dialog.setCancelable(false);

        logout = dialog.findViewById(R.id.logoutB);
        name = dialog.findViewById(R.id.name);
        email = dialog.findViewById(R.id.email);
        close = dialog.findViewById(R.id.cross);

        FirebaseUser account = FirebaseAuth.getInstance().getCurrentUser();
        name.setText(User.getName() != null ? User.getName() : account.getDisplayName());
        email.setText(User.getEmail() != null ? User.getEmail() : account.getEmail());

        if (getIntent().getBooleanExtra(EXTRA_DIARY_LOCKED, false)) {
            showDiaryLocked();
        }

        AI.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(HomeScreenActivity.this, PradictorActivity.class);
                startActivity(intent);
            }
        });

        tracker.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (DiaryAccess.check(HomeScreenActivity.this) == DiaryAccess.Result.OTHER_ACCOUNT) {
                    showDiaryLocked();
                } else {
                    startActivity(new Intent(HomeScreenActivity.this, MainActivity.class));
                }
            }
        });

        food.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(HomeScreenActivity.this, NutritionActivity.class);
                startActivity(intent);
            }
        });

        doc.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                Intent intent = new Intent(HomeScreenActivity.this, MedicineActivity.class);
                startActivity(intent);
            }
        });

        logout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                logout.setEnabled(false);
                Session.signOut(HomeScreenActivity.this);
            }
        });

        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                dialog.dismiss();
            }
        });

        user.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                dialog.show();
            }
        });
    }

    /** The diary is stored on this device and may only be opened by the account it belongs to. */
    private void showDiaryLocked() {
        new AlertDialog.Builder(this)
                .setTitle("Diary belongs to another account")
                .setMessage("The diary on this device was created with another account. Log in with that account to open it."
                        + "\n\nYou can also erase it and start your own. This permanently deletes all entries on this device"
                        + " and closes the app.")
                .setPositiveButton(android.R.string.cancel, null)
                .setNegativeButton("Erase diary", (dialog, which) ->
                        ((ActivityManager) getSystemService(ACTIVITY_SERVICE)).clearApplicationUserData())
                .show();
    }
}
