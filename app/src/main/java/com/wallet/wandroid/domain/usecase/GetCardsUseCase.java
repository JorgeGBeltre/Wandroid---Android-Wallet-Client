package com.wallet.wandroid.domain.usecase;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.Card;
import com.wallet.wandroid.domain.repository.CardRepository;
import java.util.List;
import javax.inject.Inject;

public class GetCardsUseCase {
    private final CardRepository cardRepository;

    @Inject
    public GetCardsUseCase(CardRepository cardRepository) {
        this.cardRepository = cardRepository;
    }

    public LiveData<Resource<List<Card>>> execute(boolean forceRefresh) {
        return cardRepository.getCards(forceRefresh);
    }
}
