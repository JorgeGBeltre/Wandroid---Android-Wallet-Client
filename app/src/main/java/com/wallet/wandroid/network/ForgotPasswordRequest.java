package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

public class ForgotPasswordRequest {
    @SerializedName("email")
    public String email;

    public ForgotPasswordRequest(String email) {
        this.email = email;
    }
}
