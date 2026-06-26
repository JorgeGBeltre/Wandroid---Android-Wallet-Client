package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;
import java.util.List;


public class PayPalCreateOrderRequest {
    public double amount;
    public String currency;
    public String description;
    public String returnUrl;
    public String cancelUrl;
    public PayPalCreateOrderRequest(double amount, String currency, String description) {
        this.amount = amount;
        this.currency = currency;
        this.description = description;
    }
}
