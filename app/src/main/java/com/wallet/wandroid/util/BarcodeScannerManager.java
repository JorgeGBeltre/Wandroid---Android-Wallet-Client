package com.wallet.wandroid.util;

import android.app.Activity;
import android.content.Intent;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class BarcodeScannerManager {

    @Inject
    public BarcodeScannerManager() {}

    public interface ScanCallback {
        void onSuccess(String result);
        void onCancelled();
    }

    /**
     * Inicia el escaneo del código QR configurando el IntentIntegrator.
     */
    public void startScan(Activity activity, String prompt) {
        IntentIntegrator integrator = new IntentIntegrator(activity);
        integrator.setDesiredBarcodeFormats(IntentIntegrator.QR_CODE);
        integrator.setPrompt(prompt != null ? prompt : "Escanea el código QR Safetix");
        integrator.setCameraId(0);
        integrator.setBeepEnabled(false);
        integrator.setBarcodeImageEnabled(false);
        integrator.setOrientationLocked(true); // keep the scanner in the app's portrait orientation
        integrator.initiateScan();
    }

    /**
     * Parsea el resultado del intent de escaneo en la Activity.
     */
    public boolean handleActivityResult(int requestCode, int resultCode, Intent data, ScanCallback callback) {
        IntentResult result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result != null) {
            if (result.getContents() == null) {
                callback.onCancelled();
            } else {
                callback.onSuccess(result.getContents());
            }
            return true;
        }
        return false;
    }
}
