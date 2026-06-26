package com.wallet.wandroid.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import java.util.List;

@Dao
public interface WalletDao {
    @Query("SELECT * FROM wallets")
    LiveData<List<WalletEntity>> getWallets();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<WalletEntity> wallets);

    @Query("DELETE FROM wallets")
    void deleteAll();
}
