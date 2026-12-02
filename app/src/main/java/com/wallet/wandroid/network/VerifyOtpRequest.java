package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

public class VerifyOtpRequest {
    @SerializedName("sessionToken")
    public String sessionToken;

    @SerializedName("email")
    public String email;

    @SerializedName("phone")
    public String phone;

    @SerializedName("purpose")
    public String purpose;

    @SerializedName("code")
    public String code;

    public VerifyOtpRequest(String sessionToken, String email, String phone, String purpose, String code) {
        this.sessionToken = sessionToken;
        this.email = email;
        this.phone = phone;
        this.purpose = purpose;
        this.code = code;
    }
}
