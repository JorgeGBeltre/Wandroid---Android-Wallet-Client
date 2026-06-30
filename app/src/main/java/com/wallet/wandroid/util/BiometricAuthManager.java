package com.wallet.wandroid.util;

import android.content.Context;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import java.util.concurrent.Executor;

/**
 * Thin wrapper around the AndroidX Biometric library for device authentication
 * (fingerprint / face / iris). Used both to gate app entry and to opt in from settings.
 */
public final class BiometricAuthManager {

    /** Weak biometrics cover the widest range of devices (fingerprint + most face sensors). */
    private static final int AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_WEAK;

    private BiometricAuthManager() { }

    public interface AuthCallback {
        void onSuccess();
        /** Unrecoverable error (lockout, hardware unavailable, etc.). */
        void onError(String message);
        /** User dismissed the prompt (back, system cancel, or the negative button). */
        void onCancelled();
    }

    /** True when the device has usable biometrics enrolled. */
    public static boolean canAuthenticate(Context context) {
        return BiometricManager.from(context).canAuthenticate(AUTHENTICATORS)
                == BiometricManager.BIOMETRIC_SUCCESS;
    }

    /** Human-readable explanation when {@link #canAuthenticate(Context)} is false. */
    public static String unavailableReason(Context context) {
        int status = BiometricManager.from(context).canAuthenticate(AUTHENTICATORS);
        switch (status) {
            case BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE:
                return "Este dispositivo no tiene sensor biométrico.";
            case BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE:
                return "El sensor biométrico no está disponible en este momento.";
            case BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED:
                return "No hay huellas ni rostro registrados. Configúralos en los ajustes del sistema.";
            default:
                return "La autenticación biométrica no está disponible.";
        }
    }

    public static void authenticate(FragmentActivity activity, String title, String subtitle,
                                    String negativeButtonText, AuthCallback callback) {
        Executor executor = ContextCompat.getMainExecutor(activity);

        BiometricPrompt prompt = new BiometricPrompt(activity, executor,
                new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                        callback.onSuccess();
                    }

                    @Override
                    public void onAuthenticationError(int errorCode, CharSequence errString) {
                        if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON
                                || errorCode == BiometricPrompt.ERROR_USER_CANCELED
                                || errorCode == BiometricPrompt.ERROR_CANCELED) {
                            callback.onCancelled();
                        } else {
                            callback.onError(errString != null ? errString.toString() : "Error de autenticación.");
                        }
                    }
                    // onAuthenticationFailed() (e.g. wrong finger) keeps the prompt open — no action needed.
                });

        BiometricPrompt.PromptInfo info = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButtonText(negativeButtonText)
                .setAllowedAuthenticators(AUTHENTICATORS)
                .setConfirmationRequired(false)
                .build();

        prompt.authenticate(info);
    }
}
