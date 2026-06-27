package com.wallet.wandroid.ui.settings;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import android.widget.GridLayout;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.ActivityPasscodeBinding;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class PasscodeActivity extends AppCompatActivity {
    private ActivityPasscodeBinding binding;
    private final StringBuilder pinBuilder = new StringBuilder();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPasscodeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());
        setupKeyboard();
    }

    private void setupKeyboard() {
        GridLayout grid = binding.keyboardGrid;
        int count = grid.getChildCount();
        for (int i = 0; i < count; i++) {
            View view = grid.getChildAt(i);
            view.setOnClickListener(v -> {
                if (view instanceof TextView) {
                    String value = ((TextView) view).getText().toString();
                    if (pinBuilder.length() < 6) {
                        pinBuilder.append(value);
                        updateDots();
                        if (pinBuilder.length() == 6) {
                            Toast.makeText(this, "Passcode updated successfully!", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    }
                } else if (view instanceof android.widget.FrameLayout) {
                    if (pinBuilder.length() > 0) {
                        pinBuilder.deleteCharAt(pinBuilder.length() - 1);
                        updateDots();
                    }
                }
            });
        }
    }

    private void updateDots() {
        int length = pinBuilder.length();
        int childCount = binding.pinDotsContainer.getChildCount();
        for (int i = 0; i < childCount; i++) {
            ImageView img = (ImageView) binding.pinDotsContainer.getChildAt(i);
            if (i < length) {
                img.setImageResource(R.drawable.ic_onboarding_active_indicator);
            } else {
                img.setImageResource(R.drawable.ic_onboarding_inactive_indicator);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
