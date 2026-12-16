package com.faltenreich.diaguard;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.inputmethod.EditorInfo;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.faltenreich.diaguard.databinding.ActivityLoginPageBinding;
import com.faltenreich.diaguard.shared.security.InputValidator;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.CommonStatusCodes;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

public class LoginPage extends CareActivity<ActivityLoginPageBinding> {

    static final String EXTRA_MESSAGE = "text";

    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final ActivityResultLauncher<Intent> googleSignIn = registerForActivityResult(
        new ActivityResultContracts.StartActivityForResult(),
        result -> onGoogleSignIn(result.getData()));

    @Override
    protected ActivityLoginPageBinding createBinding(LayoutInflater inflater) {
        return ActivityLoginPageBinding.inflate(inflater);
    }

    @Override
    protected boolean requiresAccount() {
        return false;
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        ActivityLoginPageBinding binding = getBinding();
        Inputs.clearErrorOnChange(binding.email);
        Inputs.clearErrorOnChange(binding.password);
        binding.password.setOnEditorActionListener((view, action, event) -> {
            if (action == EditorInfo.IME_ACTION_DONE) {
                login();
                return true;
            }
            return false;
        });
        binding.login.setOnClickListener(view -> login());
        binding.forgotPassword.setOnClickListener(view -> resetPassword());
        binding.google.setOnClickListener(view -> googleSignIn.launch(Session.googleClient(this).getSignInIntent()));
        binding.signUp.setOnClickListener(view -> {
            open(SignUpActivity.class);
            finish();
        });
        String message = getIntent().getStringExtra(EXTRA_MESSAGE);
        if (message != null && savedInstanceState == null) {
            binding.getRoot().post(() -> showMessage(message));
        }
    }

    private void login() {
        String email = Inputs.text(getBinding().email);
        String password = Inputs.text(getBinding().password);
        if (!InputValidator.isEmail(email)) {
            Inputs.reject(getBinding().email, getString(R.string.error_email));
            return;
        }
        if (password.isEmpty()) {
            Inputs.reject(getBinding().password, getString(R.string.error_password_missing));
            return;
        }
        showProgress(R.string.login_progress, null, null);
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener(this, result -> {
                if (result.getUser() != null && result.getUser().isEmailVerified()) {
                    openHome();
                } else {
                    hideProgress();
                    showVerificationDialog(result.getUser());
                }
            })
            .addOnFailureListener(this, exception -> {
                hideProgress();
                showMessage(describe(exception, R.string.login_failed));
            });
    }

    private void showVerificationDialog(FirebaseUser user) {
        new MaterialAlertDialogBuilder(this)
            .setIcon(R.drawable.care_ic_mail_outline)
            .setTitle(R.string.login_verify)
            .setMessage(R.string.login_verify_text)
            .setPositiveButton(R.string.ok, null)
            .setNeutralButton(R.string.login_verify_again, (dialog, which) -> user.sendEmailVerification()
                .addOnSuccessListener(this, result -> showMessage(R.string.login_verify_sent))
                .addOnFailureListener(this, exception -> showMessage(describe(exception, R.string.login_verify_failed))))
            .show();
    }

    private void resetPassword() {
        String email = Inputs.text(getBinding().email);
        if (!InputValidator.isEmail(email)) {
            Inputs.reject(getBinding().email, getString(R.string.login_reset_email));
            return;
        }
        // Same answer for known and unknown addresses, so it cannot be used to find out who has an account
        auth.sendPasswordResetEmail(email)
            .addOnSuccessListener(this, result -> showMessage(R.string.login_reset_sent))
            .addOnFailureListener(this, exception -> showMessage(describe(exception, R.string.login_reset_sent)));
    }

    private void onGoogleSignIn(@Nullable Intent data) {
        try {
            GoogleSignInAccount account = GoogleSignIn.getSignedInAccountFromIntent(data).getResult(ApiException.class);
            showProgress(R.string.login_progress, null, null);
            auth.signInWithCredential(GoogleAuthProvider.getCredential(account.getIdToken(), null))
                .addOnSuccessListener(this, result -> openHome())
                .addOnFailureListener(this, exception -> {
                    hideProgress();
                    showMessage(describe(exception, R.string.login_google_failed));
                });
        } catch (ApiException exception) {
            switch (exception.getStatusCode()) {
                case GoogleSignInStatusCodes.SIGN_IN_CANCELLED:
                case CommonStatusCodes.CANCELED:
                    return;
                case CommonStatusCodes.NETWORK_ERROR:
                    showMessage(R.string.error_offline);
                    return;
                case CommonStatusCodes.DEVELOPER_ERROR:
                    // The certificate of this build is not registered in the Firebase project
                    showMessage(R.string.login_google_unavailable);
                    return;
                default:
                    showMessage(R.string.login_google_failed);
            }
        }
    }

    private void openHome() {
        Session.openHome(this, this::hideProgress);
    }

    private String describe(Exception exception, @StringRes int fallback) {
        return getString(describeError(exception, fallback));
    }

    @StringRes
    static int describeError(@Nullable Exception exception, @StringRes int fallback) {
        if (exception instanceof FirebaseTooManyRequestsException) {
            return R.string.error_too_many_attempts;
        }
        if (exception instanceof FirebaseNetworkException) {
            return R.string.error_offline;
        }
        return fallback;
    }
}
