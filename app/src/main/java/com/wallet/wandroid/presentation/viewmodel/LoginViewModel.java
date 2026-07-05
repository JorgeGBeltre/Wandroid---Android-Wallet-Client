package com.wallet.wandroid.presentation.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.User;
import com.wallet.wandroid.domain.repository.AuthRepository;
import com.wallet.wandroid.domain.usecase.LoginUseCase;
import dagger.hilt.android.lifecycle.HiltViewModel;
import javax.inject.Inject;

@HiltViewModel
public class LoginViewModel extends ViewModel {
    private final LoginUseCase loginUseCase;
    private final AuthRepository authRepository;
    
    private final MediatorLiveData<Resource<User>> loginState = new MediatorLiveData<>();

    @Inject
    public LoginViewModel(LoginUseCase loginUseCase, AuthRepository authRepository) {
        this.loginUseCase = loginUseCase;
        this.authRepository = authRepository;
    }

    public LiveData<Resource<User>> getLoginState() {
        return loginState;
    }

    public void login(String email, String password) {
        loginState.setValue(Resource.loading());
        LiveData<Resource<User>> source = loginUseCase.execute(email, password);
        loginState.addSource(source, resource -> {
            loginState.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                loginState.removeSource(source);
            }
        });
    }

    public void googleLogin(String firebaseIdToken) {
        loginState.setValue(Resource.loading());
        LiveData<Resource<User>> source = authRepository.googleLogin(firebaseIdToken);
        loginState.addSource(source, resource -> {
            loginState.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                loginState.removeSource(source);
            }
        });
    }

    /** Completes a password login that required a TOTP code (requiresTwoFactor == true on login()). */
    public void verifyLogin2fa(String email, String password, String code) {
        loginState.setValue(Resource.loading());
        LiveData<Resource<User>> source = authRepository.verifyLogin2fa(email, password, code);
        loginState.addSource(source, resource -> {
            loginState.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                loginState.removeSource(source);
            }
        });
    }

    public boolean isLoggedIn() {
        return authRepository.isLoggedIn();
    }
}
