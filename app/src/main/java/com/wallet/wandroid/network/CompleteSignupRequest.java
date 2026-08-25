package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

public class CompleteSignupRequest {
    @SerializedName("sessionToken")
    public String sessionToken;

    @SerializedName("email")
    public String email;

    public CompleteSignupRequest(String sessionToken, String email) {
        this.sessionToken = sessionToken;
        this.email = email;
    }
}
