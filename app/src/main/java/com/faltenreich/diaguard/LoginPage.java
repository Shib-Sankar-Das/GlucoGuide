package com.faltenreich.diaguard;

import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.faltenreich.diaguard.shared.security.InputValidator;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.common.api.ApiException;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

public class LoginPage extends AppCompatActivity {

    private static final int RC_SIGN_IN = 104;

    private EditText email, pass;
    private FirebaseAuth mAuth;
    private Dialog progressDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login_page);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        email = findViewById(R.id.email);
        pass = findViewById(R.id.pass);

        progressDialog = new Dialog(this);
        progressDialog.setContentView(R.layout.dialog_progress);
        progressDialog.setCancelable(false);
        progressDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        TextView dialogText = progressDialog.findViewById(R.id.dialog_text);
        dialogText.setText("Signing In...");

        mAuth = FirebaseAuth.getInstance();

        String message = getIntent().getStringExtra("text");
        if (message != null) {
            showMessage(message);
        }

        findViewById(R.id.loginB).setOnClickListener(view -> {
            if (validateData()) {
                login();
            }
        });
        findViewById(R.id.forgot_pass).setOnClickListener(view -> resetPassword());
        findViewById(R.id.signupb).setOnClickListener(view -> {
            startActivity(new Intent(this, SignUpActivity.class));
            finish();
        });
        findViewById(R.id.googleB).setOnClickListener(view ->
            startActivityForResult(Session.googleClient(this).getSignInIntent(), RC_SIGN_IN));
    }

    @Override
    protected void onDestroy() {
        progressDialog.dismiss();
        super.onDestroy();
    }

    private String getEmail() {
        return email.getText().toString().trim();
    }

    private boolean validateData() {
        if (!InputValidator.isEmail(getEmail())) {
            email.setError("Enter a valid Email-ID");
            email.requestFocus();
            return false;
        }
        if (pass.getText().toString().trim().isEmpty()) {
            pass.setError("Enter Password");
            pass.requestFocus();
            return false;
        }
        return true;
    }

    private void login() {
        progressDialog.show();
        mAuth.signInWithEmailAndPassword(getEmail(), pass.getText().toString().trim())
            .addOnSuccessListener(this, result -> {
                if (result.getUser() != null && result.getUser().isEmailVerified()) {
                    openHome();
                } else {
                    progressDialog.dismiss();
                    showVerificationDialog(result.getUser());
                }
            })
            .addOnFailureListener(this, exception -> {
                progressDialog.dismiss();
                showMessage(describe(exception, "Email or password is incorrect"));
            });
    }

    private void showVerificationDialog(FirebaseUser user) {
        new AlertDialog.Builder(this)
            .setMessage("Please verify your email address with the link we have sent to you, then log in again.")
            .setPositiveButton(android.R.string.ok, null)
            .setNeutralButton("Send again", (dialog, which) -> user.sendEmailVerification()
                .addOnSuccessListener(result -> showMessage("Verification email sent"))
                .addOnFailureListener(exception ->
                    showMessage(describe(exception, "Failed to send verification email"))))
            .show();
    }

    private void resetPassword() {
        if (!InputValidator.isEmail(getEmail())) {
            email.setError("Enter your Email-ID to reset the password");
            email.requestFocus();
            return;
        }
        // Same answer for known and unknown addresses, so it cannot be used to find out who has an account
        String message = "If there is an account for this address, a link to reset the password has been sent";
        mAuth.sendPasswordResetEmail(getEmail())
            .addOnSuccessListener(this, result -> showMessage(message))
            .addOnFailureListener(this, exception -> showMessage(describe(exception, message)));
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != RC_SIGN_IN) {
            return;
        }
        try {
            GoogleSignInAccount account = GoogleSignIn.getSignedInAccountFromIntent(data).getResult(ApiException.class);
            progressDialog.show();
            mAuth.signInWithCredential(GoogleAuthProvider.getCredential(account.getIdToken(), null))
                .addOnSuccessListener(this, result -> openHome())
                .addOnFailureListener(this, exception -> {
                    progressDialog.dismiss();
                    showMessage(describe(exception, "Google Sign In failed"));
                });
        } catch (ApiException exception) {
            showMessage("Google Sign In failed");
        }
    }

    private void openHome() {
        Session.openHome(this, progressDialog::dismiss);
    }

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    static String describe(Exception exception, String fallback) {
        if (exception instanceof FirebaseTooManyRequestsException) {
            return "Too many attempts. Please try again later.";
        }
        if (exception instanceof FirebaseNetworkException) {
            return "No internet connection";
        }
        return fallback;
    }
}
