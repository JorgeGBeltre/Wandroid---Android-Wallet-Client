package com.wallet.wandroid.ui.settings;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.wallet.wandroid.BuildConfig;
import com.wallet.wandroid.databinding.ActivityDeveloperSettingsBinding;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class DeveloperSettingsActivity extends AppCompatActivity {
    private ActivityDeveloperSettingsBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!BuildConfig.DEBUG) {
            finish();
            return;
        }
        binding = ActivityDeveloperSettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());

        binding.rgNetwork.setOnCheckedChangeListener((group, checkedId) -> {
            Toast.makeText(this, "La red activa se configura en el servidor (.env)", Toast.LENGTH_SHORT).show();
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
