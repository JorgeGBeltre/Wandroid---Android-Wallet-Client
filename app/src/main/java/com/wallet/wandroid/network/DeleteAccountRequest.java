package com.wallet.wandroid.network;

public class DeleteAccountRequest {
    public String password;
    public String googleIdToken;
    public String confirmation;
    public String otpCode;

    public DeleteAccountRequest(String password, String googleIdToken, String confirmation) {
        this.password = password;
        this.googleIdToken = googleIdToken;
        this.confirmation = confirmation;
        if (password != null && password.trim().matches("^\\d{6}$")) {
            this.otpCode = password.trim();
        }
    }
}

