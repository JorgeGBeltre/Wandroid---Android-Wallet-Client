package com.wallet.wandroid.domain.model;

public class AssetBalance {
    private final String symbol;
    private final String name;
    private final double balance;
    private final double usdValue;

    public AssetBalance(String symbol, String name, double balance, double usdValue) {
        this.symbol = symbol;
        this.name = name;
        this.balance = balance;
        this.usdValue = usdValue;
    }

    public String getSymbol() { return symbol; }
    public String getName() { return name; }
    public double getBalance() { return balance; }
    public double getUsdValue() { return usdValue; }
}
