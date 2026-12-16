package com.faltenreich.diaguard.shared.security;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

/**
 * Decides who may open the health diary. The diary is stored on the device and not in the account,
 * so it is bound to the first verified account that opens it.
 */
public final class DiaryAccess {

    public enum Result {
        GRANTED,
        SIGNED_OUT,
        OTHER_ACCOUNT
    }

    public interface AccountProvider {
        @Nullable
        String getVerifiedUid();
    }

    private static final String PREFERENCES = "diary_access";
    private static final String KEY_OWNER = "owner";

    private static AccountProvider accountProvider = () -> {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user != null && user.isEmailVerified() ? user.getUid() : null;
    };

    private DiaryAccess() {
    }

    @VisibleForTesting
    public static void setAccountProvider(AccountProvider provider) {
        accountProvider = provider;
    }

    public static Result check(Context context) {
        SharedPreferences preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        String uid = accountProvider.getVerifiedUid();
        String owner = preferences.getString(KEY_OWNER, null);
        Result result = decide(uid, owner);
        if (result == Result.GRANTED && owner == null) {
            preferences.edit().putString(KEY_OWNER, uid).apply();
        }
        return result;
    }

    /** Whether the signed-in account has already opened the diary. In contrast to check(), it never binds the diary. */
    public static boolean isOwner(Context context) {
        String uid = accountProvider.getVerifiedUid();
        String owner = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE).getString(KEY_OWNER, null);
        return uid != null && uid.equals(owner);
    }

    @VisibleForTesting
    static Result decide(@Nullable String uid, @Nullable String owner) {
        if (uid == null) {
            return Result.SIGNED_OUT;
        }
        return owner == null || owner.equals(uid) ? Result.GRANTED : Result.OTHER_ACCOUNT;
    }
}
