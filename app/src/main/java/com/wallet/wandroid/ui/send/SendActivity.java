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
import com.wallet.wandroid.domain.model.Wallet;
import com.wallet.wandroid.presentation.viewmodel.SendViewModel;
import com.wallet.wandroid.util.BarcodeScannerManager;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;

@AndroidEntryPoint
public class SendActivity extends AppCompatActivity {
    private ActivitySendBinding binding;
    private SendViewModel viewModel;
    private boolean isStepTwo = false;

    private static final class TransferOption {
        final String label;
        final String networkCode;
        final String priceSymbol;
        final String tokenSymbol;

        TransferOption(String label, String networkCode, String priceSymbol, String tokenSymbol) {
            this.label = label;
            this.networkCode = networkCode;
            this.priceSymbol = priceSymbol;
            this.tokenSymbol = tokenSymbol;
        }
    }

    private final List<TransferOption> transferOptions = new ArrayList<>();
    private ArrayAdapter<String> networkAdapter;
    private final List<String> networkLabels = new ArrayList<>();
    private Map<String, Double> latestPrices;

    @Inject
    BarcodeScannerManager barcodeScannerManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySendBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(SendViewModel.class);

        populateDefaultOptions();
        networkAdapter = new ArrayAdapter<>(this, R.layout.item_spinner_network, networkLabels);
        networkAdapter.setDropDownViewResource(R.layout.item_spinner_network);
        binding.spinnerNetwork.setAdapter(networkAdapter);

        binding.spinnerNetwork.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateFiatEstimate();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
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
                isStepTwo = false;
                binding.amountDetailsContainer.setVisibility(View.GONE);
                binding.tvTitle.setText("Enviar a");
                binding.btnAction.setText("Continuar");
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
                Toast.makeText(this, "Pegado del portapapeles", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "El portapapeles está vacío", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnScanQr.setOnClickListener(v -> triggerQrScanner());

        binding.btnAction.setOnClickListener(v -> {
            if (!isStepTwo) {
                String address = binding.etAddress.getText() != null ? binding.etAddress.getText().toString().trim() : "";
                if (address.isEmpty()) {
                    Toast.makeText(this, "Ingresa la dirección o código Safetix del destinatario", Toast.LENGTH_SHORT).show();
                    return;
                }
                isStepTwo = true;
                binding.amountDetailsContainer.setVisibility(View.VISIBLE);
                binding.tvTitle.setText("Monto a enviar");
                binding.btnAction.setText("Enviar");
            } else {
                String address = binding.etAddress.getText() != null ? binding.etAddress.getText().toString().trim() : "";
                String amount = binding.etAmount.getText() != null ? binding.etAmount.getText().toString().trim() : "";
                String note = binding.etNote.getText() != null ? binding.etNote.getText().toString().trim() : "";

                int pos = binding.spinnerNetwork.getSelectedItemPosition();
                if (pos >= 0 && pos < transferOptions.size()) {
                    TransferOption selected = transferOptions.get(pos);
                    viewModel.setNetwork(selected.networkCode);
                    viewModel.setTokenSymbol(selected.tokenSymbol);
                }
                viewModel.prepareSend(address, amount, note);
            }
        });

        setupObservers();
    }

    private void populateDefaultOptions() {
        transferOptions.clear();
        transferOptions.add(new TransferOption("Solana (SOL)", "SOL_DEVNET", "SOL", null));
        transferOptions.add(new TransferOption("Ethereum (ETH)", "ETH_SEPOLIA", "ETH", null));
        transferOptions.add(new TransferOption("Bitcoin (BTC)", "BTC_TESTNET", "BTC", null));
        transferOptions.add(new TransferOption("USDC (Solana)", "SOL_DEVNET", "USDC", "USDC"));
        transferOptions.add(new TransferOption("USDC (Ethereum)", "ETH_SEPOLIA", "USDC", "USDC"));
        syncSpinnerLabels();
    }

    private void populateOptionsFromWallets(List<Wallet> wallets) {
        if (wallets == null || wallets.isEmpty()) {
            return;
        }
        String solNet = null;
        String ethNet = null;
        String btcNet = null;

        for (Wallet w : wallets) {
            if (w.getBlockchainNetwork() == null) continue;
            String net = w.getBlockchainNetwork().toUpperCase();
            if (net.startsWith("SOL") && solNet == null) solNet = net;
            else if (net.startsWith("ETH") && ethNet == null) ethNet = net;
            else if (net.startsWith("BTC") && btcNet == null) btcNet = net;
        }

        List<TransferOption> dynamic = new ArrayList<>();
        if (solNet != null) {
            String suffix = solNet.contains("MAINNET") ? "Mainnet" : "Devnet";
            dynamic.add(new TransferOption("Solana (" + suffix + ")", solNet, "SOL", null));
        }
        if (ethNet != null) {
            String suffix = ethNet.contains("MAINNET") ? "Mainnet" : "Sepolia";
            dynamic.add(new TransferOption("Ethereum (" + suffix + ")", ethNet, "ETH", null));
        }
        if (btcNet != null) {
            String suffix = btcNet.contains("MAINNET") ? "Mainnet" : "Testnet";
            dynamic.add(new TransferOption("Bitcoin (" + suffix + ")", btcNet, "BTC", null));
        }
        if (solNet != null) {
            String suffix = solNet.contains("MAINNET") ? "Solana" : "Solana Devnet";
            dynamic.add(new TransferOption("USDC (" + suffix + ")", solNet, "USDC", "USDC"));
        }
        if (ethNet != null) {
            String suffix = ethNet.contains("MAINNET") ? "Ethereum" : "Ethereum Sepolia";
            dynamic.add(new TransferOption("USDC (" + suffix + ")", ethNet, "USDC", "USDC"));
        }

        if (!dynamic.isEmpty()) {
            transferOptions.clear();
            transferOptions.addAll(dynamic);
            syncSpinnerLabels();
            if (networkAdapter != null) {
                networkAdapter.notifyDataSetChanged();
            }
            updateFiatEstimate();
        }
    }

    private void syncSpinnerLabels() {
        networkLabels.clear();
        for (TransferOption opt : transferOptions) {
            networkLabels.add(opt.label);
        }
    }

    private void setupObservers() {
        viewModel.getWallets().observe(this, resource -> {
            if (resource != null && resource.status == Resource.Status.SUCCESS) {
                populateOptionsFromWallets(resource.data);
            }
        });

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
                binding.progressBar.setVisibility(View.GONE);
                binding.btnAction.setEnabled(true);
                binding.btnAction.setText("Enviar");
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
                        binding.btnAction.setText("PROCESANDO...");
                        break;
                    case SUCCESS:
                        binding.progressBar.setVisibility(View.GONE);
                        binding.btnAction.setEnabled(true);
                        binding.btnAction.setText("Enviar");
                        Toast.makeText(this, "¡Transacción enviada con éxito!", Toast.LENGTH_LONG).show();
                        finish();
                        break;
                    case ERROR:
                        binding.progressBar.setVisibility(View.GONE);
                        binding.btnAction.setEnabled(true);
                        binding.btnAction.setText("Enviar");
                        Toast.makeText(this, "Error: " + resource.message, Toast.LENGTH_LONG).show();
                        break;
                }
            }
        });
    }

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
        if (pos >= 0 && pos < transferOptions.size()) {
            String symbol = transferOptions.get(pos).priceSymbol;
            if (latestPrices != null) {
                price = latestPrices.get(symbol);
            }
            if (price == null && "USDC".equalsIgnoreCase(symbol)) {
                price = 1.0d;
            }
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
