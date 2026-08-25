package com.wallet.wandroid.network;

import com.google.gson.annotations.SerializedName;

public class AuthResponse {
    @SerializedName("success")
    public boolean success;

    @SerializedName("accessToken")
    public String accessToken;

    @SerializedName("refreshToken")
    public String refreshToken;

    @SerializedName("email")
    public String email;

    @SerializedName("fullName")
    public String fullName;

    @SerializedName("errorMessage")
    public String errorMessage;

    @SerializedName("userId")
    public String userId;

    @SerializedName("kycStatus")
    public String kycStatus;

    @SerializedName("requiresTwoFactor")
    public boolean requiresTwoFactor;

    @SerializedName("accountStatus")
    public String accountStatus;

    @SerializedName("onboardingRequired")
    public boolean onboardingRequired;

    @SerializedName("nextStep")
    public String nextStep;

    @SerializedName("emailVerified")
    public boolean emailVerified;

    @SerializedName("phoneVerified")
    public boolean phoneVerified;

    @SerializedName("termsAccepted")
    public boolean termsAccepted;

    @SerializedName("walletActivated")
    public boolean walletActivated;

    @SerializedName("signupSessionToken")
    public String signupSessionToken;

    public String getEmail() { return email; }
    public String getAccessToken() { return accessToken; }
    public String getRefreshToken() { return refreshToken; }
    public String getFullName() { return fullName; }
    public String getUserId() { return userId; }
    public String getKycStatus() { return kycStatus; }
    public boolean isRequiresTwoFactor() { return requiresTwoFactor; }
    public String getAccountStatus() { return accountStatus; }
    public boolean isOnboardingRequired() { return onboardingRequired; }
    public String getNextStep() { return nextStep; }
    public boolean isEmailVerified() { return emailVerified; }
    public boolean isPhoneVerified() { return phoneVerified; }
    public boolean isTermsAccepted() { return termsAccepted; }
    public boolean isWalletActivated() { return walletActivated; }
    public String getSignupSessionToken() { return signupSessionToken; }
}
