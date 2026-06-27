package com.wallet.wandroid.ui.swap;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.wallet.wandroid.databinding.ActivitySwapBinding;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class SwapActivity extends AppCompatActivity {
    private ActivitySwapBinding binding;
    private boolean isEthToTokens = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySwapBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());

        binding.btnInvert.setOnClickListener(v -> {
            isEthToTokens = !isEthToTokens;
            if (isEthToTokens) {
                binding.etAmountFrom.setHint("Enter amount ETH");
                binding.btnSelectFrom.setText("ETH");
                binding.btnSelectTo.setText("+ Select Asset");
                binding.tvBalanceFrom.setText("Balance 0 ETH");
            } else {
                binding.etAmountFrom.setHint("Enter amount USD");
                binding.btnSelectFrom.setText("USD");
                binding.btnSelectTo.setText("ETH");
                binding.tvBalanceFrom.setText("Balance $0.00");
            }
            binding.etAmountFrom.setText("");
            binding.tvAmountTo.setText("0");
            binding.tvAmountFromUsd.setText("$0.00");
        });

        binding.etAmountFrom.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() > 0) {
                    try {
                        double val = Double.parseDouble(s.toString());
                        if (isEthToTokens) {
                            binding.tvAmountFromUsd.setText(String.format("$%.2f", val * 3200));
                            binding.tvAmountTo.setText(String.format("%.4f POL", val * 3000));
                        } else {
                            binding.tvAmountFromUsd.setText(String.format("$%.2f", val));
                            binding.tvAmountTo.setText(String.format("%.6f ETH", val / 3200));
                        }
                    } catch (NumberFormatException e) {
                        binding.tvAmountFromUsd.setText("$0.00");
                        binding.tvAmountTo.setText("0");
                    }
                } else {
                    binding.tvAmountFromUsd.setText("$0.00");
                    binding.tvAmountTo.setText("0");
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        binding.btnSwapAction.setOnClickListener(v -> {
            String val = binding.etAmountFrom.getText().toString();
            if (val.isEmpty()) {
                Toast.makeText(this, "Please enter an amount to swap", Toast.LENGTH_SHORT).show();
                return;
            }
            Toast.makeText(this, "Swap completed successfully!", Toast.LENGTH_LONG).show();
            finish();
        });

        binding.btnSelectFrom.setOnClickListener(v -> 
            Toast.makeText(this, "Token selection in development", Toast.LENGTH_SHORT).show()
        );
        binding.btnSelectTo.setOnClickListener(v -> 
            Toast.makeText(this, "Token selection in development", Toast.LENGTH_SHORT).show()
        );
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
