package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

/** One row of GET /api/v1/defi/yields (real DeFi APYs sourced from DeFiLlama by the backend). */
public class YieldDto {
    @SerializedName("project")
    public String project;

    @SerializedName("symbol")
    public String symbol;

    @SerializedName("apy")
    public double apy;

    @SerializedName("chain")
    public String chain;
}
