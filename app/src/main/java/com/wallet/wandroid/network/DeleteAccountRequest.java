package com.wallet.wandroid.network;

public class DeleteAccountRequest {
    public String password;
    public String googleIdToken;
    public String confirmation;

    public DeleteAccountRequest(String password, String googleIdToken, String confirmation) {
        this.password = password;
        this.googleIdToken = googleIdToken;
        this.confirmation = confirmation;
    }
}

