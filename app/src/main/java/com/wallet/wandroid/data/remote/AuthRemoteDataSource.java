package com.wallet.wandroid.data.remote;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.network.AuthResponse;
import com.wallet.wandroid.network.TwoFactorSetupResponse;
import com.wallet.wandroid.network.TwoFactorStatusResponse;

public interface AuthRemoteDataSource {
    LiveData<Resource<AuthResponse>> login(String email, String password);

    /** Complete a password login that required a TOTP code (requiresTwoFactor == true on login()). */
    LiveData<Resource<AuthResponse>> verifyLogin2fa(String email, String password, String code);
    LiveData<Resource<AuthResponse>> googleLogin(String firebaseIdToken);
    LiveData<Resource<AuthResponse>> activate(String email, String code);
    LiveData<Resource<AuthResponse>> register(String email, String password, String fullName);
    LiveData<Resource<Void>> logout();

    /** Query whether 2FA is currently active on the account. */
    LiveData<Resource<TwoFactorStatusResponse>> get2faStatus();

    /** Begin TOTP 2FA enrollment; returns the real secret + otpauth URI from the backend. */
    LiveData<Resource<TwoFactorSetupResponse>> enable2fa();

    /** Confirm 2FA enrollment with the 6-digit code from the authenticator app. */
    LiveData<Resource<Void>> verify2fa(String code);

    /** Disable 2FA after confirming a current 6-digit code. */
    LiveData<Resource<Void>> disable2fa(String code);

    /** Change password for authenticated user; server revokes all active sessions. */
    LiveData<Resource<Void>> changePassword(String currentPassword, String newPassword);

    /** Permanently delete the authenticated user's account. */
    LiveData<Resource<Void>> deleteAccount(String password, String googleIdToken, String confirmation);
}
