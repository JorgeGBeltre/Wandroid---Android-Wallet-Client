package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;
import java.util.List;


public class LoginRequest {
    public String email;
    public String password;
    public LoginRequest(String email, String password) {
        this.email = email;
        this.password = password;
    }
}
