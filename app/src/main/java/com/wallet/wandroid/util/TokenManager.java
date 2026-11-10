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

    /** Whether the user opted into biometric app-unlock. */
    public boolean isBiometricEnabled() { return prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false); }

    public void setBiometricEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply();
    }

    /** Whether the user has set an app passcode. */
    public boolean hasPasscode() { return prefs.getString(KEY_PASSCODE_HASH, null) != null; }

    /** Stores the passcode as a SHA-256 hash (the prefs file is itself AES-encrypted at rest). */
    public void setPasscode(String passcode) {
        prefs.edit().putString(KEY_PASSCODE_HASH, sha256(passcode)).apply();
    }

    public boolean verifyPasscode(String passcode) {
        String stored = prefs.getString(KEY_PASSCODE_HASH, null);
        if (stored == null) return false;
        byte[] storedBytes = stored.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        byte[] computedBytes = sha256(passcode).getBytes(java.nio.charset.StandardCharsets.UTF_8);
        return java.security.MessageDigest.isEqual(storedBytes, computedBytes);
    }

    public void clearPasscode() { prefs.edit().remove(KEY_PASSCODE_HASH).apply(); }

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
