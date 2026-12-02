package com.wallet.wandroid;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.lifecycle.ProcessLifecycleOwner;
import com.wallet.wandroid.util.AppLockManager;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.HiltAndroidApp;

@HiltAndroidApp
public class WalletApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();

        // Default to Spanish (the product/design language) on first launch. The user can
        // switch to English in Settings; the choice persists via autoStoreLocales.
        if (AppCompatDelegate.getApplicationLocales().isEmpty()) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("es"));
        }

        // Re-lock the app (passcode / biometric) when it returns from the background.
        AppLockManager lockManager = new AppLockManager(TokenManager.getInstance(this));
        registerActivityLifecycleCallbacks(lockManager);
        ProcessLifecycleOwner.get().getLifecycle().addObserver(lockManager);
    }
}
