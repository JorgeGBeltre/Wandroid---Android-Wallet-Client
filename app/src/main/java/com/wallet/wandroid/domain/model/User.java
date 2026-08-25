package com.wallet.wandroid.domain.model;

public class User {
    private final String id;
    private final String email;
    private final String fullName;
    private final String kycStatus;
    private final boolean requiresTwoFactor;
    private final boolean onboardingRequired;
    private final String nextStep;
    private final String signupSessionToken;

    public User(String id, String email, String fullName, String kycStatus) {
        this(id, email, fullName, kycStatus, false, false, null, null);
    }

    public User(String id, String email, String fullName, String kycStatus,
                boolean requiresTwoFactor, boolean onboardingRequired, String nextStep, String signupSessionToken) {
        this.id = id;
        this.email = email;
        this.fullName = fullName;
        this.kycStatus = kycStatus;
        this.requiresTwoFactor = requiresTwoFactor;
        this.onboardingRequired = onboardingRequired;
        this.nextStep = nextStep;
        this.signupSessionToken = signupSessionToken;
    }

    public String getId() { return id; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getKycStatus() { return kycStatus; }
    public boolean isRequiresTwoFactor() { return requiresTwoFactor; }
    public boolean isOnboardingRequired() { return onboardingRequired; }
    public String getNextStep() { return nextStep; }
    public String getSignupSessionToken() { return signupSessionToken; }
}
