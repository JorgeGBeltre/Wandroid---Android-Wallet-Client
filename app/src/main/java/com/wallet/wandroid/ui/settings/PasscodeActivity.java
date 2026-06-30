package com.wallet.wandroid.ui.settings;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import android.widget.GridLayout;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.ActivityPasscodeBinding;
import com.wallet.wandroid.ui.main.MainActivity;
import com.wallet.wandroid.util.AppLock;
import com.wallet.wandroid.util.BiometricAuthManager;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.AndroidEntryPoint;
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

    @Inject
    TokenManager tokenManager;

    private boolean verifyMode;
    private boolean launchMain;
    private boolean promptShowing = false;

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
            binding.tvPinLabel.setText("Crea tu passcode");
            binding.btnBack.setOnClickListener(v -> finish());
        }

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
                Toast.makeText(this, "Código incorrecto", Toast.LENGTH_SHORT).show();
                pinBuilder.setLength(0);
                updateDots();
            }
        } else {
            tokenManager.setPasscode(pin);
            Toast.makeText(this, "Passcode configurado", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void unlock() {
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
    public void onBackPressed() {
        if (verifyMode) {
            finishAffinity(); // back must not bypass the lock
        } else {
            super.onBackPressed();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
