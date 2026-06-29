package com.wallet.wandroid.ui.settings;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.wallet.wandroid.databinding.FragmentSettingsBinding;
import com.wallet.wandroid.ui.auth.LoginActivity;
import com.wallet.wandroid.ui.kyc.KycActivity;
import com.wallet.wandroid.ui.paypal.PayPalActivity;
import com.wallet.wandroid.ui.walletconnect.WalletConnectActivity;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;

@AndroidEntryPoint
public class SettingsFragment extends Fragment {
    private FragmentSettingsBinding binding;

    @Inject
    TokenManager tokenManager;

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

        binding.btnDeveloperSettings.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), DeveloperSettingsActivity.class))
        );

        binding.switchBiometrics.setOnCheckedChangeListener((buttonView, isChecked) -> {
            Toast.makeText(requireContext(), "Biometrics " + (isChecked ? "enabled" : "disabled"), Toast.LENGTH_SHORT).show();
        });

        binding.btnLogout.setOnClickListener(v -> {
            tokenManager.clearSession();
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
