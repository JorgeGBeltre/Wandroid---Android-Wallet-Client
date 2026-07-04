package com.wallet.wandroid.data.remote;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.network.AuthResponse;

public interface AuthRemoteDataSource {
    LiveData<Resource<AuthResponse>> login(String email, String password);
    LiveData<Resource<AuthResponse>> googleLogin(String firebaseIdToken);
    LiveData<Resource<AuthResponse>> activate(String email, String code);
    LiveData<Resource<AuthResponse>> register(String email, String password, String fullName);
    LiveData<Resource<Void>> logout();
}
