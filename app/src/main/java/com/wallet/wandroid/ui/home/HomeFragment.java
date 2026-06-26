package com.wallet.wandroid.ui.home;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.wallet.wandroid.databinding.FragmentHomeBinding;
import com.wallet.wandroid.domain.model.Wallet;
import com.wallet.wandroid.presentation.viewmodel.HomeViewModel;
import com.wallet.wandroid.presentation.viewmodel.TransactionsViewModel;
import com.wallet.wandroid.ui.receive.ReceiveActivity;
import com.wallet.wandroid.ui.send.SendActivity;
import com.wallet.wandroid.ui.transactions.TransactionsActivity;
import com.wallet.wandroid.ui.transactions.TransactionsAdapter;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.List;

@AndroidEntryPoint
public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private HomeViewModel viewModel;
    private TransactionsViewModel transactionsViewModel;
    private TransactionsAdapter transactionsAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(this).get(HomeViewModel.class);
        transactionsViewModel = new ViewModelProvider(this).get(TransactionsViewModel.class);

        binding.tvUserName.setText("Hola, " + viewModel.getUserName() + " 👋");

        binding.btnNavSend.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), SendActivity.class));
        });

        binding.btnNavReceive.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), ReceiveActivity.class));
        });

        binding.btnNavHistory.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), TransactionsActivity.class));
        });

        binding.btnSeeAllTransactions.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), TransactionsActivity.class));
        });

        // Copy address functionality
        binding.btnCopyAddress.setOnClickListener(v -> {
            CharSequence address = binding.tvAddress.getText();
            if (address != null && !address.toString().equals("0x...")) {
                ClipboardManager clipboard = (ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("Dirección Wallet", address);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(clip);
                    Toast.makeText(requireContext(), "Dirección copiada al portapapeles", Toast.LENGTH_SHORT).show();
                }
            }
        });

        setupRecyclerView();
        setupObservers();
        viewModel.loadWallets(false);
        transactionsViewModel.loadTransactions(false);
    }

    private void setupRecyclerView() {
        binding.rvRecentTransactions.setLayoutManager(new LinearLayoutManager(requireContext()));
        transactionsAdapter = new TransactionsAdapter();
        binding.rvRecentTransactions.setAdapter(transactionsAdapter);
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

        transactionsViewModel.getTransactionsState().observe(getViewLifecycleOwner(), resource -> {
            if (resource != null) {
                switch (resource.status) {
                    case SUCCESS:
                        if (resource.data != null) {
                            // Show only the 4 most recent transactions on the dashboard
                            List<com.wallet.wandroid.domain.model.Transaction> recentList = resource.data;
                            if (recentList.size() > 4) {
                                recentList = recentList.subList(0, 4);
                            }
                            transactionsAdapter.setItems(recentList);
                        }
                        break;
                    case ERROR:
                        Toast.makeText(requireContext(), resource.message, Toast.LENGTH_SHORT).show();
                        break;
                }
            }
        });
    }

    private void bindWallets(List<Wallet> wallets) {
        if (wallets != null && !wallets.isEmpty()) {
            Wallet primary = wallets.get(0);
            binding.tvBalance.setText(String.format("%.4f %s", primary.getBalance(), primary.getBlockchainNetwork()));
            binding.tvAddress.setText(primary.getPublicAddress());
        }
    }
}

