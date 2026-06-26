package com.wallet.wandroid;

import static org.mockito.Mockito.*;
import static org.junit.Assert.*;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.MutableLiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.User;
import com.wallet.wandroid.domain.repository.AuthRepository;
import com.wallet.wandroid.domain.usecase.LoginUseCase;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

public class LoginUseCaseTest {

    @Rule
    public InstantTaskExecutorRule instantExecutorRule = new InstantTaskExecutorRule();

    @Mock
    private AuthRepository authRepository;

    private LoginUseCase loginUseCase;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        loginUseCase = new LoginUseCase(authRepository);
    }

    @Test
    public void loginSuccess_returnsUser() {
        String email = "test@wallet.com";
        String password = "password";
        User mockUser = new User("123", email, "Test User", "VERIFIED");
        MutableLiveData<Resource<User>> liveData = new MutableLiveData<>();
        liveData.setValue(Resource.success(mockUser));

        when(authRepository.login(email, password)).thenReturn(liveData);

        Resource<User> result = loginUseCase.execute(email, password).getValue();

        assertNotNull(result);
        assertEquals(Resource.Status.SUCCESS, result.status);
        assertEquals(mockUser, result.data);
        verify(authRepository).login(email, password);
    }
}
