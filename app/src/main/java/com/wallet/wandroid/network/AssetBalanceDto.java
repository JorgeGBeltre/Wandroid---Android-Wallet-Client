package com.wallet.wandroid.network;

/** One asset row of GET /api/v1/wallet/balance. */
public class AssetBalanceDto {
    public String symbol;
    public String name;
    public double balance;
    public double usdValue;
    public String publicAddress;
}
