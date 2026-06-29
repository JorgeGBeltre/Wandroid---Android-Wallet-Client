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
import com.wallet.wandroid.presentation.viewmodel.ReceiveViewModel;
import com.wallet.wandroid.ui.paypal.PayPalActivity;
import com.wallet.wandroid.util.QrGenerator;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;

@AndroidEntryPoint
public class ReceiveActivity extends AppCompatActivity {
    private ActivityReceiveBinding binding;
    private ReceiveViewModel receiveViewModel;

    // Live views inside the open Safetix dialog (null when it is closed).
    private ImageView safetixQrView;
    private TextView safetixCountdownView;
    private BottomSheetDialog safetixDialog;

    @Inject
    QrGenerator qrGenerator;

    private static final String ETH_ADDR = "0x7f8849b294333ea3770183d2d284f183923b6a88";
    private static final String SOL_ADDR = "GhXPVx294333ea3770183d2d284f183923b6a88Sup1z";
    private static final String BTC_ADDR = "bc1qw849b294333ea3770183d2d284f183923b6a88zq7ap";
    private static final String DOGE_ADDR = "D8Krv849b294333ea3770183d2d284f183923b6a88W5j2";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityReceiveBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        receiveViewModel = new ViewModelProvider(this).get(ReceiveViewModel.class);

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

        // Copy actions
        binding.btnCopyEth.setOnClickListener(v -> copyToClipboard("Ethereum Address", ETH_ADDR));
        binding.btnCopySol.setOnClickListener(v -> copyToClipboard("Solana Address", SOL_ADDR));
        binding.btnCopyBtc.setOnClickListener(v -> copyToClipboard("Bitcoin Address", BTC_ADDR));
        binding.btnCopyDoge.setOnClickListener(v -> copyToClipboard("Dogecoin Address", DOGE_ADDR));

        // QR actions
        binding.btnQrEth.setOnClickListener(v -> showQrDialog("Ethereum", ETH_ADDR));
        binding.btnQrSol.setOnClickListener(v -> showQrDialog("Solana", SOL_ADDR));
        binding.btnQrBtc.setOnClickListener(v -> showQrDialog("Bitcoin", BTC_ADDR));
        binding.btnQrDoge.setOnClickListener(v -> showQrDialog("Dogecoin", DOGE_ADDR));

        binding.btnPaypalConnect.setOnClickListener(v -> {
            startActivity(new android.content.Intent(this, PayPalActivity.class));
        });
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
