package com.wallet.wandroid.data.remote;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.network.TransactionDto;
import java.util.List;

public interface TransactionRemoteDataSource {
    LiveData<Resource<List<TransactionDto>>> getTransactions();
}
