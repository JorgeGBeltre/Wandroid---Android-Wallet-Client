package com.wallet.wandroid.domain.repository;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.Wallet;
import com.wallet.wandroid.domain.model.WalletBalance;
import com.wallet.wandroid.domain.model.Yield;
import java.util.List;
import java.util.Map;

public interface WalletRepository {
    LiveData<Resource<List<Wallet>>> getWallets(boolean forceRefresh);

    LiveData<Resource<WalletBalance>> getBalance();

    /** Live USD price per asset symbol (symbol upper-cased), e.g. {"ETH": 3120.50}. */
    LiveData<Resource<Map<String, Double>>> getPrices();

    /** Real DeFi yield opportunities (project, symbol, APY, chain). Empty list if the feed is down. */
    LiveData<Resource<List<Yield>>> getYields();
}
