package com.wallet.wandroid;

import static org.mockito.Mockito.*;
import static org.junit.Assert.*;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.MutableLiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.Wallet;
import com.wallet.wandroid.domain.repository.AuthRepository;
import com.wallet.wandroid.domain.usecase.GetBalanceUseCase;
import com.wallet.wandroid.domain.usecase.GetWalletsUseCase;
import com.wallet.wandroid.presentation.viewmodel.HomeViewModel;
import java.util.ArrayList;
import java.util.List;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

public class HomeViewModelTest {

    @Rule
    public InstantTaskExecutorRule instantExecutorRule = new InstantTaskExecutorRule();

    @Mock
    private GetWalletsUseCase getWalletsUseCase;

    @Mock
    private GetBalanceUseCase getBalanceUseCase;

    @Mock
    private AuthRepository authRepository;

    private HomeViewModel viewModel;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        viewModel = new HomeViewModel(getWalletsUseCase, getBalanceUseCase, authRepository);
    }

    @Test
    public void loadWallets_callsUseCaseAndUpdatesState() {
        List<Wallet> wallets = new ArrayList<>();
        wallets.add(new Wallet("1", "Main Wallet", "0x123", "ETH", 1.5));
        MutableLiveData<Resource<List<Wallet>>> liveData = new MutableLiveData<>();
        liveData.setValue(Resource.success(wallets));

        when(getWalletsUseCase.execute(false)).thenReturn(liveData);

        viewModel.getWalletsState().observeForever(resource -> {});
        viewModel.loadWallets(false);

        Resource<List<Wallet>> state = viewModel.getWalletsState().getValue();
        assertNotNull(state);
        assertEquals(Resource.Status.SUCCESS, state.status);
        assertEquals(wallets, state.data);
        verify(getWalletsUseCase).execute(false);
    }
}
