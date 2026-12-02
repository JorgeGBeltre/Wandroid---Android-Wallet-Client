package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

/** Body for POST /api/v1/auth/activate — confirms the emailed OTP for a pending account. */
public class ActivateRequest {
    @SerializedName("email")
    public String email;

    @SerializedName("code")
    public String code;

    public ActivateRequest(String email, String code) {
        this.email = email;
        this.code = code;
    }
}
