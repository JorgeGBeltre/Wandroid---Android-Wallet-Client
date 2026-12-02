package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

/** Body for POST /api/v1/auth/login/verify-2fa — completes a password login that required a TOTP code. */
public class VerifyLogin2faRequest {
    @SerializedName("email")
    public String email;

    @SerializedName("password")
    public String password;

    @SerializedName("code")
    public String code;

    public VerifyLogin2faRequest(String email, String password, String code) {
        this.email = email;
        this.password = password;
        this.code = code;
    }
}
