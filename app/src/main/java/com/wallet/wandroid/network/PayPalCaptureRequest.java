package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;
import java.util.List;


public class PayPalCaptureRequest {
    public String orderId;
    public PayPalCaptureRequest(String orderId) { this.orderId = orderId; }
}
