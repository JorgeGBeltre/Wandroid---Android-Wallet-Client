package com.wallet.wandroid.presentation.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.Wallet;
import com.wallet.wandroid.domain.model.WalletBalance;
import com.wallet.wandroid.domain.repository.AuthRepository;
import com.wallet.wandroid.domain.usecase.GetBalanceUseCase;
import com.wallet.wandroid.domain.usecase.GetWalletsUseCase;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.List;
import javax.inject.Inject;

@HiltViewModel
public class HomeViewModel extends ViewModel {
    private final GetWalletsUseCase getWalletsUseCase;
    private final GetBalanceUseCase getBalanceUseCase;
    private final AuthRepository authRepository;

    private final MediatorLiveData<Resource<List<Wallet>>> walletsState = new MediatorLiveData<>();
    private final MediatorLiveData<Resource<WalletBalance>> balanceState = new MediatorLiveData<>();
    private final MediatorLiveData<Resource<Void>> logoutState = new MediatorLiveData<>();

    @Inject
    public HomeViewModel(GetWalletsUseCase getWalletsUseCase, GetBalanceUseCase getBalanceUseCase,
                         AuthRepository authRepository) {
        this.getWalletsUseCase = getWalletsUseCase;
        this.getBalanceUseCase = getBalanceUseCase;
        this.authRepository = authRepository;
    }

    public LiveData<Resource<List<Wallet>>> getWalletsState() {
        return walletsState;
    }

    public LiveData<Resource<WalletBalance>> getBalanceState() {
        return balanceState;
    }

    public LiveData<Resource<Void>> getLogoutState() {
        return logoutState;
    }

    public String getUserName() {
        return authRepository.getCurrentUserName();
    }

    public String getUserEmail() {
        return authRepository.getCurrentUserEmail();
    }

    public void loadWallets(boolean forceRefresh) {
        walletsState.setValue(Resource.loading());
        LiveData<Resource<List<Wallet>>> source = getWalletsUseCase.execute(forceRefresh);
        walletsState.addSource(source, resource -> {
            walletsState.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                walletsState.removeSource(source);
            }
        });
    }

    public void loadBalance() {
        balanceState.setValue(Resource.loading());
        LiveData<Resource<WalletBalance>> source = getBalanceUseCase.execute();
        balanceState.addSource(source, resource -> {
            balanceState.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                balanceState.removeSource(source);
            }
        });
    }

    public void logout() {
        logoutState.setValue(Resource.loading());
        LiveData<Resource<Void>> source = authRepository.logout();
        logoutState.addSource(source, resource -> {
            logoutState.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                logoutState.removeSource(source);
            }
        });
    }
}
