package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

public class SwappedModels {

    public static class SwappedGetWidgetUrlRequest {
        @SerializedName("currencyCode")
        public String currencyCode;

        @SerializedName("walletAddress")
        public String walletAddress;

        @SerializedName("baseCurrencyCode")
        public String baseCurrencyCode;

        @SerializedName("baseCurrencyAmount")
        public Double baseCurrencyAmount;

        @SerializedName("quoteCurrencyAmount")
        public Double quoteCurrencyAmount;

        @SerializedName("baseCountry")
        public String baseCountry;

        @SerializedName("method")
        public String method;

        public SwappedGetWidgetUrlRequest() {}

        public SwappedGetWidgetUrlRequest(String currencyCode, String walletAddress, String baseCurrencyCode, Double baseCurrencyAmount) {
            this.currencyCode = currencyCode;
            this.walletAddress = walletAddress;
            this.baseCurrencyCode = baseCurrencyCode;
            this.baseCurrencyAmount = baseCurrencyAmount;
        }
    }

    public static class SwappedGetOfframpWidgetUrlRequest {
        @SerializedName("cryptoCurrencyCode")
        public String cryptoCurrencyCode;

        @SerializedName("fiatCurrencyCode")
        public String fiatCurrencyCode;

        @SerializedName("cryptoCurrencyAmount")
        public Double cryptoCurrencyAmount;

        @SerializedName("fiatCurrencyAmount")
        public Double fiatCurrencyAmount;

        @SerializedName("baseCountry")
        public String baseCountry;

        public SwappedGetOfframpWidgetUrlRequest() {}

        public SwappedGetOfframpWidgetUrlRequest(String cryptoCurrencyCode, String fiatCurrencyCode) {
            this.cryptoCurrencyCode = cryptoCurrencyCode;
            this.fiatCurrencyCode = fiatCurrencyCode;
        }
    }

    public static class SwappedWidgetUrlResponse {
        @SerializedName("url")
        public String url;

        @SerializedName("signature")
        public String signature;

        @SerializedName("apiKey")
        public String apiKey;
    }

    public static class SwappedPricingRequest {
        @SerializedName("payment_method")
        public String paymentMethod = "creditcard";

        @SerializedName("fiat_currency")
        public String fiatCurrency = "USD";

        @SerializedName("fiat_amount")
        public Double fiatAmount;

        @SerializedName("crypto_currency")
        public String cryptoCurrency = "ETH";

        @SerializedName("crypto_amount")
        public Double cryptoAmount;

        @SerializedName("region")
        public String region = "US";

        public SwappedPricingRequest() {}

        public SwappedPricingRequest(String cryptoCurrency, String fiatCurrency, Double fiatAmount) {
            this.cryptoCurrency = cryptoCurrency;
            this.fiatCurrency = fiatCurrency;
            this.fiatAmount = fiatAmount;
        }
    }

    public static class SwappedPricingResponse {
        @SerializedName("success")
        public boolean success;

        @SerializedName("data")
        public SwappedPricingData data;
    }

    public static class SwappedPricingData {
        @SerializedName("crypto_amount")
        public Double cryptoAmount;

        @SerializedName("crypto_currency")
        public String cryptoCurrency;

        @SerializedName("crypto_unit_price")
        public Double cryptoUnitPrice;

        @SerializedName("network_fee")
        public Double networkFee;

        @SerializedName("fiat_amount_incl_fees")
        public Double fiatAmountInclFees;

        @SerializedName("fiat_amount_excl_fees")
        public Double fiatAmountExclFees;

        @SerializedName("fiat_currency")
        public String fiatCurrency;

        @SerializedName("processing_fee")
        public Double processingFee;
    }
}
