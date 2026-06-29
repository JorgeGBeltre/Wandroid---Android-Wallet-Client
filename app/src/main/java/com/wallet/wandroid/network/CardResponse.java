package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;
import java.util.List;


public class CardResponse {
    public String id;
    public String cardholderName;
    public String last4Digits;
    public String maskedNumber;
    public String expirationMonth;
    public String expirationYear;
    public String cardType;
    public String cardCategory;
    public boolean isDefault;
    public String cardSkin;
}

// ===== PayPal DTOs =====
