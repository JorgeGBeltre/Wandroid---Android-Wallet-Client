package com.wallet.wandroid.domain.usecase;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.User;
import com.wallet.wandroid.domain.repository.AuthRepository;
import javax.inject.Inject;

public class RegisterUseCase {
    private final AuthRepository authRepository;

    @Inject
    public RegisterUseCase(AuthRepository authRepository) {
        this.authRepository = authRepository;
    }

    public LiveData<Resource<User>> execute(String email, String password, String fullName) {
        return authRepository.register(email, password, fullName);
    }
}
