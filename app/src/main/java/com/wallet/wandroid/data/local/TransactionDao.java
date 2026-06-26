package com.wallet.wandroid.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import java.util.List;

@Dao
public interface TransactionDao {
    @Query("SELECT * FROM transactions")
    LiveData<List<TransactionEntity>> getTransactions();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<TransactionEntity> transactions);

    @Query("DELETE FROM transactions")
    void deleteAll();
}
