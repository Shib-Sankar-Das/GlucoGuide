package com.faltenreich.diaguard;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.faltenreich.diaguard.databinding.ActivitySignUpBinding;
import com.faltenreich.diaguard.shared.security.InputValidator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

public class SignUpActivity extends CareActivity<ActivitySignUpBinding> {

    private final FirebaseAuth auth = FirebaseAuth.getInstance();

    @Override
    protected ActivitySignUpBinding createBinding(LayoutInflater inflater) {
        return ActivitySignUpBinding.inflate(inflater);
    }

    @Override
    protected boolean requiresAccount() {
        return false;
    }

    @Override
    protected void onReady(@Nullable Bundle savedInstanceState) {
        ActivitySignUpBinding binding = getBinding();
        Inputs.clearErrorOnChange(binding.name);
        Inputs.clearErrorOnChange(binding.email);
        Inputs.clearErrorOnChange(binding.password);
        Inputs.clearErrorOnChange(binding.confirmation);
        Inputs.onChange(binding.password, this::showStrength);
        binding.confirmation.setOnEditorActionListener((view, action, event) -> {
            if (action == EditorInfo.IME_ACTION_DONE) {
                submit();
                return true;
            }
            return false;
        });
        binding.signUp.setOnClickListener(view -> submit());
        binding.login.setOnClickListener(view -> Session.openLogin(this, null));
    }

    private void showStrength(String password) {
        int strength = InputValidator.getPasswordStrength(password);
        int[] texts = { R.string.password_rule, R.string.password_weak, R.string.password_good, R.string.password_strong };
        int[] colors = { R.color.care_outline, R.color.care_rose, R.color.care_amber, R.color.care_teal };
        getBinding().strengthText.setText(texts[strength]);
        getBinding().strength.setIndicatorColor(ContextCompat.getColor(this, colors[strength]));
        getBinding().strength.setProgressCompat(strength, true);
        getBinding().strengthText.setTextColor(ColorStateList.valueOf(
            ContextCompat.getColor(this, strength == 0 ? R.color.care_text_secondary : colors[strength])));
    }

    private void submit() {
        ActivitySignUpBinding binding = getBinding();
        String name = Inputs.text(binding.name);
        String email = Inputs.text(binding.email);
        String password = Inputs.text(binding.password);
        if (name.isEmpty()) {
            Inputs.reject(binding.name, getString(R.string.error_name_missing));
        } else if (!InputValidator.isEmail(email)) {
            Inputs.reject(binding.email, getString(R.string.error_email));
        } else if (!InputValidator.isStrongPassword(password)) {
            Inputs.reject(binding.password, getString(R.string.error_password_unsafe));
        } else if (!password.equals(Inputs.text(binding.confirmation))) {
            Inputs.reject(binding.confirmation, getString(R.string.error_password_different));
        } else {
            signUp(name, email, password);
        }
    }

    private void signUp(String name, String email, String password) {
        showProgress(R.string.sign_up_progress, null, null);
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener(this, result -> {
                FirebaseUser user = result.getUser();
                UserProfileChangeRequest profile = new UserProfileChangeRequest.Builder().setDisplayName(name).build();
                user.updateProfile(profile).addOnCompleteListener(this, task ->
                    DbQuery.createUserData(name, new MyCompleteListener() {
                        @Override
                        public void onSuccess() {
                            sendVerification(user);
                        }

                        @Override
                        public void onFailure() {
                            // The profile is created with the next login instead
                            sendVerification(user);
                        }
                    }));
            })
            .addOnFailureListener(this, exception -> {
                hideProgress();
                // Does not tell whether the address is already registered
                showMessage(LoginPage.describeError(exception, R.string.sign_up_failed));
            });
    }

    private void sendVerification(FirebaseUser user) {
        user.sendEmailVerification().addOnCompleteListener(this, task -> {
            hideProgress();
            auth.signOut();
            Session.openLogin(this, getString(task.isSuccessful()
                ? R.string.sign_up_done
                : R.string.sign_up_done_without_mail));
        });
    }
}
