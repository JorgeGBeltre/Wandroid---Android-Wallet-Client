package com.wallet.wandroid.ui.send;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.wallet.wandroid.R;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.databinding.ActivitySendBinding;
import com.wallet.wandroid.presentation.viewmodel.SendViewModel;
import com.wallet.wandroid.util.BarcodeScannerManager;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.Map;
import javax.inject.Inject;

@AndroidEntryPoint
public class SendActivity extends AppCompatActivity {
    private ActivitySendBinding binding;
    private SendViewModel viewModel;
    private boolean isStepTwo = false;

    // Display labels shown in the picker, parallel to the backend network codes below.
    private static final String[] NETWORK_LABELS =
            {"Solana (Devnet)", "Ethereum (Sepolia)", "Bitcoin (Testnet)"};
    private static final String[] NETWORK_CODES =
            {"SOL_DEVNET", "ETH_SEPOLIA", "BTC_TESTNET"};
    // Asset symbol used to look up the live USD price, parallel to NETWORK_CODES above.
    private static final String[] NETWORK_SYMBOLS = {"SOL", "ETH", "BTC"};

    private Map<String, Double> latestPrices;

    @Inject
    BarcodeScannerManager barcodeScannerManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySendBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(SendViewModel.class);

        // Network picker (the sender chooses which chain to transfer on).
        ArrayAdapter<String> networkAdapter =
                new ArrayAdapter<>(this, R.layout.item_spinner_network, NETWORK_LABELS);
        networkAdapter.setDropDownViewResource(R.layout.item_spinner_network);
        binding.spinnerNetwork.setAdapter(networkAdapter);

        binding.spinnerNetwork.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateFiatEstimate();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // no-op
            }
        });

        binding.etAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateFiatEstimate();
            }
        });

        binding.btnBack.setOnClickListener(v -> {
            if (isStepTwo) {
                // Return to step 1
                isStepTwo = false;
                binding.amountDetailsContainer.setVisibility(View.GONE);
                binding.tvTitle.setText("Send to");
                binding.btnAction.setText("Continue");
            } else {
                finish();
            }
        });

        binding.btnPaste.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null && clipboard.hasPrimaryClip()) {
                ClipData.Item item = clipboard.getPrimaryClip().getItemAt(0);
                String pasteData = item.getText() != null ? item.getText().toString() : "";
                binding.etAddress.setText(pasteData);
                Toast.makeText(this, "Pasted from clipboard", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Clipboard is empty", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnScanQr.setOnClickListener(v -> triggerQrScanner());

        binding.btnAction.setOnClickListener(v -> {
            if (!isStepTwo) {
                String address = binding.etAddress.getText() != null ? binding.etAddress.getText().toString().trim() : "";
                if (address.isEmpty()) {
                    Toast.makeText(this, "Please enter recipient address or ENS", Toast.LENGTH_SHORT).show();
                    return;
                }
                // Transition to Step 2
                isStepTwo = true;
                binding.amountDetailsContainer.setVisibility(View.VISIBLE);
                binding.tvTitle.setText("Enter amount");
                binding.btnAction.setText("Send");
            } else {
                String address = binding.etAddress.getText() != null ? binding.etAddress.getText().toString().trim() : "";
                String amount = binding.etAmount.getText() != null ? binding.etAmount.getText().toString().trim() : "";
                String note = binding.etNote.getText() != null ? binding.etNote.getText().toString().trim() : "";

                int pos = binding.spinnerNetwork.getSelectedItemPosition();
                if (pos >= 0 && pos < NETWORK_CODES.length) {
                    viewModel.setNetwork(NETWORK_CODES[pos]);
                }
                viewModel.prepareSend(address, amount, note);
            }
        });

        setupObservers();
    }

    private void setupObservers() {
        viewModel.getPrices().observe(this, resource -> {
            if (resource != null && resource.status == Resource.Status.SUCCESS) {
                latestPrices = resource.data;
            } else if (resource != null && resource.status == Resource.Status.ERROR) {
                latestPrices = null;
            }
            updateFiatEstimate();
        });

        viewModel.getRecipientToken().observe(this, token -> {
            if (token != null) {
                binding.etAddress.setText(token);
            }
        });

        viewModel.getValidationError().observe(this, error -> {
            if (error != null) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show();
            }
        });

        viewModel.getOtpRequiredEvent().observe(this, recipientName -> {
            if (recipientName != null) {
                // Reset the button so cancelling the dialog leaves a usable screen.
                binding.progressBar.setVisibility(View.GONE);
                binding.btnAction.setEnabled(true);
                binding.btnAction.setText("Send");
                showOtpDialog(recipientName);
                viewModel.onOtpPromptHandled();
            }
        });

        viewModel.getSendState().observe(this, resource -> {
            if (resource != null) {
                switch (resource.status) {
                    case LOADING:
                        binding.progressBar.setVisibility(View.VISIBLE);
                        binding.btnAction.setEnabled(false);
                        binding.btnAction.setText("PROCESSING...");
                        break;
                    case SUCCESS:
                        binding.progressBar.setVisibility(View.GONE);
                        binding.btnAction.setEnabled(true);
                        binding.btnAction.setText("Send");
                        Toast.makeText(this, "Transacción enviada con éxito!", Toast.LENGTH_LONG).show();
                        finish();
                        break;
                    case ERROR:
                        binding.progressBar.setVisibility(View.GONE);
                        binding.btnAction.setEnabled(true);
                        binding.btnAction.setText("Send");
                        Toast.makeText(this, "Error: " + resource.message, Toast.LENGTH_LONG).show();
                        break;
                }
            }
        });
    }

    /**
     * Recomputes the fiat estimate as amount * price[selectedSymbol]. Falls back to the
     * honest zero placeholder if the amount is empty/invalid/zero or the live price for
     * the selected asset isn't available yet — never shows a fabricated number.
     */
    private void updateFiatEstimate() {
        String amountText = binding.etAmount.getText() != null
                ? binding.etAmount.getText().toString().trim() : "";

        double amount;
        try {
            amount = amountText.isEmpty() ? 0d : Double.parseDouble(amountText);
        } catch (NumberFormatException e) {
            amount = 0d;
        }

        int pos = binding.spinnerNetwork.getSelectedItemPosition();
        Double price = null;
        if (latestPrices != null && pos >= 0 && pos < NETWORK_SYMBOLS.length) {
            price = latestPrices.get(NETWORK_SYMBOLS[pos]);
        }

        if (amount <= 0d || price == null) {
            binding.tvFiatEstimate.setText(R.string.send_amount_fiat_zero);
            return;
        }

        double usd = amount * price;
        binding.tvFiatEstimate.setText(getString(R.string.send_amount_fiat_fmt, usd));
    }

    private void showOtpDialog(String recipientName) {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint("Código de 6 dígitos");

        new AlertDialog.Builder(this)
                .setTitle("Confirmar envío")
                .setMessage("Enviando a " + recipientName + ".\nIntroduce el código de verificación que te enviamos.")
                .setView(input)
                .setPositiveButton("Confirmar", (dialog, which) ->
                        viewModel.confirmSendWithOtp(input.getText() != null ? input.getText().toString() : ""))
                .setNegativeButton("Cancelar", (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void triggerQrScanner() {
        barcodeScannerManager.startScan(this, "Escanea el código QR de WalletApp");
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

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
