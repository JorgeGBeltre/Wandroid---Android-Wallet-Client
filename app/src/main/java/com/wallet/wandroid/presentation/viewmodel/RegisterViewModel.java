package com.wallet.wandroid.presentation.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.User;
import com.wallet.wandroid.domain.usecase.RegisterUseCase;
import dagger.hilt.android.lifecycle.HiltViewModel;
import javax.inject.Inject;

@HiltViewModel
public class RegisterViewModel extends ViewModel {
    private final RegisterUseCase registerUseCase;
    private final MediatorLiveData<Resource<User>> registerState = new MediatorLiveData<>();

    @Inject
    public RegisterViewModel(RegisterUseCase registerUseCase) {
        this.registerUseCase = registerUseCase;
    }

    public LiveData<Resource<User>> getRegisterState() {
        return registerState;
    }

    public void register(String email, String password, String fullName) {
        registerState.setValue(Resource.loading());
        LiveData<Resource<User>> source = registerUseCase.execute(email, password, fullName);
        registerState.addSource(source, resource -> {
            registerState.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                registerState.removeSource(source);
            }
        });
    }
}
