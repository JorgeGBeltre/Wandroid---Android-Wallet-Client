package com.wallet.wandroid.presentation.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.repository.AuthRepository;
import com.wallet.wandroid.network.TwoFactorSetupResponse;
import com.wallet.wandroid.network.TwoFactorStatusResponse;
import dagger.hilt.android.lifecycle.HiltViewModel;
import javax.inject.Inject;

@HiltViewModel
public class TwoFactorViewModel extends ViewModel {
    private final AuthRepository authRepository;

    private final MediatorLiveData<Resource<TwoFactorStatusResponse>> statusState = new MediatorLiveData<>();
    private final MediatorLiveData<Resource<TwoFactorSetupResponse>> setupState = new MediatorLiveData<>();
    private final MediatorLiveData<Resource<Void>> verifyState = new MediatorLiveData<>();
    private final MediatorLiveData<Resource<Void>> disableState = new MediatorLiveData<>();

    @Inject
    public TwoFactorViewModel(AuthRepository authRepository) {
        this.authRepository = authRepository;
    }

    public LiveData<Resource<TwoFactorStatusResponse>> getStatusState() {
        return statusState;
    }

    public LiveData<Resource<TwoFactorSetupResponse>> getSetupState() {
        return setupState;
    }

    public LiveData<Resource<Void>> getVerifyState() {
        return verifyState;
    }

    public LiveData<Resource<Void>> getDisableState() {
        return disableState;
    }

    /** Queries whether TOTP 2FA is already enabled on the account. */
    public void loadStatus() {
        statusState.setValue(Resource.loading());
        LiveData<Resource<TwoFactorStatusResponse>> source = authRepository.get2faStatus();
        statusState.addSource(source, resource -> {
            statusState.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                statusState.removeSource(source);
            }
        });
    }

    /** Starts TOTP enrollment: asks the backend for a fresh secret + otpauth URI. */
    public void enable2fa() {
        setupState.setValue(Resource.loading());
        LiveData<Resource<TwoFactorSetupResponse>> source = authRepository.enable2fa();
        setupState.addSource(source, resource -> {
            setupState.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                setupState.removeSource(source);
            }
        });
    }

    /** Confirms enrollment with the 6-digit code from the authenticator app. */
    public void verify2fa(String code) {
        verifyState.setValue(Resource.loading());
        LiveData<Resource<Void>> source = authRepository.verify2fa(code);
        verifyState.addSource(source, resource -> {
            verifyState.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                verifyState.removeSource(source);
            }
        });
    }

    /** Disables 2FA after confirming a current 6-digit code. */
    public void disable2fa(String code) {
        disableState.setValue(Resource.loading());
        LiveData<Resource<Void>> source = authRepository.disable2fa(code);
        disableState.addSource(source, resource -> {
            disableState.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                disableState.removeSource(source);
            }
        });
    }
}
