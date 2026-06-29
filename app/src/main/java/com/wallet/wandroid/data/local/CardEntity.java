package com.wallet.wandroid.data.local;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "cards")
public class CardEntity {
    @PrimaryKey
    @NonNull
    public String id;
    public String cardholderName;
    public String last4Digits;
    public String maskedNumber;
    public String expirationMonth;
    public String expirationYear;
    public String cardType;
    public String cardCategory;
    public boolean isDefault;
    public String cardSkin;

    public CardEntity() {
        this.id = "";
        this.cardSkin = "purple";
    }

    @Ignore
    public CardEntity(@NonNull String id, String cardholderName, String last4Digits, String maskedNumber,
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
}
