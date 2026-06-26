package com.wallet.wandroid.domain.usecase;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.Transaction;
import com.wallet.wandroid.domain.repository.TransactionRepository;
import java.util.List;
import javax.inject.Inject;

public class GetTransactionsUseCase {
    private final TransactionRepository transactionRepository;

    @Inject
    public GetTransactionsUseCase(TransactionRepository transactionRepository) {
        this.transactionRepository = transactionRepository;
    }

    public LiveData<Resource<List<Transaction>>> execute(boolean forceRefresh) {
        return transactionRepository.getTransactions(forceRefresh);
    }
}
