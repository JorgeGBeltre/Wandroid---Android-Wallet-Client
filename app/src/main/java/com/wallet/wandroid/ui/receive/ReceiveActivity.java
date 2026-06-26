package com.wallet.wandroid.ui.receive;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.button.MaterialButton;
import com.wallet.wandroid.R;
import com.wallet.wandroid.presentation.viewmodel.ReceiveViewModel;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class ReceiveActivity extends AppCompatActivity {

    private ReceiveViewModel viewModel;
    private ImageView imgQr;
    private TextView txtCountdown;
    private String currentRetToken = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_receive);

        // Bind views
        ImageView btnBack = findViewById(R.id.btnBack);
        MaterialButton btnCopyAddress = findViewById(R.id.btnCopyAddress);
        View btnShareQr = findViewById(R.id.btnShareQr);
        View btnSaveQr = findViewById(R.id.btnSaveQr);
        imgQr = findViewById(R.id.imgQr);
        txtCountdown = findViewById(R.id.txtCountdown);

        // Initialize ViewModel
        viewModel = new ViewModelProvider(this).get(ReceiveViewModel.class);

        // Set up observers
        viewModel.getQrCodeBitmap().observe(this, bitmap -> {
            if (bitmap != null && imgQr != null) {
                imgQr.setImageBitmap(bitmap);
            }
        });

        viewModel.getCountdownText().observe(this, text -> {
            if (text != null && txtCountdown != null) {
                txtCountdown.setText(text);
            }
        });

        viewModel.getRetToken().observe(this, token -> {
            if (token != null) {
                currentRetToken = token;
            }
        });

        // Click listeners
        btnBack.setOnClickListener(v -> finish());

        btnCopyAddress.setOnClickListener(v -> {
            if (!currentRetToken.isEmpty()) {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData clip = ClipData.newPlainText("Safetix Token", currentRetToken);
                if (clipboard != null) {
                    clipboard.setPrimaryClip(clip);
                    Toast.makeText(this, "Token copiado al portapapeles", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "Token no generado aún", Toast.LENGTH_SHORT).show();
            }
        });

        if (btnShareQr != null) {
            btnShareQr.setOnClickListener(v -> {
                if (!currentRetToken.isEmpty()) {
                    String shareText = "safetix://receive?ret=" + currentRetToken;
                    Intent sendIntent = new Intent();
                    sendIntent.setAction(Intent.ACTION_SEND);
                    sendIntent.putExtra(Intent.EXTRA_TEXT, shareText);
                    sendIntent.setType("text/plain");
                    Intent shareIntent = Intent.createChooser(sendIntent, "Compartir enlace de pago");
                    startActivity(shareIntent);
                } else {
                    Toast.makeText(this, "Nada que compartir aún", Toast.LENGTH_SHORT).show();
                }
            });
        }

        if (btnSaveQr != null) {
            btnSaveQr.setOnClickListener(v -> 
                Toast.makeText(this, "Código QR guardado en la galería (Simulado)", Toast.LENGTH_SHORT).show()
            );
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        viewModel.startTokenRotation();
    }

    @Override
    protected void onPause() {
        super.onPause();
        viewModel.stopTokenRotation();
    }
}
