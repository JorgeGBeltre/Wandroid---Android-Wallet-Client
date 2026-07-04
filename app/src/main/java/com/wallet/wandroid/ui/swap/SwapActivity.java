package com.wallet.wandroid.ui.swap;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.ActivitySwapBinding;
import dagger.hilt.android.AndroidEntryPoint;

/**
 * Swap screen.
 *
 * On-chain swap is not yet available: the backend swap flow is intentionally
 * disabled and there is no rate/quote source wired into the app. This screen
 * therefore never quotes or executes a conversion. It renders a read-only
 * "not available" state — the output amounts stay at "—" and the swap action is
 * disabled. This deliberately avoids showing any fabricated exchange rate or
 * conversion figure to the user.
 */
@AndroidEntryPoint
public class SwapActivity extends AppCompatActivity {
    private ActivitySwapBinding binding;
    private boolean isEthToTokens = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySwapBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());

        // Swap is not available yet: never compute a rate or execute a conversion.
        clearOutputs();
        disableSwapAction();

        // Cosmetic from/to toggle only — it swaps the asset labels but never
        // derives an output amount (which would require a real rate source).
        binding.btnInvert.setOnClickListener(v -> {
            isEthToTokens = !isEthToTokens;
            if (isEthToTokens) {
                binding.etAmountFrom.setHint(R.string.swap_hint_eth);
                binding.btnSelectFrom.setText(R.string.swap_asset_eth);
                binding.btnSelectTo.setText(R.string.swap_select_asset);
                binding.tvBalanceFrom.setText(R.string.swap_balance_eth);
            } else {
                binding.etAmountFrom.setHint(R.string.swap_hint_usd);
                binding.btnSelectFrom.setText(R.string.swap_asset_usd);
                binding.btnSelectTo.setText(R.string.swap_asset_eth);
                binding.tvBalanceFrom.setText(R.string.swap_balance_usd);
            }
            binding.etAmountFrom.setText("");
            clearOutputs();
        });

        binding.btnSelectFrom.setOnClickListener(v ->
            Toast.makeText(this, R.string.swap_select_in_development, Toast.LENGTH_SHORT).show()
        );
        binding.btnSelectTo.setOnClickListener(v ->
            Toast.makeText(this, R.string.swap_select_in_development, Toast.LENGTH_SHORT).show()
        );
    }

    /** Keep both output fields at the "no quote available" placeholder. */
    private void clearOutputs() {
        binding.tvAmountFromUsd.setText(R.string.swap_value_unavailable);
        binding.tvAmountTo.setText(R.string.swap_value_unavailable);
    }

    /** Grey out and disable the swap action while the feature is unavailable. */
    private void disableSwapAction() {
        binding.btnSwapAction.setText(R.string.swap_unavailable);
        binding.btnSwapAction.setEnabled(false);
        binding.btnSwapAction.setAlpha(0.5f);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
