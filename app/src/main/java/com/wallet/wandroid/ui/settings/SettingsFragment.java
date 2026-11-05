package com.wallet.wandroid.ui.settings;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import androidx.fragment.app.Fragment;
import com.wallet.wandroid.BuildConfig;
import com.wallet.wandroid.R;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.databinding.FragmentSettingsBinding;
import com.wallet.wandroid.domain.repository.AuthRepository;
import com.wallet.wandroid.ui.auth.LoginActivity;
import com.wallet.wandroid.ui.kyc.KycActivity;
import com.wallet.wandroid.ui.paypal.PayPalActivity;
import com.wallet.wandroid.ui.walletconnect.WalletConnectActivity;
import com.wallet.wandroid.util.BiometricAuthManager;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;

@AndroidEntryPoint
public class SettingsFragment extends Fragment {
    private FragmentSettingsBinding binding;

    @Inject
    TokenManager tokenManager;

    @Inject
    AuthRepository authRepository;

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
                if (!isAdded()) {
                    return;
                }
                Intent intent = new Intent(requireContext(), LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
            });
        });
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
