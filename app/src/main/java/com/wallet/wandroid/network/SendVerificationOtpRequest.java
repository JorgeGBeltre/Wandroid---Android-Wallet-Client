package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

public class SendVerificationOtpRequest {
    @SerializedName("sessionToken")
    public String sessionToken;

    @SerializedName("email")
    public String email;

    @SerializedName("phone")
    public String phone;

    @SerializedName("purpose")
    public String purpose;

    public SendVerificationOtpRequest(String sessionToken, String email, String phone, String purpose) {
        this.sessionToken = sessionToken;
        this.email = email;
        this.phone = phone;
        this.purpose = purpose;
    }
}
