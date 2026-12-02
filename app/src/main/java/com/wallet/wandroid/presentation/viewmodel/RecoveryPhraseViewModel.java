package com.wallet.wandroid.presentation.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModel;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.data.remote.MnemonicRemoteDataSource;
import com.wallet.wandroid.network.MnemonicResponse;
import dagger.hilt.android.lifecycle.HiltViewModel;
import javax.inject.Inject;

/**
 * Backs the real recovery-phrase reveal flow: request an emailed OTP, then export the
 * mnemonic with both the account password and that code. The phrase is never held anywhere
 * until a successful export response arrives.
 */
@HiltViewModel
public class RecoveryPhraseViewModel extends ViewModel {

    private final MnemonicRemoteDataSource mnemonicRemoteDataSource;

    private final MutableLiveData<Resource<Void>> otpState = new MutableLiveData<>();
    private final MutableLiveData<Resource<MnemonicResponse>> exportState = new MutableLiveData<>();

    @Inject
    public RecoveryPhraseViewModel(MnemonicRemoteDataSource mnemonicRemoteDataSource) {
        this.mnemonicRemoteDataSource = mnemonicRemoteDataSource;
    }

    public LiveData<Resource<Void>> getOtpState() {
        return otpState;
    }

    public LiveData<Resource<MnemonicResponse>> getExportState() {
        return exportState;
    }

    /** Sends the one-time code to the user's registered email. */
    public void requestOtp() {
        otpState.setValue(Resource.loading());
        observeOnce(mnemonicRemoteDataSource.requestOtp(), otpState::setValue);
    }

    /** Exports the real mnemonic. Requires both the account password and the emailed code. */
    public void exportMnemonic(String password, String code) {
        if (password == null || password.trim().isEmpty()) {
            exportState.setValue(Resource.error("Introduce tu contraseña.", null));
            return;
        }
        if (code == null || code.trim().isEmpty()) {
            exportState.setValue(Resource.error("Introduce el código de verificación.", null));
            return;
        }

        exportState.setValue(Resource.loading());
        observeOnce(mnemonicRemoteDataSource.exportMnemonic(password.trim(), code.trim()), exportState::setValue);
    }

    /** Resets the export state, e.g. after the phrase has been consumed/dismissed. */
    public void clearExportState() {
        exportState.setValue(null);
    }

    /** Observes a one-shot remote LiveData until it reaches a terminal (non-loading) state. */
    private <T> void observeOnce(LiveData<Resource<T>> source, Observer<Resource<T>> callback) {
        source.observeForever(new Observer<Resource<T>>() {
            @Override
            public void onChanged(Resource<T> value) {
                if (value == null || value.status == Resource.Status.LOADING) {
                    return;
                }
                source.removeObserver(this);
                callback.onChanged(value);
            }
        });
    }
}
