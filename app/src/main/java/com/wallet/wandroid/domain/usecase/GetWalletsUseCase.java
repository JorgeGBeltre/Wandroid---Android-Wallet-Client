package com.wallet.wandroid.domain.usecase;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.Wallet;
import com.wallet.wandroid.domain.repository.WalletRepository;
import java.util.List;
import javax.inject.Inject;

public class GetWalletsUseCase {
    private final WalletRepository walletRepository;

    @Inject
    public GetWalletsUseCase(WalletRepository walletRepository) {
        this.walletRepository = walletRepository;
    }

    public LiveData<Resource<List<Wallet>>> execute(boolean forceRefresh) {
        return walletRepository.getWallets(forceRefresh);
    }
}
