package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;
import java.util.List;


public class AuthResponse {
    public boolean success;
    public String message;
    public String token;
    public String refreshToken;
    public UserDto user;
}
