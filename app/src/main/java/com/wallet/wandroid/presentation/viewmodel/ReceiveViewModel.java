package com.wallet.wandroid.presentation.viewmodel;

import android.graphics.Bitmap;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.wallet.wandroid.data.remote.RetRemoteDataSource;
import com.wallet.wandroid.util.CountdownManager;
import com.wallet.wandroid.util.QrGenerator;
import com.wallet.wandroid.util.RetGenerator;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.lifecycle.HiltViewModel;
import javax.inject.Inject;

@HiltViewModel
public class ReceiveViewModel extends ViewModel {
    private final TokenManager tokenManager;
    private final RetGenerator retGenerator;
    private final QrGenerator qrGenerator;
    private final RetRemoteDataSource retRemoteDataSource;

    private final MutableLiveData<Bitmap> qrCodeBitmap = new MutableLiveData<>();
    private final MutableLiveData<String> retToken = new MutableLiveData<>();
    private final MutableLiveData<String> countdownText = new MutableLiveData<>();

    private CountdownManager countdownManager;

    @Inject
    public ReceiveViewModel(TokenManager tokenManager, RetGenerator retGenerator,
                            QrGenerator qrGenerator, RetRemoteDataSource retRemoteDataSource) {
        this.tokenManager = tokenManager;
        this.retGenerator = retGenerator;
        this.qrGenerator = qrGenerator;
        this.retRemoteDataSource = retRemoteDataSource;
        initTimer();
    }

    public LiveData<Bitmap> getQrCodeBitmap() {
        return qrCodeBitmap;
    }

    public LiveData<String> getRetToken() {
        return retToken;
    }

    public LiveData<String> getCountdownText() {
        return countdownText;
    }

    private void initTimer() {
        countdownManager = new CountdownManager(new CountdownManager.Callback() {
            @Override
            public void onTick(int secondsRemaining) {
                countdownText.setValue("Refreshing in " + secondsRemaining + "s");
            }

            @Override
            public void onExpire() {
                regenerateToken();
            }
        });
    }

    /**
     * Inicia la rotación de tokens y genera el token inicial.
     */
    public void startTokenRotation() {
        countdownManager.start();
        regenerateToken();
    }

    /**
     * Detiene la rotación de tokens.
     */
    public void stopTokenRotation() {
        countdownManager.stop();
    }

    private void regenerateToken() {
        String secretKey = tokenManager.getOrCreateSecretKey();
        String activeRet = retGenerator.generateRet(secretKey);
        retToken.setValue(activeRet);

        // Formato QR Safetix dinámico
        String qrContent = "safetix://receive?ret=" + activeRet;
        Bitmap qrBitmap = qrGenerator.generateQrCode(qrContent, 512);
        qrCodeBitmap.setValue(qrBitmap);

        // Publish the RET to the backend so a sender who scans this QR can resolve it
        // back to us for the next ~60s. Skipped in offline demo mode (no real session).
        if (!tokenManager.isDemoMode()) {
            retRemoteDataSource.registerRet(activeRet);
        }
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        stopTokenRotation();
    }
}
