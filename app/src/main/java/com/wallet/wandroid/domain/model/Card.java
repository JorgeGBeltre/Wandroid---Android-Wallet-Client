package com.wallet.wandroid.domain.model;

public class Card {
    private final String id;
    private final String cardholderName;
    private final String last4Digits;
    private final String maskedNumber;
    private final String expirationMonth;
    private final String expirationYear;
    private final String cardType;
    private final String cardCategory;
    private final boolean isDefault;
    private final String cardSkin;

    public Card(String id, String cardholderName, String last4Digits, String maskedNumber,
                String expirationMonth, String expirationYear, String cardType,
                String cardCategory, boolean isDefault, String cardSkin) {
        this.id = id;
        this.cardholderName = cardholderName;
        this.last4Digits = last4Digits;
        this.maskedNumber = maskedNumber;
        this.expirationMonth = expirationMonth;
        this.expirationYear = expirationYear;
        this.cardType = cardType;
        this.cardCategory = cardCategory;
        this.isDefault = isDefault;
        this.cardSkin = cardSkin != null ? cardSkin : "purple";
    }

    public String getId() { return id; }
    public String getCardholderName() { return cardholderName; }
    public String getLast4Digits() { return last4Digits; }
    public String getMaskedNumber() { return maskedNumber; }
    public String getExpirationMonth() { return expirationMonth; }
    public String getExpirationYear() { return expirationYear; }
    public String getCardType() { return cardType; }
    public String getCardCategory() { return cardCategory; }
    public boolean isDefault() { return isDefault; }
    public String getCardSkin() { return cardSkin; }
}
