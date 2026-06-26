package com.wallet.wandroid.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.data.local.TransactionDao;
import com.wallet.wandroid.data.local.TransactionEntity;
import com.wallet.wandroid.domain.model.Transaction;
import com.wallet.wandroid.domain.repository.TransactionRepository;
import com.wallet.wandroid.util.DemoData;
import com.wallet.wandroid.util.TokenManager;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class TransactionRepositoryImpl implements TransactionRepository {
    private final TransactionDao transactionDao;
    private final TokenManager tokenManager;
    private final Executor executor;

    @Inject
    public TransactionRepositoryImpl(TransactionDao transactionDao, TokenManager tokenManager, Executor executor) {
        this.transactionDao = transactionDao;
        this.tokenManager = tokenManager;
        this.executor = executor;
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

        return result;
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
