package com.wallet.wandroid.di;

import com.wallet.wandroid.data.remote.AuthRemoteDataSource;
import com.wallet.wandroid.data.remote.AuthRemoteDataSourceImpl;
import com.wallet.wandroid.data.remote.WalletRemoteDataSource;
import com.wallet.wandroid.data.remote.WalletRemoteDataSourceImpl;
import com.wallet.wandroid.data.remote.CardRemoteDataSource;
import com.wallet.wandroid.data.remote.CardRemoteDataSourceImpl;
import com.wallet.wandroid.data.remote.RetRemoteDataSource;
import com.wallet.wandroid.data.remote.RetRemoteDataSourceImpl;
import com.wallet.wandroid.data.remote.TransactionRemoteDataSource;
import com.wallet.wandroid.data.remote.TransactionRemoteDataSourceImpl;
import com.wallet.wandroid.data.remote.MnemonicRemoteDataSource;
import com.wallet.wandroid.data.remote.MnemonicRemoteDataSourceImpl;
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
    public abstract AuthRemoteDataSource bindAuthRemoteDataSource(AuthRemoteDataSourceImpl impl);

    @Binds
    @Singleton
    public abstract WalletRemoteDataSource bindWalletRemoteDataSource(WalletRemoteDataSourceImpl impl);

    @Binds
    @Singleton
    public abstract CardRemoteDataSource bindCardRemoteDataSource(CardRemoteDataSourceImpl impl);

    @Binds
    @Singleton
    public abstract RetRemoteDataSource bindRetRemoteDataSource(RetRemoteDataSourceImpl impl);

    @Binds
    @Singleton
    public abstract TransactionRemoteDataSource bindTransactionRemoteDataSource(TransactionRemoteDataSourceImpl impl);

    @Binds
    @Singleton
    public abstract MnemonicRemoteDataSource bindMnemonicRemoteDataSource(MnemonicRemoteDataSourceImpl impl);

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
