package com.wallet.wandroid.di;

import com.wallet.wandroid.data.repository.AuthRepositoryImpl;
import com.wallet.wandroid.data.repository.CardRepositoryImpl;
import com.wallet.wandroid.data.repository.TransactionRepositoryImpl;
import com.wallet.wandroid.data.repository.WalletRepositoryImpl;
import com.wallet.wandroid.domain.repository.AuthRepository;
import com.wallet.wandroid.domain.repository.CardRepository;
import com.wallet.wandroid.domain.repository.TransactionRepository;
import com.wallet.wandroid.domain.repository.WalletRepository;
import dagger.Binds;
import dagger.Module;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;
import javax.inject.Singleton;

@Module
@InstallIn(SingletonComponent.class)
public abstract class RepositoryModule {

    @Binds
    @Singleton
    public abstract AuthRepository bindAuthRepository(AuthRepositoryImpl impl);

    @Binds
    @Singleton
    public abstract WalletRepository bindWalletRepository(WalletRepositoryImpl impl);

    @Binds
    @Singleton
    public abstract CardRepository bindCardRepository(CardRepositoryImpl impl);

    @Binds
    @Singleton
    public abstract TransactionRepository bindTransactionRepository(TransactionRepositoryImpl impl);
}
