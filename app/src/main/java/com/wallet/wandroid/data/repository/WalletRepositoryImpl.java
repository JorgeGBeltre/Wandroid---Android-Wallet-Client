package com.wallet.wandroid.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.data.local.WalletDao;
import com.wallet.wandroid.data.local.WalletEntity;
import com.wallet.wandroid.domain.model.AssetBalance;
import com.wallet.wandroid.domain.model.Wallet;
import com.wallet.wandroid.domain.model.WalletBalance;
import com.wallet.wandroid.domain.model.Yield;
import com.wallet.wandroid.domain.repository.WalletRepository;
import com.wallet.wandroid.network.AssetBalanceDto;
import com.wallet.wandroid.network.PriceDto;
import com.wallet.wandroid.network.WalletBalanceResponse;
import com.wallet.wandroid.network.WalletDto;
import com.wallet.wandroid.network.YieldDto;
import com.wallet.wandroid.util.DemoData;
import com.wallet.wandroid.util.TokenManager;
import com.wallet.wandroid.data.remote.WalletRemoteDataSource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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

    @Override
    public LiveData<Resource<WalletBalance>> getBalance() {
        // Demo mode has no real session — synthesize balances from the demo wallets.
        if (tokenManager.isDemoMode()) {
            MutableLiveData<Resource<WalletBalance>> demo = new MutableLiveData<>();
            List<AssetBalance> assets = new ArrayList<>();
            double total = 0;
            for (WalletDto w : DemoData.wallets()) {
                assets.add(new AssetBalance(w.blockchainNetwork, w.walletName, w.balance, w.balance));
                total += w.balance;
            }
            demo.setValue(Resource.success(new WalletBalance(total, assets)));
            return demo;
        }

        MediatorLiveData<Resource<WalletBalance>> result = new MediatorLiveData<>();
        result.setValue(Resource.loading());

        LiveData<Resource<WalletBalanceResponse>> remote = remoteDataSource.getBalance();
        result.addSource(remote, res -> {
            if (res == null) return;
            switch (res.status) {
                case SUCCESS:
                    result.setValue(Resource.success(mapBalance(res.data)));
                    result.removeSource(remote);
                    break;
                case ERROR:
                    result.setValue(Resource.error(res.message, res.exception));
                    result.removeSource(remote);
                    break;
                default:
                    break;
            }
        });

        return result;
    }

    @Override
    public LiveData<Resource<Map<String, Double>>> getPrices() {
        // Demo mode has no real session — use the static fallback price map.
        if (tokenManager.isDemoMode()) {
            MutableLiveData<Resource<Map<String, Double>>> demo = new MutableLiveData<>();
            demo.setValue(Resource.success(DemoData.prices()));
            return demo;
        }

        MediatorLiveData<Resource<Map<String, Double>>> result = new MediatorLiveData<>();
        result.setValue(Resource.loading());

        LiveData<Resource<List<PriceDto>>> remote = remoteDataSource.getPrices();
        result.addSource(remote, res -> {
            if (res == null) return;
            switch (res.status) {
                case SUCCESS:
                    result.setValue(Resource.success(mapPrices(res.data)));
                    result.removeSource(remote);
                    break;
                case ERROR:
                    result.setValue(Resource.error(res.message, res.exception));
                    result.removeSource(remote);
                    break;
                default:
                    break;
            }
        });

        return result;
    }

    @Override
    public LiveData<Resource<List<Yield>>> getYields() {
        // Demo mode has no real session — return an empty list rather than a fabricated APY.
        if (tokenManager.isDemoMode()) {
            MutableLiveData<Resource<List<Yield>>> demo = new MutableLiveData<>();
            demo.setValue(Resource.success(DemoData.yields()));
            return demo;
        }

        MediatorLiveData<Resource<List<Yield>>> result = new MediatorLiveData<>();
        result.setValue(Resource.loading());

        LiveData<Resource<List<YieldDto>>> remote = remoteDataSource.getYields();
        result.addSource(remote, res -> {
            if (res == null) return;
            switch (res.status) {
                case SUCCESS:
                    result.setValue(Resource.success(mapYields(res.data)));
                    result.removeSource(remote);
                    break;
                case ERROR:
                    result.setValue(Resource.error(res.message, res.exception));
                    result.removeSource(remote);
                    break;
                default:
                    break;
            }
        });

        return result;
    }

    private List<Yield> mapYields(List<YieldDto> dtos) {
        List<Yield> yields = new ArrayList<>();
        if (dtos != null) {
            for (YieldDto y : dtos) {
                yields.add(new Yield(y.project, y.symbol, y.apy, y.chain));
            }
        }
        return yields;
    }

    private Map<String, Double> mapPrices(List<PriceDto> dtos) {
        Map<String, Double> prices = new HashMap<>();
        if (dtos != null) {
            for (PriceDto p : dtos) {
                if (p.symbol != null) {
                    prices.put(p.symbol.toUpperCase(Locale.ROOT), p.usdPrice);
                }
            }
        }
        return prices;
    }

    private WalletBalance mapBalance(WalletBalanceResponse dto) {
        List<AssetBalance> assets = new ArrayList<>();
        double total = dto != null ? dto.totalUsdValue : 0;
        if (dto != null && dto.assets != null) {
            for (AssetBalanceDto a : dto.assets) {
                assets.add(new AssetBalance(a.symbol, a.name, a.balance, a.usdValue));
            }
        }
        return new WalletBalance(total, assets);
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
