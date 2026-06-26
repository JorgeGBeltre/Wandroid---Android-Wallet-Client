package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;
import java.util.List;


public class PayPalOrderResponse {
    public String orderId;
    public String approvalUrl;
    public String status;
}
