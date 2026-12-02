package com.wallet.wandroid.network;

public class KycSubmitRequest {
    public String documentType;
    public String documentNumber;

    public KycSubmitRequest(String documentType, String documentNumber) {
        this.documentType = documentType;
        this.documentNumber = documentNumber;
    }
}

