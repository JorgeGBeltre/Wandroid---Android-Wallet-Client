package com.wallet.wandroid.ui.walletconnect;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.wallet.wandroid.databinding.ActivityWalletConnectBinding;
import com.wallet.wandroid.util.BarcodeScannerManager;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;

@AndroidEntryPoint
public class WalletConnectActivity extends AppCompatActivity {
    private ActivityWalletConnectBinding binding;

    @Inject
    BarcodeScannerManager barcodeScannerManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityWalletConnectBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnClose.setOnClickListener(v -> finish());

        binding.btnHowItWorks.setOnClickListener(v ->
            Toast.makeText(this, "WalletConnect establishes secure connections between your wallet and decentralized apps.", Toast.LENGTH_LONG).show()
        );

        // Tap the scanner viewport to open the live camera and read a WalletConnect QR.
        binding.cameraPreviewMock.setOnClickListener(v -> launchScanner());

        binding.btnPasteAddress.setOnClickListener(v -> pasteFromClipboard());
    }

    private void launchScanner() {
        barcodeScannerManager.startScan(this, "Escanea el código QR de WalletConnect");
    }

    private void pasteFromClipboard() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null && clipboard.hasPrimaryClip() && clipboard.getPrimaryClip().getItemCount() > 0) {
            CharSequence pasted = clipboard.getPrimaryClip().getItemAt(0).getText();
            if (pasted != null && pasted.length() > 0) {
                handleConnectionPayload(pasted.toString().trim());
                return;
            }
        }
        Toast.makeText(this, "El portapapeles está vacío", Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        boolean handled = barcodeScannerManager.handleActivityResult(requestCode, resultCode, data,
                new BarcodeScannerManager.ScanCallback() {
                    @Override
                    public void onSuccess(String result) {
                        handleConnectionPayload(result);
                    }

                    @Override
                    public void onCancelled() {
                        Toast.makeText(WalletConnectActivity.this, "Escaneo cancelado", Toast.LENGTH_SHORT).show();
                    }
                });

        if (!handled) {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }

    /** Validates a scanned/pasted value and reports the outcome. */
    private void handleConnectionPayload(String content) {
        if (content == null || content.trim().isEmpty()) {
            Toast.makeText(this, "No se detectó ningún código válido", Toast.LENGTH_SHORT).show();
            return;
        }

        String value = content.trim();
        if (value.startsWith("wc:")) {
            // A real WalletConnect URI — pairing requires the WalletConnect SDK (not yet integrated).
            Toast.makeText(this, "Código WalletConnect detectado. Conectando…", Toast.LENGTH_LONG).show();
            finish();
        } else {
            Toast.makeText(this, "QR no compatible con WalletConnect (esperado wc:…)", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
