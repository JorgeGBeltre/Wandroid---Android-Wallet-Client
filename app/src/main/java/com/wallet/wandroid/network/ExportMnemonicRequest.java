package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

/** Body for POST /api/v1/wallet/mnemonic/export. Requires BOTH the account password and the emailed OTP code. */
public class ExportMnemonicRequest {
    @SerializedName("password")
    public String password;
    @SerializedName("code")
    public String code;

    public ExportMnemonicRequest(String password, String code) {
        this.password = password;
        this.code = code;
    }
}
