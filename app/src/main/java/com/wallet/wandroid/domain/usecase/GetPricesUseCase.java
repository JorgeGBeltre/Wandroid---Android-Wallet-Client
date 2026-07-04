package com.wallet.wandroid.domain.usecase;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.repository.WalletRepository;
import java.util.Map;
import javax.inject.Inject;

public class GetPricesUseCase {
    private final WalletRepository walletRepository;

    @Inject
    public GetPricesUseCase(WalletRepository walletRepository) {
        this.walletRepository = walletRepository;
    }

    public LiveData<Resource<Map<String, Double>>> execute() {
        return walletRepository.getPrices();
    }
}
