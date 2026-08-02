package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;
import java.util.List;


public class AddCardRequest {
    public String cardholderName;
    public String cardToken;
    public String last4Digits;
    public String expirationMonth;
    public String expirationYear;
    public String cardType;
    public String cardCategory;
    public String billingAddress;
    public String cardSkin;
}
