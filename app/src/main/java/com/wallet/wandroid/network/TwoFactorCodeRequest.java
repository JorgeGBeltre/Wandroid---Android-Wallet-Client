package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

/** Body for POST /api/v1/auth/2fa/verify and POST /api/v1/auth/2fa/disable. */
public class TwoFactorCodeRequest {
    @SerializedName("code")
    public String code;

    public TwoFactorCodeRequest(String code) {
        this.code = code;
    }
}
