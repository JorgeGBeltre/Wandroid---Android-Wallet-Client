package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

public class SignupPhoneRequest {
    @SerializedName("phone")
    public String phone;

    @SerializedName("fullName")
    public String fullName;

    @SerializedName("email")
    public String email;

    public SignupPhoneRequest(String phone, String fullName, String email) {
        this.phone = phone;
        this.fullName = fullName;
        this.email = email;
    }
}
