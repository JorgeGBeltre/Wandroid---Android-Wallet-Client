package com.wallet.wandroid.ui.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.button.MaterialButton;
import com.wallet.wandroid.R;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.databinding.FragmentHomeBinding;
import com.wallet.wandroid.domain.model.AssetBalance;
import com.wallet.wandroid.domain.model.Wallet;
import com.wallet.wandroid.domain.model.WalletBalance;
import com.wallet.wandroid.presentation.viewmodel.HomeViewModel;
import com.wallet.wandroid.ui.common.StateView;
import com.wallet.wandroid.ui.receive.ReceiveActivity;
import com.wallet.wandroid.ui.send.SendActivity;
import com.wallet.wandroid.ui.swap.SwapActivity;
import com.wallet.wandroid.ui.transactions.TransactionsActivity;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.List;

@AndroidEntryPoint
public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;
    private StateView stateView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        binding.btnNavSend.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), SendActivity.class));
        });

        binding.btnNavReceive.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), ReceiveActivity.class));
        });

        binding.btnNavSwap.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), SwapActivity.class));
        });

        binding.btnNavRamp.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), com.wallet.wandroid.ui.swapped.SwappedActivity.class));
        });

        binding.btnAllActivity.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), TransactionsActivity.class));
        });

        binding.btnSettings.setOnClickListener(v -> {
            BottomNavigationView bottomNav = requireActivity().findViewById(R.id.bottomNav);
            if (bottomNav != null) {
                bottomNav.setSelectedItemId(R.id.nav_settings);
            }
        });

        binding.walletSelectorLayout.setOnClickListener(v -> showWalletSelectorDialog());

        stateView = new StateView(view.findViewById(R.id.stateContainer));

        setupObservers();
        viewModel.loadWallets(false);
        viewModel.loadBalance();
    }

    private void setupObservers() {
        viewModel.getWalletsState().observe(getViewLifecycleOwner(), resource -> {
            if (resource != null) {
                switch (resource.status) {
                    case LOADING:
                        binding.progressBar.setVisibility(View.VISIBLE);
                        break;
                    case SUCCESS:
                        binding.progressBar.setVisibility(View.GONE);
                        bindWallets(resource.data);
                        break;
                    case ERROR:
                        binding.progressBar.setVisibility(View.GONE);
                        Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show();
                        break;
                }
            }
        });

        viewModel.getBalanceState().observe(getViewLifecycleOwner(), resource -> {
            if (resource == null) return;
            switch (resource.status) {
                case SUCCESS:
                    if (resource.data != null) {
                        bindBalance(resource.data);
                        List<AssetBalance> assets = resource.data.getAssets();
                        if (assets == null || assets.isEmpty()) {
                            binding.assetsContainer.setVisibility(View.GONE);
                            stateView.showEmpty(R.string.assets_empty_title, R.string.assets_empty_message);
                        } else {
                            binding.assetsContainer.setVisibility(View.VISIBLE);
                            stateView.hide();
                        }
                    }
                    break;
                case ERROR:
                    binding.assetsContainer.setVisibility(View.GONE);
                    stateView.showError(R.string.assets_error_title, R.string.state_error_message,
                            R.string.action_retry, v -> viewModel.loadBalance());
                    break;
                default:
                    break;
            }
        });
    }

    private void bindWallets(List<Wallet> wallets) {
        if (wallets != null && !wallets.isEmpty()) {
            binding.tvWalletName.setText(wallets.get(0).getWalletName());
        }
    }

    private void bindBalance(WalletBalance balance) {
        binding.tvBalance.setText(String.format("%.2f USD", balance.getTotalUsd()));
        renderAssets(balance.getAssets());
    }

    private void renderAssets(List<AssetBalance> assets) {
        LinearLayout assetsContainer = binding.assetsContainer;
        assetsContainer.removeAllViews();
        if (assets == null) return;

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (AssetBalance asset : assets) {
            View itemView = inflater.inflate(R.layout.item_asset, assetsContainer, false);

            ImageView ivIcon = itemView.findViewById(R.id.ivAssetIcon);
            TextView tvName = itemView.findViewById(R.id.tvAssetName);
            TextView tvBalanceUsd = itemView.findViewById(R.id.tvAssetBalanceUsd);
            TextView tvBalanceTokens = itemView.findViewById(R.id.tvAssetBalanceTokens);

            tvName.setText(asset.getName());
            tvBalanceUsd.setText(String.format("$%.2f", asset.getUsdValue()));
            tvBalanceTokens.setText(String.format("%s %s", trimAmount(asset.getBalance()), asset.getSymbol()));

            ivIcon.setImageResource(android.R.drawable.ic_menu_compass);
            ivIcon.setColorFilter(getResources().getColor(R.color.white));

            assetsContainer.addView(itemView);
        }
    }

    private String trimAmount(double value) {
        // Show up to 6 decimals without trailing zeros (crypto-friendly).
        return new java.math.BigDecimal(String.valueOf(value)).stripTrailingZeros().toPlainString();
    }

    private void showWalletSelectorDialog() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        View view = getLayoutInflater().inflate(R.layout.dialog_wallet_selector, null);

        LinearLayout walletListContainer = view.findViewById(R.id.walletListContainer);
        populateWalletList(walletListContainer);

        // The backend exposes no create-wallet endpoint (see ApiService.java), so we do NOT
        // fabricate a wallet client-side. Disable the affordance and state it honestly until
        // a real endpoint exists.
        MaterialButton btnCreate = view.findViewById(R.id.btnCreateWallet);
        btnCreate.setEnabled(false);
        btnCreate.setOnClickListener(v ->
            Toast.makeText(requireContext(), R.string.wallet_create_unavailable, Toast.LENGTH_SHORT).show());

        MaterialButton btnManage = view.findViewById(R.id.btnManageWallets);
        btnManage.setOnClickListener(v -> {
            dialog.dismiss();
            binding.btnSettings.performClick();
        });

        dialog.setContentView(view);
        dialog.show();
    }

    /**
     * Fills the wallet selector's dynamic container with one row per real wallet.
     * Never fabricates a number: USD amounts come from the matching asset in the
     * already-loaded balance; if no match exists, the native balance + symbol is shown.
     */
    private void populateWalletList(LinearLayout container) {
        container.removeAllViews();

        List<Wallet> wallets = null;
        Resource<List<Wallet>> walletsResource = viewModel.getWalletsState().getValue();
        if (walletsResource != null && walletsResource.status == Resource.Status.SUCCESS) {
            wallets = walletsResource.data;
        }

        WalletBalance balance = null;
        Resource<WalletBalance> balanceResource = viewModel.getBalanceState().getValue();
        if (balanceResource != null && balanceResource.status == Resource.Status.SUCCESS) {
            balance = balanceResource.data;
        }

        LayoutInflater inflater = LayoutInflater.from(requireContext());

        if (wallets != null && !wallets.isEmpty()) {
            for (int i = 0; i < wallets.size(); i++) {
                Wallet wallet = wallets.get(i);
                addWalletRow(container, inflater, wallet.getWalletName(), wallet.getBalance(),
                        wallet.getBlockchainNetwork(), balance, i == 0);
            }
        } else {
            // Wallets not yet loaded — fall back to the active wallet already shown in the
            // Home header, never a fake row.
            CharSequence activeName = binding.tvWalletName.getText();
            if (activeName != null && activeName.length() > 0) {
                addWalletRow(container, inflater, activeName.toString(), null, null, balance, true);
            }
        }
    }

    private void addWalletRow(LinearLayout container, LayoutInflater inflater, String walletName,
            Double nativeBalance, String blockchainNetwork, WalletBalance balance, boolean isActive) {
        View row = inflater.inflate(R.layout.item_wallet_selector_row, container, false);

        TextView tvName = row.findViewById(R.id.walletRowName);
        TextView tvBalance = row.findViewById(R.id.walletRowBalance);
        ImageView ivActive = row.findViewById(R.id.walletRowActiveIcon);

        tvName.setText(walletName);
        tvBalance.setText(resolveBalanceText(blockchainNetwork, nativeBalance, balance));

        if (isActive) {
            row.setBackgroundResource(R.drawable.bg_wallet_row_selected);
            ivActive.setVisibility(View.VISIBLE);
        } else {
            row.setBackgroundResource(R.drawable.bg_surface_card_outline);
            ivActive.setVisibility(View.GONE);
        }

        container.addView(row);
    }

    /**
     * Resolves the display balance for a wallet row: prefers the matching asset's real USD
     * value from the loaded WalletBalance (matched by symbol/network); falls back to the
     * wallet's own native balance + symbol; never a hardcoded number.
     */
    private String resolveBalanceText(String blockchainNetwork, Double nativeBalance, WalletBalance balance) {
        String symbol = symbolForNetwork(blockchainNetwork);

        if (balance != null && balance.getAssets() != null && symbol != null) {
            for (AssetBalance asset : balance.getAssets()) {
                if (symbol.equalsIgnoreCase(asset.getSymbol())) {
                    return String.format(java.util.Locale.US, "$%,.2f", asset.getUsdValue());
                }
            }
        }

        if (nativeBalance != null) {
            String shownSymbol = symbol != null ? symbol : blockchainNetwork;
            return trimAmount(nativeBalance) + (shownSymbol != null ? " " + shownSymbol : "");
        }

        return "—";
    }

    private String symbolForNetwork(String network) {
        if (network == null) return null;
        String upper = network.toUpperCase(java.util.Locale.US);
        if (upper.startsWith("SOL")) return "SOL";
        if (upper.startsWith("ETH")) return "ETH";
        if (upper.startsWith("BTC")) return "BTC";
        return network;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
