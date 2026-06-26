package com.wallet.wandroid.util;

import java.nio.ByteBuffer;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class TotpService {
    private static final int TIME_STEP_SECONDS = 30;

    @Inject
    public TotpService() {}

    /**
     * Generates HMAC bytes using HMAC-SHA-256 based on user secret key and Unix timestamp.
     */
    public byte[] generateHmac(String secretKeyHex, long unixTimeSeconds) {
        long timeStep = unixTimeSeconds / TIME_STEP_SECONDS;
        byte[] timeBytes = ByteBuffer.allocate(8).putLong(timeStep).array();
        byte[] keyBytes = CryptoUtils.hexToBytes(secretKeyHex);
        return CryptoUtils.hmacSha256(keyBytes, timeBytes);
    }

    /**
     * Calculates the remaining seconds in the current 30-second time window.
     */
    public int getRemainingSeconds(long unixTimeSeconds) {
        return TIME_STEP_SECONDS - (int) (unixTimeSeconds % TIME_STEP_SECONDS);
    }
}
