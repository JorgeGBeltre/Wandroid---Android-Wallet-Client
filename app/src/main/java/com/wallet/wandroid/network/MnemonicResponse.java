package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

/** Response body for POST /api/v1/wallet/mnemonic/export — the user's real wallet seed phrase. */
public class MnemonicResponse {
    @SerializedName("mnemonic")
    public String mnemonic;
}
