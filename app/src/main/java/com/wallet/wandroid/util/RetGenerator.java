package com.wallet.wandroid.util;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class RetGenerator {
    private final TotpService totpService;

    @Inject
    public RetGenerator(TotpService totpService) {
        this.totpService = totpService;
    }

    /**
     * Generates a Rotary Entry Token (RET) for the current Unix time.
     * The token is the Hex representation of the HMAC-SHA-256 output.
     */
    public String generateRet(String secretKeyHex) {
        long currentUnixTime = System.currentTimeMillis() / 1000L;
        byte[] hmacBytes = totpService.generateHmac(secretKeyHex, currentUnixTime);
        return CryptoUtils.bytesToHex(hmacBytes);
    }

    /**
     * Validates if a given RET matches either the current or the previous time step
     * to allow for minor time sync drift.
     */
    public boolean validateRet(String secretKeyHex, String scannedRet) {
        if (scannedRet == null || scannedRet.length() != 64) {
            return false;
        }
        long currentUnixTime = System.currentTimeMillis() / 1000L;
        
        // Check current time step
        byte[] currentHmac = totpService.generateHmac(secretKeyHex, currentUnixTime);
        String currentRet = CryptoUtils.bytesToHex(currentHmac);
        if (currentRet.equalsIgnoreCase(scannedRet)) {
            return true;
        }

        // Check previous time step (drift tolerance)
        byte[] prevHmac = totpService.generateHmac(secretKeyHex, currentUnixTime - 30);
        String prevRet = CryptoUtils.bytesToHex(prevHmac);
        return prevRet.equalsIgnoreCase(scannedRet);
    }
}
