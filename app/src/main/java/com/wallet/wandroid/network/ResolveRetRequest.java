package com.wallet.wandroid.network;

/** Body for POST /api/v1/wallet/ret/resolve — resolves a scanned RET to a recipient address. */
public class ResolveRetRequest {
    public String ret;
    public String blockchainNetwork;

    public ResolveRetRequest(String ret, String blockchainNetwork) {
        this.ret = ret;
        this.blockchainNetwork = blockchainNetwork;
    }
}
