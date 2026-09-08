package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

public class LogoutRequest {
    @SerializedName("refreshToken")
    public String refreshToken;

    public LogoutRequest(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}
