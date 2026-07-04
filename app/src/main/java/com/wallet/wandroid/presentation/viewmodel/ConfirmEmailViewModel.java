package com.wallet.wandroid.presentation.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.User;
import com.wallet.wandroid.domain.repository.AuthRepository;
import dagger.hilt.android.lifecycle.HiltViewModel;
import javax.inject.Inject;

@HiltViewModel
public class ConfirmEmailViewModel extends ViewModel {
    private final AuthRepository authRepository;
    private final MediatorLiveData<Resource<User>> verifyState = new MediatorLiveData<>();

    @Inject
    public ConfirmEmailViewModel(AuthRepository authRepository) {
        this.authRepository = authRepository;
    }

    public LiveData<Resource<User>> getVerifyState() {
        return verifyState;
    }

    /** Confirms the emailed OTP; on success the repository saves the session. */
    public void verifyEmail(String email, String code) {
        verifyState.setValue(Resource.loading());
        LiveData<Resource<User>> source = authRepository.activate(email, code);
        verifyState.addSource(source, resource -> {
            verifyState.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                verifyState.removeSource(source);
            }
        });
    }
}
