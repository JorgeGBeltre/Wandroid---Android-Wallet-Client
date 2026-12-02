package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;
import java.math.BigDecimal;

/** Body for POST /api/v1/wallet/send. */
public class SendCryptoRequest {
    @SerializedName("blockchainNetwork")
    public String blockchainNetwork;

    @SerializedName("toAddress")
    public String toAddress;

    @SerializedName("amount")
    public BigDecimal amount;

    @SerializedName("otpCode")
    public String otpCode;

    @SerializedName("tokenSymbol")
    public String tokenSymbol;

    public SendCryptoRequest(String blockchainNetwork, String toAddress, BigDecimal amount, String otpCode) {
        this(blockchainNetwork, toAddress, amount, otpCode, null);
    }

    public SendCryptoRequest(String blockchainNetwork, String toAddress, BigDecimal amount, String otpCode, String tokenSymbol) {
        this.blockchainNetwork = blockchainNetwork;
        this.toAddress = toAddress;
        this.amount = amount;
        this.otpCode = otpCode;
        this.tokenSymbol = tokenSymbol;
    }
}
