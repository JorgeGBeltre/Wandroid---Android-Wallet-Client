package com.wallet.wandroid.data.repository;

import android.content.Context;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import com.wallet.wandroid.R;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.data.local.TransactionDao;
import com.wallet.wandroid.data.local.TransactionEntity;
import com.wallet.wandroid.data.remote.TransactionRemoteDataSource;
import com.wallet.wandroid.domain.model.Transaction;
import com.wallet.wandroid.domain.repository.TransactionRepository;
import com.wallet.wandroid.network.TransactionDto;
import com.wallet.wandroid.util.DemoData;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.qualifiers.ApplicationContext;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class TransactionRepositoryImpl implements TransactionRepository {
    private final TransactionRemoteDataSource remoteDataSource;
    private final TransactionDao transactionDao;
    private final TokenManager tokenManager;
    private final Executor executor;
    private final Context context;

    @Inject
    public TransactionRepositoryImpl(TransactionRemoteDataSource remoteDataSource, TransactionDao transactionDao,
                                     TokenManager tokenManager, Executor executor, @ApplicationContext Context context) {
        this.remoteDataSource = remoteDataSource;
        this.transactionDao = transactionDao;
        this.tokenManager = tokenManager;
        this.executor = executor;
        this.context = context;
    }

    @Override
    public LiveData<Resource<List<Transaction>>> getTransactions(boolean forceRefresh) {
        MediatorLiveData<Resource<List<Transaction>>> result = new MediatorLiveData<>();
        result.setValue(Resource.loading());

        LiveData<List<TransactionEntity>> dbSource = transactionDao.getTransactions();
        result.addSource(dbSource, entities -> {
            List<Transaction> domainList = mapEntities(entities);
            if (domainList.isEmpty() && tokenManager.isDemoMode()) {
                executor.execute(() -> {
                    List<TransactionEntity> demoEntities = new ArrayList<>();
                    int i = 0;
                    for (DemoData.Transaction tx : DemoData.transactions()) {
                        demoEntities.add(new TransactionEntity("demo-tx-" + i++, tx.title, tx.subtitle, tx.amount, tx.incoming, System.currentTimeMillis()));
                    }
                    transactionDao.insertAll(demoEntities);
                });
            } else {
                result.setValue(Resource.success(domainList));
            }
        });

        if (!tokenManager.isDemoMode() && (forceRefresh || dbSource.getValue() == null || dbSource.getValue().isEmpty())) {
            LiveData<Resource<List<TransactionDto>>> remoteSource = remoteDataSource.getTransactions();
            result.addSource(remoteSource, resource -> {
                if (resource.status == Resource.Status.SUCCESS && resource.data != null) {
                    executor.execute(() -> {
                        List<TransactionEntity> entities = new ArrayList<>();
                        for (TransactionDto dto : resource.data) {
                            entities.add(mapDtoToEntity(dto));
                        }
                        transactionDao.deleteAll();
                        transactionDao.insertAll(entities);
                    });
                } else if (resource.status == Resource.Status.ERROR) {
                    List<TransactionEntity> currentVal = dbSource.getValue();
                    if (currentVal == null || currentVal.isEmpty()) {
                        result.setValue(Resource.error(resource.message, null));
                    }
                }
            });
        }

        return result;
    }

    private TransactionEntity mapDtoToEntity(TransactionDto dto) {
        String symbol = symbolFor(dto.blockchainNetwork);
        boolean incoming = dto.isIncoming;
        String direction = context.getString(incoming ? R.string.transaction_received : R.string.transaction_sent);
        String title = direction + " " + symbol;
        String counterpartyAddress = incoming ? dto.fromAddress : dto.toAddress;
        String subtitle = shortAddress(counterpartyAddress) + " · " + (dto.status != null ? dto.status : "");
        String amount = (incoming ? "+" : "-") + trimAmount(dto.amount) + " " + symbol;
        return new TransactionEntity(dto.id, title, subtitle, amount, incoming, 0L);
    }

    private String symbolFor(String network) {
        if (network == null) return "";
        switch (network) {
            case "SOL_DEVNET": return "SOL";
            case "ETH_SEPOLIA": return "ETH";
            case "BTC_TESTNET": return "BTC";
            default: return network;
        }
    }

    private String shortAddress(String address) {
        if (address == null) return "";
        if (address.length() <= 12) return address;
        return address.substring(0, 6) + "…" + address.substring(address.length() - 4);
    }

    private String trimAmount(double value) {
        return new java.math.BigDecimal(String.valueOf(value)).stripTrailingZeros().toPlainString();
    }

    private List<Transaction> mapEntities(List<TransactionEntity> entities) {
        List<Transaction> list = new ArrayList<>();
        if (entities != null) {
            for (TransactionEntity e : entities) {
                list.add(new Transaction(e.id, e.title, e.subtitle, e.amount, e.incoming));
            }
        }
        return list;
    }
}
