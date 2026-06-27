package com.wallet.wandroid.ui.settings;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.wallet.wandroid.databinding.ActivityDeveloperSettingsBinding;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class DeveloperSettingsActivity extends AppCompatActivity {
    private ActivityDeveloperSettingsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDeveloperSettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());

        binding.rgNetwork.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == binding.rbMainnet.getId()) {
                Toast.makeText(this, "Switched to Mainnet Node", Toast.LENGTH_SHORT).show();
                binding.etRpcUrl.setText("https://rpc.safetix.network");
            } else if (checkedId == binding.rbTestnet.getId()) {
                Toast.makeText(this, "Switched to Testnet Node", Toast.LENGTH_SHORT).show();
                binding.etRpcUrl.setText("https://rpc-testnet.safetix.network");
            }
        });

        binding.switchLogs.setOnCheckedChangeListener((buttonView, isChecked) -> {
            Toast.makeText(this, "System logs " + (isChecked ? "enabled" : "disabled"), Toast.LENGTH_SHORT).show();
        });

        binding.switchAnalytics.setOnCheckedChangeListener((buttonView, isChecked) -> {
            Toast.makeText(this, "Analytics " + (isChecked ? "enabled" : "disabled"), Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
