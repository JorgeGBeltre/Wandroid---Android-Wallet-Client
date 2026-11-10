package com.wallet.wandroid.domain.repository;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.User;
import com.wallet.wandroid.network.TwoFactorSetupResponse;
import com.wallet.wandroid.network.TwoFactorStatusResponse;

public interface AuthRepository {
    LiveData<Resource<User>> login(String email, String password);

    /** Complete a password login that required a TOTP code (requiresTwoFactor == true on login()). Saves the session on success. */
    LiveData<Resource<User>> verifyLogin2fa(String email, String password, String code);
    LiveData<Resource<User>> googleLogin(String firebaseIdToken);
    LiveData<Resource<User>> activate(String email, String code);
    LiveData<Resource<User>> register(String email, String password, String fullName);
    LiveData<Resource<Void>> logout();
    LiveData<Resource<Void>> deleteAccount(String password, String googleIdToken, String confirmation);

    /** Query whether TOTP 2FA is currently active for the authenticated user. */
    LiveData<Resource<TwoFactorStatusResponse>> get2faStatus();

    /** Begin TOTP 2FA enrollment; returns the real secret + otpauth URI from the backend. */
    LiveData<Resource<TwoFactorSetupResponse>> enable2fa();

    /** Confirm 2FA enrollment with the 6-digit code from the authenticator app. */
    LiveData<Resource<Void>> verify2fa(String code);

    /** Disable 2FA after confirming a current 6-digit code. */
    LiveData<Resource<Void>> disable2fa(String code);

    boolean isLoggedIn();
    boolean isDemoMode();
    String getCurrentUserId();
    String getCurrentUserEmail();
    String getCurrentUserName();
}
