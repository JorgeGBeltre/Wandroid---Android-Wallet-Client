package com.wallet.wandroid;

import android.app.Application;
import androidx.lifecycle.ProcessLifecycleOwner;
import com.wallet.wandroid.util.AppLockManager;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.HiltAndroidApp;

@HiltAndroidApp
public class WalletApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();

        // Re-lock the app (passcode / biometric) when it returns from the background.
        AppLockManager lockManager = new AppLockManager(TokenManager.getInstance(this));
        registerActivityLifecycleCallbacks(lockManager);
        ProcessLifecycleOwner.get().getLifecycle().addObserver(lockManager);
    }
}
