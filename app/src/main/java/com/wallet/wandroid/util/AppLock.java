package com.wallet.wandroid.util;

import android.content.Context;
import android.content.Intent;
import com.wallet.wandroid.ui.auth.BiometricLockActivity;
import com.wallet.wandroid.ui.settings.PasscodeActivity;

/**
 * Central policy for the app lock. A lock is "configured" when the user has set a
 * passcode and/or enabled biometric unlock. The passcode screen is preferred when
 * available (it also offers biometric inside); otherwise the biometric-only screen
 * is used.
 */
public final class AppLock {
    public static final String EXTRA_LAUNCH_MAIN = "extra_launch_main";
    public static final String EXTRA_PASSCODE_MODE = "extra_passcode_mode";
    public static final String MODE_SET = "set";
    public static final String MODE_VERIFY = "verify";

    private AppLock() { }

    public static boolean isConfigured(TokenManager tokenManager) {
        return tokenManager.hasPasscode() || tokenManager.isBiometricEnabled();
    }

    /**
     * Builds the unlock screen intent.
     *
     * @param launchMainOnSuccess true on cold start (no app screen underneath, so go to Main on
     *                            success); false when shown over an existing screen (just dismiss).
     */
    public static Intent unlockIntent(Context context, TokenManager tokenManager, boolean launchMainOnSuccess) {
        Intent intent;
        if (tokenManager.hasPasscode()) {
            intent = new Intent(context, PasscodeActivity.class);
            intent.putExtra(EXTRA_PASSCODE_MODE, MODE_VERIFY);
        } else {
            intent = new Intent(context, BiometricLockActivity.class);
        }
        intent.putExtra(EXTRA_LAUNCH_MAIN, launchMainOnSuccess);
        return intent;
    }
}
