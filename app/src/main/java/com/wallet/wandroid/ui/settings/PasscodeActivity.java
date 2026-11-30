package com.wallet.wandroid.ui.settings;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import android.widget.GridLayout;
import com.wallet.wandroid.R;
import com.wallet.wandroid.data.local.WalletDatabase;
import com.wallet.wandroid.databinding.ActivityPasscodeBinding;
import com.wallet.wandroid.ui.auth.LoginActivity;
import com.wallet.wandroid.ui.main.MainActivity;
import com.wallet.wandroid.util.AppLock;
import com.wallet.wandroid.util.AppLockManager;
import com.wallet.wandroid.util.BiometricAuthManager;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.concurrent.Executor;
import javax.inject.Inject;

/**
 * Two modes:
 *  - SET (from Settings): create and store the app passcode.
 *  - VERIFY (app lock): unlock with the passcode, or biometric if enabled.
 */
@AndroidEntryPoint
public class PasscodeActivity extends AppCompatActivity {
    private ActivityPasscodeBinding binding;
    private final StringBuilder pinBuilder = new StringBuilder();

    private static final int MAX_VERIFY_ATTEMPTS = 5;
    private static final int STEP_VERIFY_CURRENT = 0;
    private static final int STEP_ENTER_NEW = 1;
    private static final int STEP_CONFIRM_NEW = 2;

    @Inject
    TokenManager tokenManager;

    @Inject
    WalletDatabase walletDatabase;

    @Inject
    Executor executor;

    private boolean verifyMode;
    private boolean launchMain;
    private boolean promptShowing = false;
    private int setupStep = STEP_ENTER_NEW;
    private String candidateNewPin = null;

    public boolean isVerifyMode() {
        return verifyMode;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPasscodeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        verifyMode = AppLock.MODE_VERIFY.equals(getIntent().getStringExtra(AppLock.EXTRA_PASSCODE_MODE));
        launchMain = getIntent().getBooleanExtra(AppLock.EXTRA_LAUNCH_MAIN, false);

        if (verifyMode) {
            binding.tvPinLabel.setText("Ingresa tu passcode");
            binding.btnBack.setVisibility(View.GONE); // cannot bypass the lock
            if (biometricAvailable()) {
                binding.biometricTrigger.setOnClickListener(v -> promptBiometric());
            }
        } else {
            if (tokenManager.hasPasscode()) {
                setupStep = STEP_VERIFY_CURRENT;
                binding.tvPinLabel.setText("Ingresa tu passcode actual");
            } else {
                setupStep = STEP_ENTER_NEW;
                binding.tvPinLabel.setText("Crea tu passcode");
            }
            binding.btnBack.setOnClickListener(v -> finish());
        }

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (verifyMode) {
                    finishAffinity(); // back must not bypass the lock
                } else {
                    finish();
                }
            }
        });

        setupKeyboard();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Offer biometric automatically when unlocking.
        if (verifyMode && !promptShowing && biometricAvailable()) {
            promptBiometric();
        }
    }

    private boolean biometricAvailable() {
        return tokenManager.isBiometricEnabled() && BiometricAuthManager.canAuthenticate(this);
    }

    private void promptBiometric() {
        promptShowing = true;
        BiometricAuthManager.authenticate(
                this,
                "Desbloquea Wandroid",
                "Usa tu huella o rostro, o tu passcode",
                "Usar passcode",
                new BiometricAuthManager.AuthCallback() {
                    @Override
                    public void onSuccess() {
                        promptShowing = false;
                        unlock();
                    }

                    @Override
                    public void onError(String message) {
                        promptShowing = false;
                        if (binding != null) {
                            Toast.makeText(PasscodeActivity.this, message, Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onCancelled() {
                        promptShowing = false; // fall back to the passcode keypad
                    }
                });
    }

    private void setupKeyboard() {
        GridLayout grid = binding.keyboardGrid;
        int count = grid.getChildCount();
        for (int i = 0; i < count; i++) {
            View view = grid.getChildAt(i);
            view.setOnClickListener(v -> {
                if (view instanceof TextView) {
                    String value = ((TextView) view).getText().toString();
                    if (pinBuilder.length() < 6) {
                        pinBuilder.append(value);
                        updateDots();
                        if (pinBuilder.length() == 6) {
                            onPinComplete();
                        }
                    }
                } else if (view instanceof android.widget.FrameLayout) {
                    if (pinBuilder.length() > 0) {
                        pinBuilder.deleteCharAt(pinBuilder.length() - 1);
                        updateDots();
                    }
                }
            });
        }
    }

    private void onPinComplete() {
        String pin = pinBuilder.toString();
        if (verifyMode) {
            if (tokenManager.verifyPasscode(pin)) {
                unlock();
            } else {
                int failures = tokenManager.recordPasscodeFailure();
                if (failures >= MAX_VERIFY_ATTEMPTS) {
                    Toast.makeText(this, "Demasiados intentos fallidos. Inicia sesión nuevamente.", Toast.LENGTH_LONG).show();
                    tokenManager.clearSession();
                    executor.execute(walletDatabase::clearAllTables);
                    Intent intent = new Intent(this, LoginActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                    return;
                }
                Toast.makeText(this, "Código incorrecto (" + failures + "/" + MAX_VERIFY_ATTEMPTS + ")", Toast.LENGTH_SHORT).show();
                pinBuilder.setLength(0);
                updateDots();
            }
            return;
        }

        if (setupStep == STEP_VERIFY_CURRENT) {
            if (tokenManager.verifyPasscode(pin)) {
                setupStep = STEP_ENTER_NEW;
                pinBuilder.setLength(0);
                updateDots();
                binding.tvPinLabel.setText("Crea tu nuevo passcode");
            } else {
                int failures = tokenManager.recordPasscodeFailure();
                if (failures >= MAX_VERIFY_ATTEMPTS) {
                    Toast.makeText(this, "Demasiados intentos fallidos.", Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                Toast.makeText(this, "Passcode actual incorrecto", Toast.LENGTH_SHORT).show();
                pinBuilder.setLength(0);
                updateDots();
            }
        } else if (setupStep == STEP_ENTER_NEW) {
            candidateNewPin = pin;
            setupStep = STEP_CONFIRM_NEW;
            pinBuilder.setLength(0);
            updateDots();
            binding.tvPinLabel.setText("Confirma tu passcode");
        } else {
            if (pin.equals(candidateNewPin)) {
                tokenManager.setPasscode(pin);
                AppLockManager.notifyUnlocked();
                Toast.makeText(this, "Passcode configurado", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                candidateNewPin = null;
                setupStep = STEP_ENTER_NEW;
                pinBuilder.setLength(0);
                updateDots();
                binding.tvPinLabel.setText("Crea tu passcode");
                Toast.makeText(this, "Los códigos no coinciden. Inténtalo de nuevo.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void unlock() {
        tokenManager.resetPasscodeFailures();
        AppLockManager.notifyUnlocked();
        if (launchMain) {
            startActivity(new Intent(this, MainActivity.class));
        }
        finish();
    }

    private void updateDots() {
        int length = pinBuilder.length();
        int childCount = binding.pinDotsContainer.getChildCount();
        for (int i = 0; i < childCount; i++) {
            ImageView img = (ImageView) binding.pinDotsContainer.getChildAt(i);
            if (i < length) {
                img.setImageResource(R.drawable.ic_onboarding_active_indicator);
            } else {
                img.setImageResource(R.drawable.ic_onboarding_inactive_indicator);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
