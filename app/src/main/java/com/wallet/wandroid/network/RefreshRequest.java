package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

/**
 * Body for POST /api/v1/auth/refresh.
 * Must match the backend's RefreshTokenCommand(string AccessToken, string RefreshToken).
 */
public class RefreshRequest {
    @SerializedName("accessToken")
    public String accessToken;

    @SerializedName("refreshToken")
    public String refreshToken;

    public RefreshRequest(String accessToken, String refreshToken) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
    }
}
