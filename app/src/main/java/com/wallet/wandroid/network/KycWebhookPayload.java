package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;
import java.util.List;


public class KycWebhookPayload {
    public String userId;
    public String status;
    public String reason;
    public String signature;
}
