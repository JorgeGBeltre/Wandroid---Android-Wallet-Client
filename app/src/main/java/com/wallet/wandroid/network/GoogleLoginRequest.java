package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;
import java.util.List;


public class GoogleLoginRequest {
    @SerializedName("idToken")
    public String idToken;
    public GoogleLoginRequest(String idToken) { this.idToken = idToken; }
}
