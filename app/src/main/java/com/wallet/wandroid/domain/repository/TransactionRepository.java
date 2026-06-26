package com.wallet.wandroid.domain.repository;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.Transaction;
import java.util.List;

public interface TransactionRepository {
    LiveData<Resource<List<Transaction>>> getTransactions(boolean forceRefresh);
}
