package com.wallet.wandroid.domain.repository;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.User;

public interface AuthRepository {
    LiveData<Resource<User>> login(String email, String password);
    LiveData<Resource<User>> googleLogin(String firebaseIdToken);
    LiveData<Resource<User>> activate(String email, String code);
    LiveData<Resource<User>> register(String email, String password, String fullName);
    LiveData<Resource<Void>> logout();
    boolean isLoggedIn();
    boolean isDemoMode();
    String getCurrentUserId();
    String getCurrentUserEmail();
    String getCurrentUserName();
}
