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
            TextView tvChange = itemView.findViewById(R.id.tvAssetChange);
            TextView tvBalanceUsd = itemView.findViewById(R.id.tvAssetBalanceUsd);
            TextView tvBalanceTokens = itemView.findViewById(R.id.tvAssetBalanceTokens);

            tvName.setText(asset.getName());
            tvChange.setText(asset.getSymbol());
            tvChange.setTextColor(getResources().getColor(R.color.textSecondary));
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

        MaterialButton btnCreate = view.findViewById(R.id.btnCreateWallet);
        btnCreate.setOnClickListener(v -> {
            dialog.dismiss();
            Toast.makeText(requireContext(), "Creating new wallet (mock)...", Toast.LENGTH_SHORT).show();
        });

        MaterialButton btnManage = view.findViewById(R.id.btnManageWallets);
        btnManage.setOnClickListener(v -> {
            dialog.dismiss();
            binding.btnSettings.performClick();
        });

        dialog.setContentView(view);
        dialog.show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
