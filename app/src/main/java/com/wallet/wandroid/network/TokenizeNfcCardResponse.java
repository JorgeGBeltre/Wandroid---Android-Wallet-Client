package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

public class TokenizeNfcCardResponse {
    @SerializedName("paymentMethodId")
    public String paymentMethodId;

    @SerializedName("paymentToken")
    public String paymentToken;

    @SerializedName("provider")
    public String provider;

    @SerializedName("brand")
    public String brand;

    @SerializedName("last4")
    public String last4;

    @SerializedName("maskedNumber")
    public String maskedNumber;

    @SerializedName("expirationMonth")
    public String expirationMonth;

    @SerializedName("expirationYear")
    public String expirationYear;

    @SerializedName("cardholderName")
    public String cardholderName;

    @SerializedName("isDefault")
    public boolean isDefault;

    @SerializedName("createdAt")
    public String createdAt;
}
