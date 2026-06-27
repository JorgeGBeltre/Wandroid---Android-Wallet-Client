package com.wallet.wandroid.ui.walletconnect;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.wallet.wandroid.databinding.ActivityWalletConnectBinding;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class WalletConnectActivity extends AppCompatActivity {
    private ActivityWalletConnectBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityWalletConnectBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnClose.setOnClickListener(v -> finish());

        binding.btnHowItWorks.setOnClickListener(v -> 
            Toast.makeText(this, "WalletConnect establishes secure connections between your wallet and decentralized apps.", Toast.LENGTH_LONG).show()
        );

        binding.btnPasteAddress.setOnClickListener(v -> {
            Toast.makeText(this, "Address pasted successfully! (Mock)", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
