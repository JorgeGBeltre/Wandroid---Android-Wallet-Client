package com.wallet.wandroid.ui.settings;

import android.content.ClipData;
import android.content.ClipDescription;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.os.PersistableBundle;
import android.text.TextUtils;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.wallet.wandroid.R;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.databinding.ActivityTwoFactorAuthBinding;
import com.wallet.wandroid.network.TwoFactorSetupResponse;
import com.wallet.wandroid.network.TwoFactorStatusResponse;
import com.wallet.wandroid.presentation.viewmodel.TwoFactorViewModel;
import com.wallet.wandroid.util.QrGenerator;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;

/**
 * Wires the 2FA screen to the real TOTP enrollment endpoints:
 * POST /api/v1/auth/2fa/enable returns the secret + otpauth URI to render as a QR;
 * POST /api/v1/auth/2fa/verify confirms the 6-digit code and enables 2FA;
 * POST /api/v1/auth/2fa/disable confirms a current code and disables 2FA.
 * This screen does NOT touch the login-time 2FA gate (a separate flow).
 */
@AndroidEntryPoint
public class TwoFactorAuthActivity extends AppCompatActivity {
    private ActivityTwoFactorAuthBinding binding;
    private TwoFactorViewModel viewModel;

    @Inject
    QrGenerator qrGenerator;

    /** Whether the switch change came from code (setChecked) rather than a user tap. */
    private boolean updatingSwitchProgrammatically = false;

    /** Set once enable2fa() succeeds; needed to render the QR / copy the key. */
    private String currentSecret;

    /** True once verify2fa() has succeeded for this session (2FA considered enabled). */
    private boolean isEnabled = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        getWindow().setFlags(
                android.view.WindowManager.LayoutParams.FLAG_SECURE,
                android.view.WindowManager.LayoutParams.FLAG_SECURE);
        super.onCreate(savedInstanceState);
        binding = ActivityTwoFactorAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(TwoFactorViewModel.class);

        binding.btnBack.setOnClickListener(v -> finish());

        binding.btnCopySecret.setOnClickListener(v -> {
            if (TextUtils.isEmpty(currentSecret)) {
                return;
            }
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("2FA Secret Key", currentSecret);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && clip.getDescription() != null) {
                PersistableBundle extras = new PersistableBundle();
                extras.putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true);
                clip.getDescription().setExtras(extras);
            }
            if (clipboard != null) {
                clipboard.setPrimaryClip(clip);
                Toast.makeText(this, R.string.two_factor_auth_copy_key, Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnVerify.setOnClickListener(v -> {
            String code = binding.etCode.getText() != null ? binding.etCode.getText().toString().trim() : "";
            if (code.length() != 6) {
                Toast.makeText(this, R.string.two_factor_auth_enter_code, Toast.LENGTH_SHORT).show();
                return;
            }
            if (isEnabled) {
                viewModel.disable2fa(code);
            } else {
                viewModel.verify2fa(code);
            }
        });

        binding.switch2fa.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (updatingSwitchProgrammatically) {
                return;
            }
            // Revert the visual toggle immediately; the real state only changes once the
            // matching verify/disable call succeeds via btnVerify.
            setSwitchState(isEnabled);
            if (isChecked && !isEnabled) {
                startEnrollment();
            } else if (!isChecked && isEnabled) {
                Toast.makeText(this, R.string.two_factor_auth_enter_code, Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getStatusState().observe(this, this::handleStatusState);
        viewModel.getSetupState().observe(this, this::handleSetupState);
        viewModel.getVerifyState().observe(this, this::handleVerifyState);
        viewModel.getDisableState().observe(this, this::handleDisableState);

        viewModel.loadStatus();
    }

    private void handleStatusState(Resource<TwoFactorStatusResponse> resource) {
        if (resource == null || binding == null) return;
        switch (resource.status) {
            case LOADING:
                binding.progressQr.setVisibility(android.view.View.VISIBLE);
                binding.iv2faQr.setVisibility(android.view.View.INVISIBLE);
                binding.tvSecretKey.setText(R.string.two_factor_auth_loading_key);
                break;
            case SUCCESS:
                binding.progressQr.setVisibility(android.view.View.GONE);
                if (resource.data != null && resource.data.totpEnabled) {
                    isEnabled = true;
                    currentSecret = null;
                    setSwitchState(true);
                    updateVerifyButtonLabel();
                    binding.iv2faQr.setVisibility(android.view.View.GONE);
                    binding.btnCopySecret.setVisibility(android.view.View.GONE);
                    binding.tvSecretKey.setText(R.string.two_factor_auth_active_status);
                } else {
                    isEnabled = false;
                    setSwitchState(false);
                    updateVerifyButtonLabel();
                    binding.btnCopySecret.setVisibility(android.view.View.VISIBLE);
                    startEnrollment();
                }
                break;
            case ERROR:
                binding.progressQr.setVisibility(android.view.View.GONE);
                startEnrollment();
                break;
            default:
                break;
        }
    }

    /** Kicks off enrollment: calls POST /api/v1/auth/2fa/enable for a fresh secret + otpauth URI. */
    private void startEnrollment() {
        binding.tvSecretKey.setText(R.string.two_factor_auth_loading_key);
        viewModel.enable2fa();
    }

    private void handleSetupState(Resource<TwoFactorSetupResponse> resource) {
        if (resource == null || binding == null) return;
        switch (resource.status) {
            case LOADING:
                binding.progressQr.setVisibility(android.view.View.VISIBLE);
                binding.iv2faQr.setVisibility(android.view.View.INVISIBLE);
                break;
            case SUCCESS:
                binding.progressQr.setVisibility(android.view.View.GONE);
                if (resource.data != null && !TextUtils.isEmpty(resource.data.secret)) {
                    currentSecret = resource.data.secret;
                    binding.tvSecretKey.setText(currentSecret);

                    String otpauth = resource.data.otpauthUri;
                    if (TextUtils.isEmpty(otpauth)) {
                        otpauth = "otpauth://totp/WalletApp:?secret=" + currentSecret + "&issuer=WalletApp";
                    }
                    Bitmap qrBitmap = qrGenerator.generateQrCode(otpauth, 300);
                    binding.iv2faQr.setImageBitmap(qrBitmap);
                    binding.iv2faQr.setVisibility(android.view.View.VISIBLE);
                } else {
                    showSetupError();
                }
                break;
            case ERROR:
                binding.progressQr.setVisibility(android.view.View.GONE);
                showSetupError();
                Toast.makeText(this, resource.message != null ? resource.message : getString(R.string.two_factor_auth_setup_failed), Toast.LENGTH_LONG).show();
                break;
            default:
                break;
        }
    }

    private void showSetupError() {
        currentSecret = null;
        binding.tvSecretKey.setText(R.string.two_factor_auth_setup_failed);
        binding.iv2faQr.setVisibility(android.view.View.INVISIBLE);
    }

    private void handleVerifyState(Resource<Void> resource) {
        if (resource == null || binding == null) return;
        switch (resource.status) {
            case LOADING:
                setVerifyLoading(true);
                break;
            case SUCCESS:
                setVerifyLoading(false);
                isEnabled = true;
                currentSecret = null;
                setSwitchState(true);
                binding.etCode.setText("");
                binding.iv2faQr.setVisibility(android.view.View.GONE);
                binding.btnCopySecret.setVisibility(android.view.View.GONE);
                binding.tvSecretKey.setText(R.string.two_factor_auth_active_status);
                Toast.makeText(this, R.string.two_factor_auth_enabled_success, Toast.LENGTH_SHORT).show();
                updateVerifyButtonLabel();
                break;
            case ERROR:
                setVerifyLoading(false);
                Toast.makeText(this, resource.message, Toast.LENGTH_LONG).show();
                break;
            default:
                break;
        }
    }

    private void handleDisableState(Resource<Void> resource) {
        if (resource == null || binding == null) return;
        switch (resource.status) {
            case LOADING:
                setVerifyLoading(true);
                break;
            case SUCCESS:
                setVerifyLoading(false);
                isEnabled = false;
                setSwitchState(false);
                binding.etCode.setText("");
                binding.btnCopySecret.setVisibility(android.view.View.VISIBLE);
                Toast.makeText(this, R.string.two_factor_auth_disabled_success, Toast.LENGTH_SHORT).show();
                updateVerifyButtonLabel();
                startEnrollment();
                break;
            case ERROR:
                setVerifyLoading(false);
                Toast.makeText(this, resource.message, Toast.LENGTH_LONG).show();
                break;
            default:
                break;
        }
    }

    private void setVerifyLoading(boolean loading) {
        binding.btnVerify.setEnabled(!loading);
        binding.progressVerify.setVisibility(loading ? android.view.View.VISIBLE : android.view.View.GONE);
    }

    private void setSwitchState(boolean enabled) {
        updatingSwitchProgrammatically = true;
        binding.switch2fa.setChecked(enabled);
        updatingSwitchProgrammatically = false;
    }

    private void updateVerifyButtonLabel() {
        binding.btnVerify.setText(isEnabled ? R.string.two_factor_auth_disable_button : R.string.two_factor_auth_verify_button);
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (currentSecret != null) {
            currentSecret = null;
            if (binding != null) {
                binding.iv2faQr.setImageDrawable(null);
                binding.iv2faQr.setVisibility(android.view.View.GONE);
                binding.btnCopySecret.setVisibility(android.view.View.GONE);
                if (!isEnabled) {
                    binding.tvSecretKey.setText("••••••••");
                }
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        currentSecret = null;
        binding = null;
    }
}
