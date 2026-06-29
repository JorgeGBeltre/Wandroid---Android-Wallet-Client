package com.wallet.wandroid.domain.usecase;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.WalletBalance;
import com.wallet.wandroid.domain.repository.WalletRepository;
import javax.inject.Inject;

public class GetBalanceUseCase {
    private final WalletRepository walletRepository;

    @Inject
    public GetBalanceUseCase(WalletRepository walletRepository) {
        this.walletRepository = walletRepository;
    }

    public LiveData<Resource<WalletBalance>> execute() {
        return walletRepository.getBalance();
    }
}
