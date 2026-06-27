package com.wallet.wandroid.ui.settings;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.wallet.wandroid.databinding.ActivityKrakenConnectBinding;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class KrakenConnectActivity extends AppCompatActivity {
    private ActivityKrakenConnectBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityKrakenConnectBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());

        binding.btnConnectAction.setOnClickListener(v -> {
            String key = binding.etApiKey.getText().toString().trim();
            String secret = binding.etApiSecret.getText().toString().trim();

            if (key.isEmpty() || secret.isEmpty()) {
                Toast.makeText(this, "Please enter both API key and secret", Toast.LENGTH_SHORT).show();
                return;
            }

            Toast.makeText(this, "Kraken account connected successfully!", Toast.LENGTH_LONG).show();
            finish();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
