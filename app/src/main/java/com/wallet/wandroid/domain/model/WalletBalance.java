package com.wallet.wandroid.domain.model;

import java.util.List;

public class WalletBalance {
    private final double totalUsd;
    private final List<AssetBalance> assets;

    public WalletBalance(double totalUsd, List<AssetBalance> assets) {
        this.totalUsd = totalUsd;
        this.assets = assets;
    }

    public double getTotalUsd() { return totalUsd; }
    public List<AssetBalance> getAssets() { return assets; }
}
