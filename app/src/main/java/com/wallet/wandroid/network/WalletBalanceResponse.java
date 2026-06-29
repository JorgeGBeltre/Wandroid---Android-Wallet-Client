package com.wallet.wandroid.network;

import java.util.List;

/** Response of GET /api/v1/wallet/balance. */
public class WalletBalanceResponse {
    public double totalUsdValue;
    public List<AssetBalanceDto> assets;
}
