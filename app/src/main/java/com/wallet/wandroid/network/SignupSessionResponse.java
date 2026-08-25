package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

public class SignupSessionResponse {
    @SerializedName("success")
    public boolean success;

    @SerializedName("sessionToken")
    public String sessionToken;

    @SerializedName("accountStatus")
    public String accountStatus;

    @SerializedName("nextStep")
    public String nextStep;

    @SerializedName("emailVerified")
    public boolean emailVerified;

    @SerializedName("phoneVerified")
    public boolean phoneVerified;

    @SerializedName("termsAccepted")
    public boolean termsAccepted;

    @SerializedName("walletActivated")
    public boolean walletActivated;

    @SerializedName("maskedEmail")
    public String maskedEmail;

    @SerializedName("maskedPhone")
    public String maskedPhone;

    @SerializedName("userId")
    public String userId;

    @SerializedName("message")
    public String message;
}
