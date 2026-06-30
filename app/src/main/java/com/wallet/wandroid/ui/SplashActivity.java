package com.wallet.wandroid.ui;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.wallet.wandroid.ui.auth.LoginActivity;
import com.wallet.wandroid.ui.auth.OnboardingActivity;
import com.wallet.wandroid.ui.main.MainActivity;
import com.wallet.wandroid.util.AppLock;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;

@AndroidEntryPoint
public class SplashActivity extends AppCompatActivity {

    @Inject
    TokenManager tokenManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Intent intent;
        android.content.SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        boolean onboardingCompleted = prefs.getBoolean("onboarding_completed", false);

        if (!onboardingCompleted) {
            intent = new Intent(this, OnboardingActivity.class);
        } else if (tokenManager.isLoggedIn()) {
            // Gate entry behind the app lock (passcode and/or biometric) when configured.
            intent = AppLock.isConfigured(tokenManager)
                    ? AppLock.unlockIntent(this, tokenManager, true)
                    : new Intent(this, MainActivity.class);
        } else {
            intent = new Intent(this, LoginActivity.class);
        }

        startActivity(intent);
        finish();
    }
}
