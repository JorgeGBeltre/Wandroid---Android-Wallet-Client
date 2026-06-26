package com.wallet.wandroid.ui.send;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.wallet.wandroid.R;
import com.wallet.wandroid.presentation.viewmodel.SendViewModel;
import com.wallet.wandroid.util.BarcodeScannerManager;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;

@AndroidEntryPoint
public class SendActivity extends AppCompatActivity {

    @Inject
    BarcodeScannerManager barcodeScannerManager;

    private SendViewModel viewModel;
    
    private EditText etAmount;
    private TextInputLayout tilAddress;
    private TextInputEditText etAddress;
    private TextInputEditText etNote;
    private MaterialButton btnSend;
    private MaterialButton btnScanQr;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_send);

        // Bind views
        ImageView btnBack = findViewById(R.id.btnBack);
        btnSend = findViewById(R.id.btnSend);
        btnScanQr = findViewById(R.id.btnScanQr);
        etAmount = findViewById(R.id.etAmount);
        tilAddress = findViewById(R.id.tilAddress);
        etAddress = findViewById(R.id.etAddress);
        etNote = findViewById(R.id.etNote);

        // Initialize ViewModel
        viewModel = new ViewModelProvider(this).get(SendViewModel.class);

        // Set up observers
        viewModel.getRecipientToken().observe(this, token -> {
            if (token != null && etAddress != null) {
                etAddress.setText(token);
                tilAddress.setError(null);
            }
        });

        viewModel.getValidationError().observe(this, error -> {
            if (tilAddress != null) {
                tilAddress.setError(error);
            }
            if (error != null) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getSendState().observe(this, resource -> {
            if (resource != null) {
                switch (resource.status) {
                    case LOADING:
                        btnSend.setEnabled(false);
                        btnSend.setText("PROCESANDO...");
                        break;
                    case SUCCESS:
                        btnSend.setEnabled(true);
                        btnSend.setText("CONFIRMAR ENVÍO");
                        Toast.makeText(this, "Transacción enviada con éxito!", Toast.LENGTH_LONG).show();
                        finish();
                        break;
                    case ERROR:
                        btnSend.setEnabled(true);
                        btnSend.setText("CONFIRMAR ENVÍO");
                        Toast.makeText(this, "Error: " + resource.message, Toast.LENGTH_LONG).show();
                        break;
                }
            }
        });

        // Click listeners
        btnBack.setOnClickListener(v -> finish());

        btnScanQr.setOnClickListener(v -> triggerQrScanner());

        btnSend.setOnClickListener(v -> {
            String address = etAddress.getText() != null ? etAddress.getText().toString().trim() : "";
            String amount = etAmount.getText() != null ? etAmount.getText().toString().trim() : "";
            String note = etNote.getText() != null ? etNote.getText().toString().trim() : "";
            viewModel.prepareSend(address, amount, note);
        });
    }

    private void triggerQrScanner() {
        tilAddress.setError(null);
        barcodeScannerManager.startScan(this, "Escanea el código QR Safetix");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        boolean handled = barcodeScannerManager.handleActivityResult(requestCode, resultCode, data, new BarcodeScannerManager.ScanCallback() {
            @Override
            public void onSuccess(String result) {
                viewModel.processScannedQr(result);
            }

            @Override
            public void onCancelled() {
                Toast.makeText(SendActivity.this, "Escaneo cancelado por el usuario", Toast.LENGTH_SHORT).show();
            }
        });
        
        if (!handled) {
            super.onActivityResult(requestCode, resultCode, data);
        }
    }
}
