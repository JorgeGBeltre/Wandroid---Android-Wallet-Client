package com.wallet.wandroid.domain.usecase;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.repository.CardRepository;
import javax.inject.Inject;

public class SetDefaultCardUseCase {
    private final CardRepository cardRepository;

    @Inject
    public SetDefaultCardUseCase(CardRepository cardRepository) {
        this.cardRepository = cardRepository;
    }

    public LiveData<Resource<Void>> execute(String cardId) {
        return cardRepository.setDefaultCard(cardId);
    }
}
