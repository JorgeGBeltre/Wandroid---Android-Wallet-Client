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
import com.wallet.wandroid.domain.model.Wallet;
import com.wallet.wandroid.presentation.viewmodel.HomeViewModel;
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

        setupObservers();
        viewModel.loadWallets(false);
        renderAssetsList();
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
    }

    private void bindWallets(List<Wallet> wallets) {
        if (wallets != null && !wallets.isEmpty()) {
            Wallet primary = wallets.get(0);
            binding.tvBalance.setText(String.format("%.2f USD", primary.getBalance() * 3200)); // scale to simulated USD
            binding.tvWalletName.setText(primary.getWalletName());
        }
    }

    private void renderAssetsList() {
        LinearLayout assetsContainer = binding.assetsContainer;
        assetsContainer.removeAllViews();

        String[] names = {"Avalanche", "Bitcoin", "Dogecoin", "Ethereum", "Polygon", "Solana"};
        String[] tickers = {"AVAX", "BTC", "DOGE", "ETH", "POL", "SOL"};
        String[] changes = {"+5.73%", "+0.64%", "+1.28%", "+0.63%", "-0.87%", "+6.08%"};
        boolean[] isPositive = {true, true, true, true, false, true};

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int i = 0; i < names.length; i++) {
            View itemView = inflater.inflate(R.layout.item_asset, assetsContainer, false);

            ImageView ivIcon = itemView.findViewById(R.id.ivAssetIcon);
            TextView tvName = itemView.findViewById(R.id.tvAssetName);
            TextView tvChange = itemView.findViewById(R.id.tvAssetChange);
            TextView tvBalanceUsd = itemView.findViewById(R.id.tvAssetBalanceUsd);
            TextView tvBalanceTokens = itemView.findViewById(R.id.tvAssetBalanceTokens);

            tvName.setText(names[i]);
            tvChange.setText(changes[i]);
            tvChange.setTextColor(getResources().getColor(isPositive[i] ? R.color.success : R.color.error));
            tvBalanceUsd.setText("$0.00");
            tvBalanceTokens.setText("0 " + tickers[i]);

            // Set system indicators as mock icons
            ivIcon.setImageResource(android.R.drawable.ic_menu_compass);
            ivIcon.setColorFilter(getResources().getColor(R.color.white));

            assetsContainer.addView(itemView);
        }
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
