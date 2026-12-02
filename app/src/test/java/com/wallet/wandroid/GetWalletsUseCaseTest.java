package com.wallet.wandroid;

import static org.mockito.Mockito.*;
import static org.junit.Assert.*;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.MutableLiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.Wallet;
import com.wallet.wandroid.domain.repository.WalletRepository;
import com.wallet.wandroid.domain.usecase.GetWalletsUseCase;
import java.util.ArrayList;
import java.util.List;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

public class GetWalletsUseCaseTest {

    @Rule
    public InstantTaskExecutorRule instantExecutorRule = new InstantTaskExecutorRule();

    @Mock
    private WalletRepository walletRepository;

    private GetWalletsUseCase getWalletsUseCase;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        getWalletsUseCase = new GetWalletsUseCase(walletRepository);
    }

    @Test
    public void getWalletsSuccess_returnsWalletList() {
        List<Wallet> mockWallets = new ArrayList<>();
        mockWallets.add(new Wallet("w1", "Ethereum", "0x1234567890", "Ethereum", 1.5));
        mockWallets.add(new Wallet("w2", "Bitcoin", "bc1q1234567890", "Bitcoin", 0.1));

        MutableLiveData<Resource<List<Wallet>>> liveData = new MutableLiveData<>();
        liveData.setValue(Resource.success(mockWallets));

        when(walletRepository.getWallets(true)).thenReturn(liveData);

        Resource<List<Wallet>> result = getWalletsUseCase.execute(true).getValue();

        assertNotNull(result);
        assertEquals(Resource.Status.SUCCESS, result.status);
        assertEquals(2, result.data.size());
        assertEquals("Ethereum", result.data.get(0).getBlockchainNetwork());
        assertEquals(1.5, result.data.get(0).getBalance(), 0.001);
        verify(walletRepository).getWallets(true);
    }
}
