package com.wallet.wandroid.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.data.local.WalletDao;
import com.wallet.wandroid.data.local.WalletEntity;
import com.wallet.wandroid.domain.model.Wallet;
import com.wallet.wandroid.domain.repository.WalletRepository;
import com.wallet.wandroid.network.WalletDto;
import com.wallet.wandroid.util.DemoData;
import com.wallet.wandroid.util.TokenManager;
import com.wallet.wandroid.data.remote.WalletRemoteDataSource;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class WalletRepositoryImpl implements WalletRepository {
    private final WalletRemoteDataSource remoteDataSource;
    private final WalletDao walletDao;
    private final TokenManager tokenManager;
    private final Executor executor;

    @Inject
    public WalletRepositoryImpl(WalletRemoteDataSource remoteDataSource, WalletDao walletDao, TokenManager tokenManager, Executor executor) {
        this.remoteDataSource = remoteDataSource;
        this.walletDao = walletDao;
        this.tokenManager = tokenManager;
        this.executor = executor;
    }

    @Override
    public LiveData<Resource<List<Wallet>>> getWallets(boolean forceRefresh) {
        MediatorLiveData<Resource<List<Wallet>>> result = new MediatorLiveData<>();
        result.setValue(Resource.loading());

        LiveData<List<WalletEntity>> dbSource = walletDao.getWallets();
        result.addSource(dbSource, entities -> {
            List<Wallet> domainList = mapEntities(entities);
            if (domainList.isEmpty() && tokenManager.isDemoMode()) {
                executor.execute(() -> {
                    List<WalletEntity> demoEntities = new ArrayList<>();
                    for (WalletDto dto : DemoData.wallets()) {
                        demoEntities.add(new WalletEntity(dto.id, dto.walletName, dto.publicAddress, dto.blockchainNetwork, dto.balance));
                    }
                    walletDao.insertAll(demoEntities);
                });
            } else {
                result.setValue(Resource.success(domainList));
            }
        });

        if (!tokenManager.isDemoMode() && (forceRefresh || dbSource.getValue() == null || dbSource.getValue().isEmpty())) {
            LiveData<Resource<List<WalletDto>>> remoteSource = remoteDataSource.getWallets();
            result.addSource(remoteSource, resource -> {
                if (resource.status == Resource.Status.SUCCESS && resource.data != null) {
                    executor.execute(() -> {
                        List<WalletEntity> entities = new ArrayList<>();
                        for (WalletDto dto : resource.data) {
                            entities.add(new WalletEntity(dto.id, dto.walletName, dto.publicAddress, dto.blockchainNetwork, dto.balance));
                        }
                        walletDao.deleteAll();
                        walletDao.insertAll(entities);
                    });
                } else if (resource.status == Resource.Status.ERROR) {
                    List<WalletEntity> currentVal = dbSource.getValue();
                    if (currentVal == null || currentVal.isEmpty()) {
                        result.setValue(Resource.error(resource.message, null));
                    }
                }
            });
        }

        return result;
    }

    private List<Wallet> mapEntities(List<WalletEntity> entities) {
        List<Wallet> list = new ArrayList<>();
        if (entities != null) {
            for (WalletEntity e : entities) {
                list.add(new Wallet(e.id, e.walletName, e.publicAddress, e.blockchainNetwork, e.balance));
            }
        }
        return list;
    }
}
