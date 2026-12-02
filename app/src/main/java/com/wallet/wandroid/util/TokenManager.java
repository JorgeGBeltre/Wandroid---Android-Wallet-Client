package com.wallet.wandroid.util;

import android.content.Context;
import android.util.Log;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.KeyStore;

/**
 * Secure token storage using Android's EncryptedSharedPreferences (AES-256 backed by Keystore).
 */
public class TokenManager {
    private static final String TAG = "TokenManager";
    private static final String PREFS_FILE = "wallet_secure_prefs";
    /** Default alias used by AndroidX Security's MasterKey. */
    private static final String MASTER_KEY_ALIAS = "_androidx_security_master_key_";
    private static final String KEY_TOKEN = "jwt_token";
    private static final String KEY_REFRESH = "refresh_token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_USER_NAME = "user_name";
    private static final String KEY_KYC_STATUS = "user_kyc_status";

    private static TokenManager instance;
    private final android.content.SharedPreferences prefs;

    private TokenManager(android.content.SharedPreferences prefs) {
        this.prefs = prefs;
    }

    public static TokenManager createForTest(android.content.SharedPreferences prefs) {
        return new TokenManager(prefs);
    }

    private TokenManager(Context context) {
        android.content.SharedPreferences created;
        try {
            created = createEncryptedPrefs(context);
        } catch (GeneralSecurityException | IOException e) {
            // The encrypted prefs / Keystore master key left over from a previous
            // install (or a corrupted Keystore on some OEM devices) can no longer be
            // decrypted. Rather than crash on launch, wipe the bad state and recreate.
            // The user is simply logged out — far better than the app closing instantly.
            Log.w(TAG, "EncryptedSharedPreferences unusable, resetting secure storage", e);
            resetSecureStorage(context);
            try {
                created = createEncryptedPrefs(context);
            } catch (GeneralSecurityException | IOException e2) {
                throw new RuntimeException("Failed to create EncryptedSharedPreferences", e2);
            }
        }
        prefs = created;
    }

    private static android.content.SharedPreferences createEncryptedPrefs(Context context)
            throws GeneralSecurityException, IOException {
        MasterKey masterKey = new MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build();
        return EncryptedSharedPreferences.create(
                context,
                PREFS_FILE,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        );
    }

    /** Deletes the corrupted encrypted prefs file and the Keystore master key so they
     *  can be regenerated cleanly on the next {@link #createEncryptedPrefs} call. */
    private static void resetSecureStorage(Context context) {
        try {
            context.deleteSharedPreferences(PREFS_FILE);
        } catch (Exception e) {
            Log.w(TAG, "Could not delete prefs file", e);
        }
        try {
            KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
            keyStore.load(null);
            if (keyStore.containsAlias(MASTER_KEY_ALIAS)) {
                keyStore.deleteEntry(MASTER_KEY_ALIAS);
            }
        } catch (Exception e) {
            Log.w(TAG, "Could not delete master key from Keystore", e);
        }
    }

    public static synchronized TokenManager getInstance(Context context) {
        if (instance == null) {
            instance = new TokenManager(context.getApplicationContext());
        }
        return instance;
    }

    public void saveSession(String token, String refreshToken, String userId, String email, String name) {
        saveSession(token, refreshToken, userId, email, name, null);
    }

    public void saveSession(String token, String refreshToken, String userId, String email, String name, String kycStatus) {
        android.content.SharedPreferences.Editor editor = prefs.edit()
                .putString(KEY_TOKEN, token)
                .putString(KEY_REFRESH, refreshToken)
                .putString(KEY_USER_ID, userId)
                .putString(KEY_USER_EMAIL, email)
                .putString(KEY_USER_NAME, name);
        if (kycStatus != null && !kycStatus.isEmpty()) {
            editor.putString(KEY_KYC_STATUS, kycStatus);
        }
        editor.apply();
    }

    public String getToken() { return prefs.getString(KEY_TOKEN, null); }
    public String getBearerToken() { return "Bearer " + getToken(); }
    public String getRefreshToken() { return prefs.getString(KEY_REFRESH, null); }
    public String getUserId() { return prefs.getString(KEY_USER_ID, null); }
    public String getUserEmail() { return prefs.getString(KEY_USER_EMAIL, null); }
    public String getUserName() { return prefs.getString(KEY_USER_NAME, null); }
    public String getKycStatus() { return prefs.getString(KEY_KYC_STATUS, "PENDING"); }
    public void setKycStatus(String kycStatus) {
        if (kycStatus != null && !kycStatus.isEmpty()) {
            prefs.edit().putString(KEY_KYC_STATUS, kycStatus).apply();
        }
    }
    private static final String KEY_SECRET_KEY = "user_totp_secret_key";

    public boolean isLoggedIn() { return getToken() != null; }

    private static final String KEY_BIOMETRIC_ENABLED = "biometric_unlock_enabled";
    private static final String KEY_PASSCODE_HASH = "app_passcode_hash";
    private static final String KEY_PASSCODE_FAILED_ATTEMPTS = "app_passcode_failed_attempts";
    private static final int PBKDF2_ITERATIONS = 120_000;
    private static final int PBKDF2_KEY_BITS = 256;

    /** Whether the user opted into biometric app-unlock. */
    public boolean isBiometricEnabled() { return prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false); }

    public void setBiometricEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply();
    }

    /** Whether the user has set an app passcode. */
    public boolean hasPasscode() { return prefs.getString(KEY_PASSCODE_HASH, null) != null; }

    /** Stores the passcode using salted PBKDF2-HMAC-SHA256 inside EncryptedSharedPreferences. */
    public void setPasscode(String passcode) {
        byte[] salt = new byte[16];
        new java.security.SecureRandom().nextBytes(salt);
        String saltHex = CryptoUtils.bytesToHex(salt);
        String hashHex = pbkdf2Hex(passcode, salt);
        prefs.edit()
                .putString(KEY_PASSCODE_HASH, "pbkdf2$" + saltHex + "$" + hashHex)
                .putInt(KEY_PASSCODE_FAILED_ATTEMPTS, 0)
                .apply();
    }

    public boolean verifyPasscode(String passcode) {
        if (passcode == null) return false;
        String stored = prefs.getString(KEY_PASSCODE_HASH, null);
        if (stored == null) return false;

        if (stored.startsWith("pbkdf2$")) {
            String[] parts = stored.split("\\$");
            if (parts.length != 3) return false;
            byte[] salt = hexToBytes(parts[1]);
            if (salt == null) return false;
            byte[] expectedBytes = parts[2].toUpperCase(java.util.Locale.US).getBytes(java.nio.charset.StandardCharsets.UTF_8);
            byte[] computedBytes = pbkdf2Hex(passcode, salt).toUpperCase(java.util.Locale.US).getBytes(java.nio.charset.StandardCharsets.UTF_8);
            boolean matched = java.security.MessageDigest.isEqual(expectedBytes, computedBytes);
            if (matched) {
                resetPasscodeFailures();
            }
            return matched;
        }

        // Transparently verify & upgrade legacy unsalted SHA-256 hashes (case-insensitive hex)
        byte[] storedBytes = stored.toUpperCase(java.util.Locale.US).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] computedBytes = sha256(passcode).toUpperCase(java.util.Locale.US).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        boolean legacyMatched = java.security.MessageDigest.isEqual(storedBytes, computedBytes);
        if (legacyMatched) {
            setPasscode(passcode);
        }
        return legacyMatched;
    }

    public int recordPasscodeFailure() {
        int next = prefs.getInt(KEY_PASSCODE_FAILED_ATTEMPTS, 0) + 1;
        prefs.edit().putInt(KEY_PASSCODE_FAILED_ATTEMPTS, next).apply();
        return next;
    }

    public void resetPasscodeFailures() {
        prefs.edit().putInt(KEY_PASSCODE_FAILED_ATTEMPTS, 0).apply();
    }

    public void clearPasscode() {
        prefs.edit()
                .remove(KEY_PASSCODE_HASH)
                .remove(KEY_PASSCODE_FAILED_ATTEMPTS)
                .apply();
    }

    private static String pbkdf2Hex(String passcode, byte[] salt) {
        try {
            javax.crypto.spec.PBEKeySpec spec = new javax.crypto.spec.PBEKeySpec(
                    passcode.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS);
            try {
                javax.crypto.SecretKeyFactory skf = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
                byte[] derived = skf.generateSecret(spec).getEncoded();
                return CryptoUtils.bytesToHex(derived);
            } finally {
                spec.clearPassword();
            }
        } catch (java.security.GeneralSecurityException e) {
            throw new RuntimeException("PBKDF2WithHmacSHA256 unavailable", e);
        }
    }

    private static byte[] hexToBytes(String hex) {
        if (hex == null || (hex.length() % 2) != 0) return null;
        int len = hex.length();
        byte[] out = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            int hi = Character.digit(hex.charAt(i), 16);
            int lo = Character.digit(hex.charAt(i + 1), 16);
            if (hi == -1 || lo == -1) return null;
            out[i / 2] = (byte) ((hi << 4) + lo);
        }
        return out;
    }

    private static String sha256(String input) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return CryptoUtils.bytesToHex(digest);
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 unavailable", e);
        }
    }

    /** True when the active session is the offline demo (see {@link DemoData}). */
    public boolean isDemoMode() { return DemoData.DEMO_TOKEN.equals(getToken()); }

    /**
     * Gets the existing local TOTP secret key or generates a new one securely if not found.
     * Stored in encrypted shared preferences.
     */
    public synchronized String getOrCreateSecretKey() {
        String secret = prefs.getString(KEY_SECRET_KEY, null);
        if (secret == null) {
            byte[] bytes = new byte[32];
            new java.security.SecureRandom().nextBytes(bytes);
            secret = CryptoUtils.bytesToHex(bytes);
            prefs.edit().putString(KEY_SECRET_KEY, secret).apply();
        }
        return secret;
    }

    public void clearSession() {
        prefs.edit().clear().apply();
    }
}
