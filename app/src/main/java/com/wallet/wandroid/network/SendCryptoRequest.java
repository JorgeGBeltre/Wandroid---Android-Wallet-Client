package com.wallet.wandroid.network;

import java.math.BigDecimal;

/** Body for POST /api/v1/wallet/send. */
public class SendCryptoRequest {
    public String blockchainNetwork;
    public String toAddress;
    public BigDecimal amount;
    public String otpCode;

    public SendCryptoRequest(String blockchainNetwork, String toAddress, BigDecimal amount, String otpCode) {
        this.blockchainNetwork = blockchainNetwork;
        this.toAddress = toAddress;
        this.amount = amount;
        this.otpCode = otpCode;
    }
}
