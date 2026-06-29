package com.wallet.wandroid.network;

/** Response of POST /api/v1/wallet/ret/resolve — the recipient's on-chain address. */
public class ResolveRetResponse {
    public String toAddress;
    public String blockchainNetwork;
    public String recipientName;
}
