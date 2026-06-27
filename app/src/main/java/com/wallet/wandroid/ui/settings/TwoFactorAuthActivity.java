package com.wallet.wandroid.ui.settings;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.wallet.wandroid.databinding.ActivityTwoFactorAuthBinding;
import com.wallet.wandroid.util.QrGenerator;
import dagger.hilt.android.AndroidEntryPoint;
import javax.inject.Inject;

@AndroidEntryPoint
public class TwoFactorAuthActivity extends AppCompatActivity {
    private ActivityTwoFactorAuthBinding binding;

    @Inject
    QrGenerator qrGenerator;

    private static final String KEY = "JBSWY3DPEHPK3PXP";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityTwoFactorAuthBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());

        // Generate QR code for simulated 2FA linking (otpauth protocol)
        String otpauth = "otpauth://totp/Safetix:user@example.com?secret=" + KEY + "&issuer=Safetix";
        Bitmap qrBitmap = qrGenerator.generateQrCode(otpauth, 300);
        binding.iv2faQr.setImageBitmap(qrBitmap);

        binding.btnCopySecret.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("2FA Secret Key", KEY);
            if (clipboard != null) {
                clipboard.setPrimaryClip(clip);
                Toast.makeText(this, "Secret Key copied", Toast.LENGTH_SHORT).show();
            }
        });

        binding.switch2fa.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                Toast.makeText(this, "Two-Factor Authentication enabled!", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Two-Factor Authentication disabled!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
