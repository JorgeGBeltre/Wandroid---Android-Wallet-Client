package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

public class SignupEmailRequest {
    @SerializedName("email")
    public String email;

    @SerializedName("password")
    public String password;

    @SerializedName("fullName")
    public String fullName;

    @SerializedName("phone")
    public String phone;

    public SignupEmailRequest(String email, String password, String fullName, String phone) {
        this.email = email;
        this.password = password;
        this.fullName = fullName;
        this.phone = phone;
    }
}
