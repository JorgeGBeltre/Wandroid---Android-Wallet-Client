package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

public class ResetPasswordRequest {
    @SerializedName("email")
    public String email;

    @SerializedName("code")
    public String code;

    @SerializedName("newPassword")
    public String newPassword;

    public ResetPasswordRequest(String email, String code, String newPassword) {
        this.email = email;
        this.code = code;
        this.newPassword = newPassword;
    }
}
