package com.wallet.wandroid.util;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

/**
 * Re-locks the app when it returns to the foreground after being backgrounded.
 * Registered as both an {@link Application.ActivityLifecycleCallbacks} (to know the
 * current activity) and a {@link DefaultLifecycleObserver} on ProcessLifecycleOwner
 * (to detect app-wide background/foreground transitions).
 */
public class AppLockManager implements Application.ActivityLifecycleCallbacks, DefaultLifecycleObserver {

    private static volatile boolean lockPending = true;
    private static volatile boolean lockDispatched = false;

    private final TokenManager tokenManager;
    private Activity currentActivity;

    public AppLockManager(TokenManager tokenManager) {
        this.tokenManager = tokenManager;
    }

    /** Called by PasscodeActivity / BiometricLockActivity once the user successfully authenticates. */
    public static void notifyUnlocked() {
        lockPending = false;
        lockDispatched = false;
    }

    // ─── App-wide lifecycle (ProcessLifecycleOwner) ────────────────────────────
    @Override
    public void onStop(@NonNull LifecycleOwner owner) {
        lockPending = true;
        lockDispatched = false;
    }

    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
        if (lockPending) {
            maybeLock(currentActivity);
        }
    }

    public static boolean isActiveLockGate(@Nullable Activity activity) {
        if (activity instanceof com.wallet.wandroid.ui.auth.BiometricLockActivity) {
            return true;
        }
        if (activity instanceof com.wallet.wandroid.ui.settings.PasscodeActivity) {
            return ((com.wallet.wandroid.ui.settings.PasscodeActivity) activity).isVerifyMode();
        }
        return false;
    }

    private void maybeLock(@Nullable Activity activity) {
        if (activity == null) return;
        if (isLockOrAuthScreen(activity)) {
            if (isActiveLockGate(activity)) {
                lockDispatched = true;
            }
            return;
        }
        if (!tokenManager.isLoggedIn()) {
            android.content.Intent login = new android.content.Intent(
                    activity, com.wallet.wandroid.ui.auth.LoginActivity.class);
            login.setFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK);
            activity.startActivity(login);
            activity.finish();
            return;
        }
        if (!AppLock.isConfigured(tokenManager)) {
            lockPending = false;
            lockDispatched = false;
            return;
        }
        if (lockDispatched) return;
        lockDispatched = true;
        activity.startActivity(AppLock.unlockIntent(activity, tokenManager, false));
    }

    private boolean isLockOrAuthScreen(Activity activity) {
        if (isActiveLockGate(activity)) return true;
        if (activity instanceof com.wallet.wandroid.ui.SplashActivity) return true;
        // Don't lock over the auth flow (login/register/onboarding/etc.).
        return activity.getClass().getName().startsWith("com.wallet.wandroid.ui.auth.");
    }

    // ─── Per-activity lifecycle (to track the foreground activity) ─────────────
    @Override
    public void onActivityResumed(@NonNull Activity activity) {
        currentActivity = activity;
        if (lockPending || !tokenManager.isLoggedIn()) {
            maybeLock(activity);
        }
    }

    @Override
    public void onActivityDestroyed(@NonNull Activity activity) {
        if (currentActivity == activity) currentActivity = null;
    }

    @Override
    public void onActivityCreated(@NonNull Activity activity, @Nullable Bundle savedInstanceState) {
        // OWASP MASVS-STORAGE / CWE-200: Prevenir capturas de pantalla, grabación y filtrado en el selector de tareas del SO
        activity.getWindow().setFlags(
                android.view.WindowManager.LayoutParams.FLAG_SECURE,
                android.view.WindowManager.LayoutParams.FLAG_SECURE);
    }

    @Override
    public void onActivityStarted(@NonNull Activity activity) { }

    @Override
    public void onActivityPaused(@NonNull Activity activity) { }

    @Override
    public void onActivityStopped(@NonNull Activity activity) { }

    @Override
    public void onActivitySaveInstanceState(@NonNull Activity activity, @NonNull Bundle outState) { }
}
