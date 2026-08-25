package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

public class AcceptTermsRequest {
    @SerializedName("sessionToken")
    public String sessionToken;

    @SerializedName("email")
    public String email;

    @SerializedName("termsVersion")
    public String termsVersion;

    @SerializedName("privacyPolicyVersion")
    public String privacyPolicyVersion;

    public AcceptTermsRequest(String sessionToken, String email, String termsVersion, String privacyPolicyVersion) {
        this.sessionToken = sessionToken;
        this.email = email;
        this.termsVersion = termsVersion;
        this.privacyPolicyVersion = privacyPolicyVersion;
    }
}
