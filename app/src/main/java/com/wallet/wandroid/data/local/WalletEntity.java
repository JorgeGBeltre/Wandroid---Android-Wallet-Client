package com.wallet.wandroid.data.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "wallets")
public class WalletEntity {
    @PrimaryKey
    @NonNull
    public String id;
    public String walletName;
    public String publicAddress;
    public String blockchainNetwork;
    public double balance;

    public WalletEntity() {
        this.id = "";
    }

    @Ignore
    public WalletEntity(@NonNull String id, String walletName, String publicAddress, String blockchainNetwork, double balance) {
        this.id = id;
        this.walletName = walletName;
        this.publicAddress = publicAddress;
        this.blockchainNetwork = blockchainNetwork;
        this.balance = balance;
    }
}
