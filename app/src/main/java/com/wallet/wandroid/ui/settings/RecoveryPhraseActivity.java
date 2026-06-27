package com.wallet.wandroid.ui.settings;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.wallet.wandroid.databinding.ActivityRecoveryPhraseBinding;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class RecoveryPhraseActivity extends AppCompatActivity {
    private ActivityRecoveryPhraseBinding binding;

    private static final String PHRASE = "glove carbon trust future segment dynamic velvet matrix active ocean glass winter";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRecoveryPhraseBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());

        binding.btnCopyPhrase.setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clip = ClipData.newPlainText("Recovery Phrase", PHRASE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(clip);
                Toast.makeText(this, "Recovery phrase copied to clipboard", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
