package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

/** Response of POST /api/v1/auth/2fa/enable — the real TOTP secret + otpauth URI to render as a QR. */
public class TwoFactorSetupResponse {
    @SerializedName("secret")
    public String secret;

    @SerializedName("otpauthUri")
    public String otpauthUri;
}
