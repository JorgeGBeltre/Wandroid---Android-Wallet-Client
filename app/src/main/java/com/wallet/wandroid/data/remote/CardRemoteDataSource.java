package com.wallet.wandroid.data.remote;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.network.AddCardRequest;
import com.wallet.wandroid.network.CardResponse;
import java.util.List;

public interface CardRemoteDataSource {
    LiveData<Resource<CardResponse>> addCard(AddCardRequest request);
    LiveData<Resource<List<CardResponse>>> getCards();
    LiveData<Resource<Void>> deleteCard(String cardId);
    LiveData<Resource<Void>> setDefaultCard(String cardId);
}
