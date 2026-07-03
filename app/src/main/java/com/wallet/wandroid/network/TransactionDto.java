package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

/** One entry of GET /api/v1/wallet/transactions. */
public class TransactionDto {
    public String id;
    public String blockchainNetwork;
    public String fromAddress;
    public String toAddress;
    public double amount;
    public Double fee;
    public String txHash;
    public String status;
    public String createdAt;
    public String confirmedAt;
    @SerializedName("isIncoming")
    public boolean isIncoming;
}
