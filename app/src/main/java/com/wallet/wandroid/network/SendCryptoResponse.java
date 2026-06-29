package com.wallet.wandroid.network;

/** Response of POST /api/v1/wallet/send. */
public class SendCryptoResponse {
    public boolean success;
    public String transactionHash;
    public String errorMessage;
}
