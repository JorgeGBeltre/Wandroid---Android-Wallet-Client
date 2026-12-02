package com.wallet.wandroid.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import com.wallet.wandroid.data.local.WalletDatabase;
import com.wallet.wandroid.databinding.ActivityBiometricLockBinding;
import com.wallet.wandroid.ui.main.MainActivity;
import com.wallet.wandroid.util.AppLock;
import com.wallet.wandroid.util.AppLockManager;
import com.wallet.wandroid.util.BiometricAuthManager;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.concurrent.Executor;
import javax.inject.Inject;

/**
 * Gate shown on cold start when the user has a session AND biometric unlock is
 * enabled. Verifies the device biometric before entering the app; the user can
 * fall back to a fresh password login.
 */
@AndroidEntryPoint
public class BiometricLockActivity extends AppCompatActivity {
    private ActivityBiometricLockBinding binding;

    @Inject
    TokenManager tokenManager;

    @Inject
    WalletDatabase walletDatabase;

    @Inject
    Executor executor;

    private boolean launchMain;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBiometricLockBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Cold start has no screen underneath, so default to launching Main on success.
        launchMain = getIntent().getBooleanExtra(AppLock.EXTRA_LAUNCH_MAIN, true);

        binding.btnUnlock.setOnClickListener(v -> promptBiometric());
        binding.btnUsePassword.setOnClickListener(v -> goToLogin());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Back must not bypass the lock — leave the app instead.
                finishAffinity();
            }
        });

        promptBiometric();
    }

    private void promptBiometric() {
        if (!BiometricAuthManager.canAuthenticate(this)) {
            binding.tvLockMessage.setText(
                    BiometricAuthManager.unavailableReason(this) + "\nUsa tu contraseña para entrar.");
            return;
        }

        BiometricAuthManager.authenticate(
                this,
                "Desbloquea Wandroid",
                "Usa tu huella o rostro para continuar",
                "Cancelar",
                new BiometricAuthManager.AuthCallback() {
                    @Override
                    public void onSuccess() {
                        unlock();
                    }

                    @Override
                    public void onError(String message) {
                        if (binding != null) {
                            Toast.makeText(BiometricLockActivity.this, message, Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onCancelled() {
                        // Stay locked; the user can retry or choose "Usar contraseña".
                    }
                });
    }

    private void unlock() {
        AppLockManager.notifyUnlocked();
        if (launchMain) {
            startActivity(new Intent(this, MainActivity.class));
        }
        finish();
    }

    private void goToLogin() {
        // Falling back to a password requires proving it: drop the session, purge Room cache, and re-login.
        tokenManager.clearSession();
        executor.execute(walletDatabase::clearAllTables);
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
