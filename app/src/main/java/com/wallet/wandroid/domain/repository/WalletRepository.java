package com.wallet.wandroid.domain.repository;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.Wallet;
import java.util.List;

public interface WalletRepository {
    LiveData<Resource<List<Wallet>>> getWallets(boolean forceRefresh);
}
