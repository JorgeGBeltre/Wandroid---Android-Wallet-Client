package com.wallet.wandroid.di;

import android.content.Context;
import androidx.room.Room;
import com.wallet.wandroid.data.local.CardDao;
import com.wallet.wandroid.data.local.TransactionDao;
import com.wallet.wandroid.data.local.WalletDao;
import com.wallet.wandroid.data.local.WalletDatabase;
import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@Module
@InstallIn(SingletonComponent.class)
public class DatabaseModule {

    @Provides
    @Singleton
    public WalletDatabase provideDatabase(@ApplicationContext Context context) {
        return Room.databaseBuilder(
                context,
                WalletDatabase.class,
                "wallet_database"
        )
        .fallbackToDestructiveMigration()
        .build();
    }

    @Provides
    @Singleton
    public WalletDao provideWalletDao(WalletDatabase database) {
        return database.walletDao();
    }

    @Provides
    @Singleton
    public CardDao provideCardDao(WalletDatabase database) {
        return database.cardDao();
    }

    @Provides
    @Singleton
    public TransactionDao provideTransactionDao(WalletDatabase database) {
        return database.transactionDao();
    }
}
