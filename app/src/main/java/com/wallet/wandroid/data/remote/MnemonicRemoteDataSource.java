package com.wallet.wandroid.data.remote;

import androidx.lifecycle.LiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.network.MnemonicResponse;

/**
 * Remote calls for revealing the user's real wallet recovery phrase.
 * Exporting the mnemonic requires both an emailed one-time code and the account password.
 */
public interface MnemonicRemoteDataSource {

    /** Requests the one-time code (emailed) needed to export the real mnemonic. */
    LiveData<Resource<Void>> requestOtp();

    /** Exports the real mnemonic. Requires both the account password and the emailed code. */
    LiveData<Resource<MnemonicResponse>> exportMnemonic(String password, String code);
}
