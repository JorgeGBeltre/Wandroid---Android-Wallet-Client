package com.wallet.wandroid.core.nfc;

import java.io.Serializable;
import java.util.Arrays;

/**
 * Model representing contactless EMV card data read via NFC.
 * Complies with PCI-DSS: Sensitive authentication data (CVV/CVC, PIN, cryptograms)
 * is NEVER captured or persisted in this model.
 */
public class EmvCard implements Serializable {
    private String scheme; // VISA, MASTERCARD, AMEX, DISCOVER, UNKNOWN
    private String aid;
    private String applicationLabel;
    private String pan;
    private String expirationMonth;
    private String expirationYear;
    private String cardholderName;

    public EmvCard() {
    }

    public EmvCard(String scheme, String aid, String applicationLabel, String pan, String expirationMonth, String expirationYear, String cardholderName) {
        this.scheme = scheme;
        this.aid = aid;
        this.applicationLabel = applicationLabel;
        this.pan = pan;
        this.expirationMonth = expirationMonth;
        this.expirationYear = expirationYear;
        this.cardholderName = cardholderName;
    }

    public String getScheme() {
        return scheme != null ? scheme : "UNKNOWN";
    }

    public void setScheme(String scheme) {
        this.scheme = scheme;
    }

    public String getAid() {
        return aid;
    }

    public void setAid(String aid) {
        this.aid = aid;
    }

    public String getApplicationLabel() {
        return applicationLabel;
    }

    public void setApplicationLabel(String applicationLabel) {
        this.applicationLabel = applicationLabel;
    }

    public String getPan() {
        return pan;
    }

    public void setPan(String pan) {
        this.pan = pan;
    }

    public String getLast4() {
        if (pan != null && pan.length() >= 4) {
            return pan.substring(pan.length() - 4);
        }
        return "0000";
    }

    public String getMaskedPan() {
        if (pan == null || pan.length() < 4) {
            return "**** **** **** ****";
        }
        String last4 = getLast4();
        return "**** **** **** " + last4;
    }

    public String getExpirationMonth() {
        return expirationMonth;
    }

    public void setExpirationMonth(String expirationMonth) {
        this.expirationMonth = expirationMonth;
    }

    public String getExpirationYear() {
        return expirationYear;
    }

    public void setExpirationYear(String expirationYear) {
        this.expirationYear = expirationYear;
    }

    public String getCardholderName() {
        return cardholderName;
    }

    public void setCardholderName(String cardholderName) {
        this.cardholderName = cardholderName;
    }

    /**
     * Wipes sensitive in-memory strings.
     */
    public void wipeSensitiveData() {
        this.pan = null;
    }
}
