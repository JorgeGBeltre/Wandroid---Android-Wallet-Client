package com.wallet.wandroid.domain.model;

public class User {
    private final String id;
    private final String email;
    private final String fullName;
    private final String kycStatus;

    public User(String id, String email, String fullName, String kycStatus) {
        this.id = id;
        this.email = email;
        this.fullName = fullName;
        this.kycStatus = kycStatus;
    }

    public String getId() { return id; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getKycStatus() { return kycStatus; }
}
