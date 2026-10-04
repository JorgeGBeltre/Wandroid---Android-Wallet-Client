package com.wallet.wandroid;

import static org.mockito.Mockito.*;
import static org.junit.Assert.*;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.MutableLiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.User;
import com.wallet.wandroid.domain.repository.AuthRepository;
import com.wallet.wandroid.domain.usecase.RegisterUseCase;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

public class RegisterUseCaseTest {

    @Rule
    public InstantTaskExecutorRule instantExecutorRule = new InstantTaskExecutorRule();

    @Mock
    private AuthRepository authRepository;

    private RegisterUseCase registerUseCase;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        registerUseCase = new RegisterUseCase(authRepository);
    }

    @Test
    public void registerSuccess_returnsUser() {
        String email = "newuser@wallet.com";
        String password = "Password123!";
        String fullName = "New User";
        User mockUser = new User("456", email, fullName, "PENDING");
        MutableLiveData<Resource<User>> liveData = new MutableLiveData<>();
        liveData.setValue(Resource.success(mockUser));

        when(authRepository.register(email, password, fullName)).thenReturn(liveData);

        Resource<User> result = registerUseCase.execute(email, password, fullName).getValue();

        assertNotNull(result);
        assertEquals(Resource.Status.SUCCESS, result.status);
        assertEquals(mockUser, result.data);
        verify(authRepository).register(email, password, fullName);
    }

    @Test
    public void registerError_returnsErrorMessage() {
        String email = "existing@wallet.com";
        String password = "Password123!";
        String fullName = "Existing User";
        MutableLiveData<Resource<User>> liveData = new MutableLiveData<>();
        liveData.setValue(Resource.error("Email already exists", null));

        when(authRepository.register(email, password, fullName)).thenReturn(liveData);

        Resource<User> result = registerUseCase.execute(email, password, fullName).getValue();

        assertNotNull(result);
        assertEquals(Resource.Status.ERROR, result.status);
        assertEquals("Email already exists", result.message);
        verify(authRepository).register(email, password, fullName);
    }
}
