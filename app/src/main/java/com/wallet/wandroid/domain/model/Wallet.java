package com.wallet.wandroid.domain.model;

public class Wallet {
    private final String id;
    private final String walletName;
    private final String publicAddress;
    private final String blockchainNetwork;
    private final double balance;

    public Wallet(String id, String walletName, String publicAddress, String blockchainNetwork, double balance) {
        this.id = id;
        this.walletName = walletName;
        this.publicAddress = publicAddress;
        this.blockchainNetwork = blockchainNetwork;
        this.balance = balance;
    }

    public String getId() { return id; }
    public String getWalletName() { return walletName; }
    public String getPublicAddress() { return publicAddress; }
    public String getBlockchainNetwork() { return blockchainNetwork; }
    public double getBalance() { return balance; }
}
