package com.faltenreich.diaguard;

import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.faltenreich.diaguard.shared.security.InputValidator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;

public class SignUpActivity extends AppCompatActivity {

    private EditText name, email, pass, confirmPass;
    private Button signupB;
    private TextView loginb;
    private FirebaseAuth mAuth;
    private String emailStr, passStr, confirmPassStr, nameStr;
    private Dialog progressDialog;
    private TextView dialogText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_sign_up);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        name = findViewById(R.id.username);
        email = findViewById(R.id.emailid);
        pass = findViewById(R.id.password);
        confirmPass = findViewById(R.id.confirm_pass);
        signupB = findViewById(R.id.signupb);
        loginb = findViewById(R.id.loginb);

        progressDialog = new Dialog(SignUpActivity.this);
        progressDialog.setContentView(R.layout.dialog_progress);
        progressDialog.setCancelable(false);
        progressDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        dialogText = progressDialog.findViewById(R.id.dialog_text);
        dialogText.setText("Signing Up...");

        mAuth = FirebaseAuth.getInstance();

        signupB.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {

                if (validateData()) {
                    signupNewUser();
                }


            }
        });

        loginb.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {

                Intent intent = new Intent(SignUpActivity.this,LoginPage.class);
                startActivity(intent);
                finish();

            }
        });



    }

    private boolean validateData()
    {
        nameStr = name.getText().toString().trim();
        emailStr = email.getText().toString().trim();
        passStr = pass.getText().toString().trim();
        confirmPassStr = confirmPass.getText().toString().trim();

        if (nameStr.isEmpty())
        {
            name.setError("Name is required");
            name.requestFocus();
            return false;
        }

        if (emailStr.isEmpty())
        {
            email.setError("Email is required");
            email.requestFocus();
            return false;
        }

        if (!InputValidator.isEmail(emailStr))
        {
            email.setError("Enter a valid email address");
            email.requestFocus();
            return false;
        }

        if (passStr.isEmpty())
        {
            pass.setError("Password is required");
            pass.requestFocus();
            return false;
        }

        if (!InputValidator.isStrongPassword(passStr))
        {
            pass.setError("Use at least 8 characters with letters and numbers");
            pass.requestFocus();
            return false;
        }

        if (confirmPassStr.isEmpty())
        {
            confirmPass.setError("Confirm Password is required");
            confirmPass.requestFocus();
            return false;
        }

        if (!passStr.equals(confirmPassStr))
        {
            confirmPass.setError("Password and Confirm Password should be same");
            confirmPass.requestFocus();
            return false;
        }

        return true;
    }


    private void signupNewUser()
    {
        progressDialog.show();

        mAuth.createUserWithEmailAndPassword(emailStr, passStr)
                .addOnSuccessListener(this, result -> {
                    FirebaseUser user = result.getUser();
                    UserProfileChangeRequest profile = new UserProfileChangeRequest.Builder().setDisplayName(nameStr).build();
                    user.updateProfile(profile).addOnCompleteListener(this, task ->
                            DbQuery.createUserData(nameStr, new MyCompleteListener() {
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
                    progressDialog.dismiss();
                    // Does not tell whether the address is already registered
                    Toast.makeText(this, LoginPage.describe(exception,
                            "Sign Up Failed. If you already have an account, please log in or reset your password."),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void sendVerification(FirebaseUser user)
    {
        user.sendEmailVerification().addOnCompleteListener(this, task -> {
            progressDialog.dismiss();
            mAuth.signOut();
            Session.openLogin(this, task.isSuccessful()
                    ? "Please verify your email address"
                    : "Failed to send the verification email. Log in to send it again.");
        });
    }
}
