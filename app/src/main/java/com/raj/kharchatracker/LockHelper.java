package com.raj.kharchatracker;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Context;
import android.content.Intent;
import android.hardware.biometrics.BiometricManager;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.CancellationSignal;

/**
 * Locks the app with the phone's own unlock method: fingerprint, face, PIN,
 * pattern or password - whichever the user has set on the device.
 */
public final class LockHelper {
    public static final int REQ_DEVICE_CREDENTIAL = 41;

    private LockHelper() {}

    public interface Callback {
        void onUnlocked();
        void onFailed(String reason);
    }

    public static boolean deviceSecure(Context c) {
        KeyguardManager km = (KeyguardManager) c.getSystemService(Context.KEYGUARD_SERVICE);
        return km != null && km.isDeviceSecure();
    }

    public static void requestUnlock(Activity a, String title, String subtitle, final Callback cb) {
        if (Build.VERSION.SDK_INT >= 28) {
            BiometricPrompt.Builder b = new BiometricPrompt.Builder(a)
                    .setTitle(title)
                    .setSubtitle(subtitle);
            if (Build.VERSION.SDK_INT >= 30) {
                b.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG
                        | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
            } else {
                b.setDeviceCredentialAllowed(true);
            }
            BiometricPrompt prompt = b.build();
            prompt.authenticate(new CancellationSignal(), a.getMainExecutor(),
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                            cb.onUnlocked();
                        }
                        @Override public void onAuthenticationError(int code, CharSequence msg) {
                            cb.onFailed(msg == null ? "Unlock cancelled" : msg.toString());
                        }
                    });
            return;
        }
        KeyguardManager km = (KeyguardManager) a.getSystemService(Context.KEYGUARD_SERVICE);
        if (km == null || !km.isDeviceSecure()) {
            cb.onFailed("No phone lock is set on this device");
            return;
        }
        Intent i = km.createConfirmDeviceCredentialIntent(title, subtitle);
        if (i == null) {
            cb.onFailed("Phone lock is not available right now");
            return;
        }
        a.startActivityForResult(i, REQ_DEVICE_CREDENTIAL);
    }
}
