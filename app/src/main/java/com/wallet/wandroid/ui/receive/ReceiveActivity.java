package com.wallet.wandroid.ui.receive;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.ActivityReceiveBinding;
import com.wallet.wandroid.domain.model.Wallet;
import com.wallet.wandroid.presentation.viewmodel.ReceiveViewModel;
import com.wallet.wandroid.ui.common.StateView;
import com.wallet.wandroid.ui.paypal.PayPalActivity;
import com.wallet.wandroid.util.QrGenerator;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.List;
import javax.inject.Inject;

@AndroidEntryPoint
public class ReceiveActivity extends AppCompatActivity {
    private ActivityReceiveBinding binding;
    private ReceiveViewModel receiveViewModel;
    private StateView stateView;

    // Live views inside the open Safetix dialog (null when it is closed).
    private ImageView safetixQrView;
    private TextView safetixCountdownView;
    private BottomSheetDialog safetixDialog;

    @Inject
    QrGenerator qrGenerator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityReceiveBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        receiveViewModel = new ViewModelProvider(this).get(ReceiveViewModel.class);
        stateView = new StateView(binding.stateContainer.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());

        // Safetix rotating-RET receive QR
        binding.btnSafetixReceive.setOnClickListener(v -> showSafetixDialog());
        receiveViewModel.getQrCodeBitmap().observe(this, bmp -> {
            if (safetixQrView != null && bmp != null) {
                safetixQrView.setImageBitmap(bmp);
            }
        });
        receiveViewModel.getCountdownText().observe(this, txt -> {
            if (safetixCountdownView != null && txt != null) {
                safetixCountdownView.setText(txt);
            }
        });

        // Real per-chain wallet addresses, loaded from the backend
        receiveViewModel.getWalletsState().observe(this, resource -> {
            if (resource == null) return;
            switch (resource.status) {
                case SUCCESS:
                    bindAddresses(resource.data);
                    break;
                case ERROR:
                    hideAllAddressCards();
                    stateView.showError(R.string.receive_error_title, R.string.state_error_message,
                            R.string.action_retry, v -> receiveViewModel.loadWallets(true));
                    break;
                case EMPTY:
                    hideAllAddressCards();
                    stateView.showEmpty(R.string.receive_empty_title, R.string.receive_empty_message);
                    break;
                default:
                    break;
            }
        });
        receiveViewModel.loadWallets(false);

        binding.btnPaypalConnect.setOnClickListener(v -> {
            startActivity(new android.content.Intent(this, PayPalActivity.class));
        });
    }

    private void hideAllAddressCards() {
        binding.cardEth.setVisibility(View.GONE);
        binding.cardSol.setVisibility(View.GONE);
        binding.cardBtc.setVisibility(View.GONE);
        binding.cardDoge.setVisibility(View.GONE);
    }

    private void bindAddresses(List<Wallet> wallets) {
        stateView.hide();
        hideAllAddressCards();
        if (wallets == null) return;
        for (Wallet w : wallets) {
            String net = w.getBlockchainNetwork() == null ? "" : w.getBlockchainNetwork().toUpperCase();
            String addr = w.getPublicAddress();
            if (addr == null || addr.isEmpty()) continue;
            if (net.contains("ETH")) bindCard(binding.cardEth, binding.tvEthAddress, binding.btnCopyEth, binding.btnQrEth, "Ethereum", addr);
            else if (net.contains("SOL")) bindCard(binding.cardSol, binding.tvSolAddress, binding.btnCopySol, binding.btnQrSol, "Solana", addr);
            else if (net.contains("BTC") || net.contains("BITCOIN")) bindCard(binding.cardBtc, binding.tvBtcAddress, binding.btnCopyBtc, binding.btnQrBtc, "Bitcoin", addr);
            else if (net.contains("DOGE")) bindCard(binding.cardDoge, binding.tvDogeAddress, binding.btnCopyDoge, binding.btnQrDoge, "Dogecoin", addr);
        }
    }

    private void bindCard(View card, TextView preview, View copyBtn, View qrBtn, String label, String address) {
        card.setVisibility(View.VISIBLE);
        preview.setText(shortenAddress(address));
        copyBtn.setOnClickListener(v -> copyToClipboard(label + " Address", address));
        qrBtn.setOnClickListener(v -> showQrDialog(label, address));
    }

    private String shortenAddress(String a) {
        if (a == null) return "";
        return a.length() <= 16 ? a : a.substring(0, 8) + "..." + a.substring(a.length() - 6);
    }

    private void copyToClipboard(String label, String text) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clip = ClipData.newPlainText(label, text);
        if (clipboard != null) {
            clipboard.setPrimaryClip(clip);
            Toast.makeText(this, label + " copied to clipboard", Toast.LENGTH_SHORT).show();
        }
    }

    private void showSafetixDialog() {
        View view = getLayoutInflater().inflate(R.layout.dialog_qr_code, null);

        TextView tvTitle = view.findViewById(R.id.tvQrTitle);
        safetixQrView = view.findViewById(R.id.ivQrImage);
        safetixCountdownView = view.findViewById(R.id.tvQrAddress);
        MaterialButton btnCopy = view.findViewById(R.id.btnCopyAddressInDialog);

        tvTitle.setText("Safetix • Transferencia instantánea");
        btnCopy.setText("Copiar código");
        btnCopy.setOnClickListener(v -> {
            String ret = receiveViewModel.getRetToken().getValue();
            if (ret != null) {
                copyToClipboard("Safetix RET", ret);
            }
        });

        safetixDialog = new BottomSheetDialog(this);
        safetixDialog.setContentView(view);
        safetixDialog.setOnDismissListener(d -> {
            receiveViewModel.stopTokenRotation();
            safetixQrView = null;
            safetixCountdownView = null;
        });

        // Start (or restart) the 30s rotation; each tick refreshes the QR and
        // re-registers the RET with the backend.
        receiveViewModel.startTokenRotation();
        safetixDialog.show();
    }

    private void showQrDialog(String networkName, String address) {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = getLayoutInflater().inflate(R.layout.dialog_qr_code, null);

        TextView tvTitle = view.findViewById(R.id.tvQrTitle);
        ImageView ivQr = view.findViewById(R.id.ivQrImage);
        TextView tvAddress = view.findViewById(R.id.tvQrAddress);
        MaterialButton btnCopy = view.findViewById(R.id.btnCopyAddressInDialog);

        tvTitle.setText(networkName + " address");
        tvAddress.setText(address);

        // Generate QR code
        Bitmap qrBitmap = qrGenerator.generateQrCode(address, 400);
        ivQr.setImageBitmap(qrBitmap);

        btnCopy.setOnClickListener(v -> {
            copyToClipboard(networkName + " Address", address);
            dialog.dismiss();
        });

        dialog.setContentView(view);
        dialog.show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
