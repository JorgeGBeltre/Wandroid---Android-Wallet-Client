package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;
import java.util.List;


public class PayPalCaptureResponse {
    public boolean success;
    public String transactionId;
    public double amount;
    public String currency;
    public String status;
}

// ===== KYC DTOs =====
