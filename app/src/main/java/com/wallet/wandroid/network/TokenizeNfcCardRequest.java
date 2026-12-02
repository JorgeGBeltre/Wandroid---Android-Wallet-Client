package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

public class TokenizeNfcCardRequest {
    @SerializedName("transactionId")
    public String transactionId;

    @SerializedName("deviceId")
    public String deviceId;

    @SerializedName("cardholderName")
    public String cardholderName;

    @SerializedName("cardData")
    public NfcCardData cardData;

    @SerializedName("billingAddress")
    public String billingAddress;

    public static class NfcCardData {
        @SerializedName("scheme")
        public String scheme;

        @SerializedName("aid")
        public String aid;

        @SerializedName("applicationLabel")
        public String applicationLabel;

        @SerializedName("pan")
        public String pan;

        @SerializedName("expirationMonth")
        public String expirationMonth;

        @SerializedName("expirationYear")
        public String expirationYear;

        @SerializedName("emvData")
        public String emvData;
    }
}
