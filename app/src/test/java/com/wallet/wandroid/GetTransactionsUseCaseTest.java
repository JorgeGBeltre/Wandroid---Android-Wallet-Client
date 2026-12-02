package com.wallet.wandroid;

import static org.mockito.Mockito.*;
import static org.junit.Assert.*;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.MutableLiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.Transaction;
import com.wallet.wandroid.domain.repository.TransactionRepository;
import com.wallet.wandroid.domain.usecase.GetTransactionsUseCase;
import java.util.ArrayList;
import java.util.List;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

public class GetTransactionsUseCaseTest {

    @Rule
    public InstantTaskExecutorRule instantExecutorRule = new InstantTaskExecutorRule();

    @Mock
    private TransactionRepository transactionRepository;

    private GetTransactionsUseCase getTransactionsUseCase;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        getTransactionsUseCase = new GetTransactionsUseCase(transactionRepository);
    }

    @Test
    public void getTransactionsSuccess_returnsTransactionList() {
        List<Transaction> mockTransactions = new ArrayList<>();
        mockTransactions.add(new Transaction("tx1", "Ethereum Transfer", "Sent to 0x123...", "-0.5 ETH", false));

        MutableLiveData<Resource<List<Transaction>>> liveData = new MutableLiveData<>();
        liveData.setValue(Resource.success(mockTransactions));

        when(transactionRepository.getTransactions(true)).thenReturn(liveData);

        Resource<List<Transaction>> result = getTransactionsUseCase.execute(true).getValue();

        assertNotNull(result);
        assertEquals(Resource.Status.SUCCESS, result.status);
        assertEquals(1, result.data.size());
        assertEquals("tx1", result.data.get(0).getId());
        assertEquals("Ethereum Transfer", result.data.get(0).getTitle());
        verify(transactionRepository).getTransactions(true);
    }
}
