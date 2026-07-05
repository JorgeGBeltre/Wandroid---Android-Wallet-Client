package com.wallet.wandroid.domain.usecase;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.Yield;
import com.wallet.wandroid.domain.repository.WalletRepository;
import java.util.List;
import javax.inject.Inject;

public class GetYieldsUseCase {
    private final WalletRepository walletRepository;

    @Inject
    public GetYieldsUseCase(WalletRepository walletRepository) {
        this.walletRepository = walletRepository;
    }

    public LiveData<Resource<List<Yield>>> execute() {
        return walletRepository.getYields();
    }
}
