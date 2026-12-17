package com.faltenreich.diaguard.shared.security;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.os.Build;
import android.os.Debug;
import android.os.Process;
import android.util.Log;

import com.faltenreich.diaguard.BuildConfig;

import java.io.File;
import java.security.MessageDigest;

/**
 * Lightweight runtime integrity / anti-tampering guard (anti reverse-engineering).
 *
 * <p>Checks performed on release builds only:
 * <ul>
 *     <li>the app is not marked debuggable;</li>
 *     <li>no debugger (e.g. a dynamic-analysis tool) is attached;</li>
 *     <li>the installed APK is signed with the official GlucoGuide release
 *         certificate (detects repackaged / re-signed / tampered copies).</li>
 * </ul>
 *
 * <p>The guard is a no-op on debug builds so development is unaffected, and it
 * <b>fails open</b> on any unexpected error so a legitimate install is never
 * bricked by the check itself.
 *
 * <p>Note: if this app is ever published through Google Play App Signing, Play
 * re-signs the APK with its own key — update {@link #RELEASE_CERT_SHA256} to the
 * Play "app signing" certificate SHA-256 in that case.
 */
public final class SecurityGuard {

    private static final String TAG = "SecurityGuard";

    // SHA-256 of the GlucoGuide release signing certificate (lowercase hex, no
    // separators). Generated from glucoguide-release.jks, which is new since version 3.15.0.
    private static final String RELEASE_CERT_SHA256 =
            "d601bffd8eb1a1c1ca8b152ad4216556a1c80954150c99bee2d235723a356ae1";

    private SecurityGuard() {
    }

    /**
     * Runs the integrity checks. Terminates the process if a compromise is
     * detected on a release build. No-op on debug builds.
     */
    public static void enforce(Context context) {
        if (BuildConfig.DEBUG) {
            return;
        }
        try {
            if (isDebuggable(context) || isDebuggerAttached() || isSignatureInvalid(context)) {
                Log.e(TAG, "Integrity check failed - terminating.");
                terminate();
            }
        } catch (Throwable t) {
            // Fail open: never block a legitimate user because of an unexpected error.
            Log.w(TAG, "Integrity check skipped: " + t.getMessage());
        }
    }

    private static boolean isDebuggable(Context context) {
        return (context.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
    }

    private static boolean isDebuggerAttached() {
        return Debug.isDebuggerConnected() || Debug.waitingForDebugger();
    }

    private static boolean isSignatureInvalid(Context context) {
        try {
            Signature[] signatures = getSignatures(context);
            if (signatures == null || signatures.length == 0) {
                return false; // cannot verify -> do not block
            }
            for (Signature signature : signatures) {
                if (RELEASE_CERT_SHA256.equalsIgnoreCase(sha256Hex(signature.toByteArray()))) {
                    return false; // matched the official certificate
                }
            }
            return true; // no signature matched -> tampered
        } catch (Throwable t) {
            return false; // fail open
        }
    }

    @SuppressWarnings("deprecation")
    private static Signature[] getSignatures(Context context)
            throws PackageManager.NameNotFoundException {
        PackageManager pm = context.getPackageManager();
        String pkg = context.getPackageName();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageInfo info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES);
            if (info.signingInfo == null) {
                return null;
            }
            return info.signingInfo.getApkContentsSigners();
        }
        PackageInfo info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES);
        return info.signatures;
    }

    private static String sha256Hex(byte[] data) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] digest = md.digest(data);
        StringBuilder sb = new StringBuilder(digest.length * 2);
        for (byte b : digest) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }

    /**
     * Advisory root check. Intentionally <b>not</b> enforced by {@link #enforce}
     * to avoid penalising power users; exposed for optional feature-level use.
     */
    public static boolean isDeviceRooted() {
        String[] paths = {
                "/system/app/Superuser.apk", "/sbin/su", "/system/bin/su",
                "/system/xbin/su", "/data/local/xbin/su", "/data/local/bin/su",
                "/system/sd/xbin/su", "/system/bin/failsafe/su", "/data/local/su",
                "/su/bin/su"
        };
        for (String path : paths) {
            if (new File(path).exists()) {
                return true;
            }
        }
        String tags = Build.TAGS;
        return tags != null && tags.contains("test-keys");
    }

    private static void terminate() {
        Process.killProcess(Process.myPid());
        System.exit(10);
    }
}
