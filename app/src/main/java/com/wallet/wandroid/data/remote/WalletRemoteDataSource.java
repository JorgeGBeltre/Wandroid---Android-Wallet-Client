package com.wallet.wandroid.data.remote;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.network.PriceDto;
import com.wallet.wandroid.network.WalletBalanceResponse;
import com.wallet.wandroid.network.WalletDto;
import java.util.List;

public interface WalletRemoteDataSource {
    LiveData<Resource<List<WalletDto>>> getWallets();

    LiveData<Resource<WalletBalanceResponse>> getBalance();

    LiveData<Resource<List<PriceDto>>> getPrices();
}
