package com.wallet.wandroid.ui.explorer;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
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
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.FragmentExplorerBinding;
import com.wallet.wandroid.domain.model.Yield;
import com.wallet.wandroid.domain.usecase.GetYieldsUseCase;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.List;
import java.util.Locale;
import javax.inject.Inject;

@AndroidEntryPoint
public class ExplorerFragment extends Fragment {
    private FragmentExplorerBinding binding;

    @Inject
    GetYieldsUseCase getYieldsUseCase;

    private LinearLayout[] yieldCards;
    private TextView[] yieldTokens;
    private TextView[] yieldProviders;
    private TextView[] yieldApys;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentExplorerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        binding.btnSettings.setOnClickListener(v -> {
            BottomNavigationView bottomNav = requireActivity().findViewById(R.id.bottomNav);
            if (bottomNav != null) {
                bottomNav.setSelectedItemId(R.id.nav_settings);
            }
        });

        yieldCards = new LinearLayout[] { binding.yieldCard1, binding.yieldCard2, binding.yieldCard3 };
        yieldTokens = new TextView[] { binding.tvYield1Token, binding.tvYield2Token, binding.tvYield3Token };
        yieldProviders = new TextView[] { binding.tvYield1Provider, binding.tvYield2Provider, binding.tvYield3Provider };
        yieldApys = new TextView[] { binding.tvYield1Apy, binding.tvYield2Apy, binding.tvYield3Apy };

        populateStakingApps();
        populateNftApps();
        observeYields();
    }

    /**
     * Binds the yield cards to the backend's real DeFi APY feed (GET /api/v1/defi/yields).
     * Never fabricates a number: if the feed returns fewer entries than cards, the extra
     * cards are hidden; if it returns empty or errors, the APY shows the honest "—" placeholder.
     */
    private void observeYields() {
        getYieldsUseCase.execute().observe(getViewLifecycleOwner(), resource -> {
            if (resource == null) return;
            switch (resource.status) {
                case SUCCESS:
                    bindYields(resource.data);
                    break;
                case ERROR:
                    bindYields(null);
                    break;
                default:
                    break;
            }
        });
    }

    private void bindYields(List<Yield> yields) {
        int count = yields != null ? yields.size() : 0;
        for (int i = 0; i < yieldCards.length; i++) {
            if (i < count) {
                Yield y = yields.get(i);
                yieldCards[i].setVisibility(View.VISIBLE);
                if (y.getSymbol() != null && !y.getSymbol().isEmpty()) {
                    yieldTokens[i].setText(y.getSymbol());
                }
                if (y.getProject() != null && !y.getProject().isEmpty()) {
                    yieldProviders[i].setText(y.getProject());
                }
                yieldApys[i].setText(String.format(Locale.US, "%.2f%%", y.getApy()));
            } else if (count == 0) {
                // Feed down / empty — keep the card visible with the honest placeholder.
                yieldCards[i].setVisibility(View.VISIBLE);
                yieldApys[i].setText("—");
            } else {
                // Fewer real entries than card slots — hide the extras rather than show stale copy.
                yieldCards[i].setVisibility(View.GONE);
            }
        }
    }

    private void populateStakingApps() {
        LinearLayout container = binding.stakingContainer;
        container.removeAllViews();

        String[] titles = {"Lido", "RocketPool", "Marinade", "EigenLayer"};
        String[] descs = {"Largest liquid staking platform", "ETH liquid & node staking", "Solana liquid staking", "Popular restaking platform"};
        String[] urls = {"https://lido.fi", "https://rocketpool.net", "https://marinade.finance", "https://www.eigenlayer.xyz"};

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int i = 0; i < titles.length; i++) {
            View itemView = inflater.inflate(R.layout.item_dapp, container, false);

            TextView tvTitle = itemView.findViewById(R.id.tvDappTitle);
            TextView tvDesc = itemView.findViewById(R.id.tvDappDesc);
            View btnOpen = itemView.findViewById(R.id.btnOpenDapp);
            ImageView ivLogo = itemView.findViewById(R.id.ivDappLogo);

            tvTitle.setText(titles[i]);
            tvDesc.setText(descs[i]);

            final String url = urls[i];
            btnOpen.setOnClickListener(v -> openDapp(url));

            ivLogo.setImageResource(android.R.drawable.ic_menu_compass);
            ivLogo.setColorFilter(getResources().getColor(R.color.accent));

            container.addView(itemView);
        }
    }

    private void populateNftApps() {
        LinearLayout container = binding.nftContainer;
        container.removeAllViews();

        String[] titles = {"Opensea", "MagicEden", "Blur", "Foundation"};
        String[] descs = {"Marketplace to buy & sell NFTs", "Offers wide range of NFTs", "DeFi NFT marketplace", "Discover & collect digital art"};
        String[] urls = {"https://opensea.io", "https://magiceden.io", "https://blur.io", "https://foundation.app"};

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int i = 0; i < titles.length; i++) {
            View itemView = inflater.inflate(R.layout.item_dapp, container, false);

            TextView tvTitle = itemView.findViewById(R.id.tvDappTitle);
            TextView tvDesc = itemView.findViewById(R.id.tvDappDesc);
            View btnOpen = itemView.findViewById(R.id.btnOpenDapp);
            ImageView ivLogo = itemView.findViewById(R.id.ivDappLogo);

            tvTitle.setText(titles[i]);
            tvDesc.setText(descs[i]);

            final String url = urls[i];
            btnOpen.setOnClickListener(v -> openDapp(url));

            ivLogo.setImageResource(android.R.drawable.ic_menu_compass);
            ivLogo.setColorFilter(getResources().getColor(R.color.goldAccent));

            container.addView(itemView);
        }
    }

    /** Opens the dApp's real website in the user's browser. No fabricated in-app claims. */
    private void openDapp(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(requireContext(), R.string.dapp_open_failed, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
