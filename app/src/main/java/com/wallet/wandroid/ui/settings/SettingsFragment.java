package com.wallet.wandroid.ui.settings;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.os.LocaleListCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.fragment.app.Fragment;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.wallet.wandroid.BuildConfig;
import com.wallet.wandroid.R;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.databinding.FragmentSettingsBinding;
import com.wallet.wandroid.domain.repository.AuthRepository;
import com.wallet.wandroid.network.ApiResponse;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.KycStatusResponse;
import com.wallet.wandroid.ui.auth.LoginActivity;
import com.wallet.wandroid.ui.kyc.KycActivity;
import com.wallet.wandroid.ui.paypal.PayPalActivity;
import com.wallet.wandroid.ui.walletconnect.WalletConnectActivity;
import com.wallet.wandroid.util.BiometricAuthManager;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

@AndroidEntryPoint
public class SettingsFragment extends Fragment {
    private FragmentSettingsBinding binding;

    @Inject
    TokenManager tokenManager;

    @Inject
    AuthRepository authRepository;

    @Inject
    ApiService apiService;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.tvUserEmail.setText(tokenManager.getUserEmail());
        binding.tvUserName.setText(tokenManager.getUserName());
        applyKycBadge(tokenManager.getKycStatus());

        binding.btnRecoveryPhrase.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), RecoveryPhraseActivity.class))
        );

        binding.btnChangePassword.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ChangePasswordActivity.class))
        );

        binding.btnPasscode.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), PasscodeActivity.class))
        );

        binding.btnTwoFactorAuth.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), TwoFactorAuthActivity.class))
        );

        binding.btnWalletConnect.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), WalletConnectActivity.class))
        );

        binding.btnPaypalConnect.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), PayPalActivity.class))
        );

        binding.btnVerifyKyc.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), KycActivity.class))
        );

        if (BuildConfig.DEBUG) {
            binding.btnDeveloperSettings.setVisibility(View.VISIBLE);
            binding.dividerDeveloperSettings.setVisibility(View.VISIBLE);
            binding.btnDeveloperSettings.setOnClickListener(v ->
                    startActivity(new Intent(requireContext(), DeveloperSettingsActivity.class))
            );
        } else {
            binding.btnDeveloperSettings.setVisibility(View.GONE);
            binding.dividerDeveloperSettings.setVisibility(View.GONE);
        }

        // Language selector
        updateLanguageLabel();
        binding.btnLanguage.setOnClickListener(v -> showLanguageChooser());

        // Reflect the stored preference without firing the listener.
        binding.switchBiometrics.setChecked(tokenManager.isBiometricEnabled());
        binding.switchBiometrics.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                if (!BiometricAuthManager.canAuthenticate(requireContext())) {
                    Toast.makeText(requireContext(),
                            BiometricAuthManager.unavailableReason(requireContext()), Toast.LENGTH_LONG).show();
                    buttonView.setChecked(false);
                    return;
                }
                BiometricAuthManager.authenticate(
                        requireActivity(),
                        "Activar desbloqueo biométrico",
                        "Confirma tu identidad para activarlo",
                        "Cancelar",
                        new BiometricAuthManager.AuthCallback() {
                            @Override
                            public void onSuccess() {
                                tokenManager.setBiometricEnabled(true);
                                if (binding != null) {
                                    Toast.makeText(requireContext(),
                                            "Desbloqueo biométrico activado", Toast.LENGTH_SHORT).show();
                                }
                            }

                            @Override
                            public void onError(String message) {
                                if (binding != null) {
                                    Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                                    binding.switchBiometrics.setChecked(false);
                                }
                            }

                            @Override
                            public void onCancelled() {
                                if (binding != null) {
                                    binding.switchBiometrics.setChecked(false);
                                }
                            }
                        });
            } else {
                tokenManager.setBiometricEnabled(false);
            }
        });

        binding.btnLogout.setOnClickListener(v -> {
            binding.btnLogout.setEnabled(false);
            // Await server-side session revocation + jti blacklist + Room cache purge before clearing TokenManager
            authRepository.logout().observe(getViewLifecycleOwner(), resource -> {
                if (resource == null || resource.status == Resource.Status.LOADING) {
                    return;
                }
                clearWebViewState();
                if (!isAdded()) {
                    return;
                }
                Intent intent = new Intent(requireContext(), LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
            });
        });

        binding.btnDeleteAccount.setOnClickListener(v -> showDeleteAccountDialog());
    }

    @Override
    public void onResume() {
        super.onResume();
        if (binding != null) {
            applyKycBadge(tokenManager.getKycStatus());
            refreshKycStatusFromBackend();
        }
    }

    private void refreshKycStatusFromBackend() {
        if (tokenManager.isDemoMode() || !tokenManager.isLoggedIn()) {
            return;
        }
        apiService.getKycStatus().enqueue(new Callback<ApiResponse<KycStatusResponse>>() {
            @Override
            public void onResponse(@NonNull Call<ApiResponse<KycStatusResponse>> call,
                                   @NonNull Response<ApiResponse<KycStatusResponse>> response) {
                if (!isAdded() || binding == null) return;
                ApiResponse<KycStatusResponse> body = response.body();
                if (response.isSuccessful() && body != null && body.success && body.data != null && body.data.status != null) {
                    tokenManager.setKycStatus(body.data.status);
                    applyKycBadge(body.data.status);
                }
            }

            @Override
            public void onFailure(@NonNull Call<ApiResponse<KycStatusResponse>> call, @NonNull Throwable t) {
                // Keep cached KYC badge state when offline
            }
        });
    }

    private void applyKycBadge(String rawStatus) {
        if (binding == null || !isAdded()) return;
        String status = rawStatus != null ? rawStatus.trim().toUpperCase() : "PENDING";
        int colorRes;
        int pillRes;
        int iconRes;
        int labelRes;

        if ("APPROVED".equals(status) || "VERIFIED".equals(status)) {
            colorRes = R.color.success;
            pillRes = R.drawable.pill_positive_translucent;
            iconRes = android.R.drawable.checkbox_on_background;
            labelRes = R.string.settings_verified;
        } else if ("REJECTED".equals(status)) {
            colorRes = R.color.error;
            pillRes = R.drawable.pill_error_translucent;
            iconRes = android.R.drawable.ic_dialog_alert;
            labelRes = R.string.settings_kyc_rejected;
        } else {
            colorRes = R.color.warning;
            pillRes = R.drawable.pill_warning_translucent;
            iconRes = android.R.drawable.ic_popup_reminder;
            labelRes = R.string.settings_kyc_pending;
        }

        int resolvedColor = ContextCompat.getColor(requireContext(), colorRes);
        binding.badgeKycProfile.setBackgroundResource(pillRes);
        binding.ivKycProfileIcon.setImageResource(iconRes);
        ImageViewCompat.setImageTintList(binding.ivKycProfileIcon, ColorStateList.valueOf(resolvedColor));
        binding.tvKycProfileBadge.setText(labelRes);
        binding.tvKycProfileBadge.setTextColor(resolvedColor);

        binding.tvKycStatus.setText(labelRes);
        binding.tvKycStatus.setTextColor(resolvedColor);
    }

    private void showDeleteAccountDialog() {
        if (!isAdded()) return;
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(pad, pad / 2, pad, 0);

        TextInputLayout tilInput = new TextInputLayout(requireContext());
        tilInput.setHint(getString(R.string.delete_account_hint));
        tilInput.setEndIconMode(TextInputLayout.END_ICON_PASSWORD_TOGGLE);

        TextInputEditText etInput = new TextInputEditText(tilInput.getContext());
        etInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        tilInput.addView(etInput);
        container.addView(tilInput);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle(R.string.delete_account_title)
                .setMessage(R.string.delete_account_message)
                .setView(container)
                .setNeutralButton("Enviar código OTP", null)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.delete_account_confirm, null)
                .create();

        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(neutralBtn -> {
                neutralBtn.setEnabled(false);
                apiService.requestDeleteAccountOtp().enqueue(new Callback<ApiResponse<Void>>() {
                    @Override
                    public void onResponse(@NonNull Call<ApiResponse<Void>> call, @NonNull Response<ApiResponse<Void>> response) {
                        if (!isAdded()) return;
                        neutralBtn.setEnabled(true);
                        if (response.isSuccessful()) {
                            tilInput.setError(null);
                            Toast.makeText(requireContext(), "Código enviado a tu correo o teléfono verificado.", Toast.LENGTH_LONG).show();
                        } else {
                            tilInput.setError("No se pudo enviar el código de verificación.");
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<ApiResponse<Void>> call, @NonNull Throwable t) {
                        if (!isAdded()) return;
                        neutralBtn.setEnabled(true);
                        tilInput.setError("Error de red al solicitar el código.");
                    }
                });
            });

            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
                String rawInput = etInput.getText() != null ? etInput.getText().toString() : "";
                String trimmed = rawInput.trim();
                if (trimmed.isEmpty()) {
                    tilInput.setError(getString(R.string.delete_account_required));
                    return;
                }
                tilInput.setError(null);
                btn.setEnabled(false);

                boolean isKeywordOrOtp = "ELIMINAR".equalsIgnoreCase(trimmed)
                        || "DELETE".equalsIgnoreCase(trimmed)
                        || trimmed.matches("^\\d{6}$");
                String secretOrCode = isKeywordOrOtp ? trimmed : rawInput;
                String confirmation = ("ELIMINAR".equalsIgnoreCase(trimmed) || "DELETE".equalsIgnoreCase(trimmed))
                        ? trimmed : null;

                authRepository.deleteAccount(secretOrCode, null, confirmation).observe(getViewLifecycleOwner(), resource -> {
                    if (resource == null || resource.status == Resource.Status.LOADING) {
                        return;
                    }
                    if (!isAdded()) {
                        return;
                    }
                    if (resource.status == Resource.Status.SUCCESS) {
                        clearWebViewState();
                        dialog.dismiss();
                        Toast.makeText(requireContext(), R.string.delete_account_success, Toast.LENGTH_LONG).show();
                        Intent intent = new Intent(requireContext(), LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                    } else {
                        btn.setEnabled(true);
                        String err = resource.message != null ? resource.message : getString(R.string.state_error_message);
                        tilInput.setError(err);
                    }
                });
            });
        });

        dialog.show();
    }

    private void clearWebViewState() {
        try {
            android.webkit.CookieManager cm = android.webkit.CookieManager.getInstance();
            cm.removeAllCookies(null);
            cm.flush();
            android.webkit.WebStorage.getInstance().deleteAllData();
        } catch (Exception ignored) {
        }
    }

    /** Returns the active app language tag ("es" default, "en"). */
    private String currentLanguageTag() {
        LocaleListCompat locales = AppCompatDelegate.getApplicationLocales();
        return locales.isEmpty() ? "es" : locales.get(0).getLanguage();
    }

    private void updateLanguageLabel() {
        if (binding == null) return;
        binding.tvLanguageValue.setText("en".equals(currentLanguageTag())
                ? R.string.language_english : R.string.language_spanish);
    }

    /** Lets the user switch the whole app between Spanish and English. */
    private void showLanguageChooser() {
        int checked = "en".equals(currentLanguageTag()) ? 1 : 0;
        String[] options = {
                getString(R.string.language_spanish),
                getString(R.string.language_english)
        };
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.language_dialog_title)
                .setSingleChoiceItems(options, checked, (dialog, which) -> {
                    String tag = which == 1 ? "en" : "es";
                    dialog.dismiss();
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag));
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
