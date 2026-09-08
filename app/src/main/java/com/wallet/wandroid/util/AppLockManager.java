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

    private final TokenManager tokenManager;
    private Activity currentActivity;
    private boolean wentToBackground = false;

    public AppLockManager(TokenManager tokenManager) {
        this.tokenManager = tokenManager;
    }

    // ─── App-wide lifecycle (ProcessLifecycleOwner) ────────────────────────────
    @Override
    public void onStop(@NonNull LifecycleOwner owner) {
        wentToBackground = true;
    }

    @Override
    public void onStart(@NonNull LifecycleOwner owner) {
        // Skip the very first foreground (cold start) — SplashActivity handles that.
        if (wentToBackground) {
            wentToBackground = false;
            maybeLock();
        }
    }

    private void maybeLock() {
        Activity activity = currentActivity;
        if (activity == null) return;
        if (!tokenManager.isLoggedIn()) return;
        if (!AppLock.isConfigured(tokenManager)) return;
        if (isLockOrAuthScreen(activity)) return;
        activity.startActivity(AppLock.unlockIntent(activity, tokenManager, false));
    }

    private boolean isLockOrAuthScreen(Activity activity) {
        if (activity instanceof com.wallet.wandroid.ui.settings.PasscodeActivity) return true;
        if (activity instanceof com.wallet.wandroid.ui.auth.BiometricLockActivity) return true;
        if (activity instanceof com.wallet.wandroid.ui.SplashActivity) return true;
        // Don't lock over the auth flow (login/register/onboarding/etc.).
        return activity.getClass().getName().startsWith("com.wallet.wandroid.ui.auth.");
    }

    // ─── Per-activity lifecycle (to track the foreground activity) ─────────────
    @Override
    public void onActivityResumed(@NonNull Activity activity) {
        currentActivity = activity;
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
