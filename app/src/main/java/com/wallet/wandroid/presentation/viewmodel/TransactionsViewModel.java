package com.wallet.wandroid.presentation.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.Transaction;
import com.wallet.wandroid.domain.usecase.GetTransactionsUseCase;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.List;
import javax.inject.Inject;

@HiltViewModel
public class TransactionsViewModel extends ViewModel {
    private final GetTransactionsUseCase getTransactionsUseCase;
    private final MediatorLiveData<Resource<List<Transaction>>> transactionsState = new MediatorLiveData<>();

    @Inject
    public TransactionsViewModel(GetTransactionsUseCase getTransactionsUseCase) {
        this.getTransactionsUseCase = getTransactionsUseCase;
    }

    public LiveData<Resource<List<Transaction>>> getTransactionsState() {
        return transactionsState;
    }

    public void loadTransactions(boolean forceRefresh) {
        transactionsState.setValue(Resource.loading());
        LiveData<Resource<List<Transaction>>> source = getTransactionsUseCase.execute(forceRefresh);
        transactionsState.addSource(source, resource -> {
            transactionsState.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                transactionsState.removeSource(source);
            }
        });
    }
}
