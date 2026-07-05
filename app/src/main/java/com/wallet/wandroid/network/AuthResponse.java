package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

public class AuthResponse {
    @SerializedName("success")
    public boolean success;

    @SerializedName("accessToken")
    public String accessToken;

    @SerializedName("refreshToken")
    public String refreshToken;

    @SerializedName("email")
    public String email;

    @SerializedName("fullName")
    public String fullName;

    @SerializedName("errorMessage")
    public String errorMessage;

    @SerializedName("userId")
    public String userId;

    @SerializedName("kycStatus")
    public String kycStatus;

    @SerializedName("requiresTwoFactor")
    public boolean requiresTwoFactor;
}
