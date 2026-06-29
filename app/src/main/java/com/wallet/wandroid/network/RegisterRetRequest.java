package com.wallet.wandroid.network;

/** Body for POST /api/v1/wallet/ret/register — the receiver's current rotating Entry Token. */
public class RegisterRetRequest {
    public String ret;

    public RegisterRetRequest(String ret) {
        this.ret = ret;
    }
}
