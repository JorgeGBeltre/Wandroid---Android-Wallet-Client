package com.wallet.wandroid.ui.receive;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.wallet.wandroid.R;
import com.google.android.material.button.MaterialButton;
import android.widget.ImageView;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.Context;

public class ReceiveActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_receive);

        ImageView btnBack = findViewById(R.id.btnBack);
        MaterialButton btnCopyAddress = findViewById(R.id.btnCopyAddress);
        View btnShareQr = findViewById(R.id.btnShareQr);
        View btnSaveQr = findViewById(R.id.btnSaveQr);

        btnBack.setOnClickListener(v -> finish());

        btnCopyAddress.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("Dirección", "0xDemoAddress1234567890ABCDEF");
            if (clipboard != null) {
                clipboard.setPrimaryClip(clip);
                Toast.makeText(this, "Dirección copiada", Toast.LENGTH_SHORT).show();
            }
        });

        if (btnShareQr != null) {
            btnShareQr.setOnClickListener(v -> 
                Toast.makeText(this, "Compartiendo código QR...", Toast.LENGTH_SHORT).show()
            );
        }

        if (btnSaveQr != null) {
            btnSaveQr.setOnClickListener(v -> 
                Toast.makeText(this, "Código QR guardado en la galería", Toast.LENGTH_SHORT).show()
            );
        }
    }
}
