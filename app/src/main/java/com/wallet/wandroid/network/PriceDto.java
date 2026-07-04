package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

/** One row of GET /api/v1/wallet/prices. */
public class PriceDto {
    @SerializedName("symbol")
    public String symbol;

    @SerializedName("usdPrice")
    public double usdPrice;
}
