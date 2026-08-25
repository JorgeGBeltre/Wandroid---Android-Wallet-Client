package com.wallet.wandroid.core.nfc;

public interface NfcReadCallback {
    void onNfcWaiting();
    void onNfcCardDetected();
    void onNfcCardReadSuccess(EmvCard card);
    void onNfcCardReadError(String errorMessage);
    void onNfcCardRemoved();
}
