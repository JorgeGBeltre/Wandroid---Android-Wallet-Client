package com.wallet.wandroid.ui.settings;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.ActivityRecoveryPhraseBinding;
import com.wallet.wandroid.network.MnemonicResponse;
import com.wallet.wandroid.presentation.viewmodel.RecoveryPhraseViewModel;
import com.wallet.wandroid.util.BiometricAuthManager;
import dagger.hilt.android.AndroidEntryPoint;

/**
 * Shows the user's REAL wallet recovery phrase. The phrase is never fabricated or cached —
 * it stays hidden until: (1) a successful biometric/device-credential check, then (2) a
 * successful backend export that requires both the account password and an emailed one-time
 * code. Only on a successful export response are the 12 cells populated and the copy button
 * enabled.
 */
@AndroidEntryPoint
public class RecoveryPhraseActivity extends AppCompatActivity {
    private ActivityRecoveryPhraseBinding binding;
    private RecoveryPhraseViewModel viewModel;

    private TextView[] wordViews;
    private String revealedPhrase;

    // Views of the currently-shown verification dialog (password + code), kept so the
    // "send code" button can update its own state without rebuilding the dialog.
    private AlertDialog verifyDialog;
    private EditText etPassword;
    private EditText etCode;
    private TextView tvCodeStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRecoveryPhraseBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(RecoveryPhraseViewModel.class);

        wordViews = new TextView[]{
                binding.word1, binding.word2, binding.word3, binding.word4,
                binding.word5, binding.word6, binding.word7, binding.word8,
                binding.word9, binding.word10, binding.word11, binding.word12
        };

        binding.btnBack.setOnClickListener(v -> finish());

        binding.btnReveal.setOnClickListener(v -> startRevealFlow());

        binding.btnCopyPhrase.setOnClickListener(v -> {
            if (revealedPhrase == null) {
                return; // Safety net: never copy anything before a real export succeeded.
            }
            new androidx.appcompat.app.AlertDialog.Builder(this)
                    .setTitle(R.string.recovery_phrase_copy_warning_title)
                    .setMessage(R.string.recovery_phrase_copy_warning_msg)
                    .setPositiveButton(R.string.recovery_phrase_copy_action, (dialog, which) -> {
                        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                        ClipData clip = ClipData.newPlainText("Recovery Phrase", revealedPhrase);
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                            android.os.PersistableBundle extras = new android.os.PersistableBundle();
                            extras.putBoolean(android.content.ClipDescription.EXTRA_IS_SENSITIVE, true);
                            clip.getDescription().setExtras(extras);
                        }
                        if (clipboard != null) {
                            clipboard.setPrimaryClip(clip);
                            Toast.makeText(this, R.string.recovery_phrase_copied_toast, Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton(R.string.recovery_phrase_cancel, null)
                    .show();
        });

        observeViewModel();
    }

    private void observeViewModel() {
        viewModel.getOtpState().observe(this, resource -> {
            if (resource == null) return;
            switch (resource.status) {
                case SUCCESS:
                    if (tvCodeStatus != null) {
                        tvCodeStatus.setText(R.string.recovery_phrase_code_sent);
                        tvCodeStatus.setVisibility(View.VISIBLE);
                    }
                    break;
                case ERROR:
                    Toast.makeText(this, errorOrGeneric(resource.message), Toast.LENGTH_LONG).show();
                    break;
                default:
                    break;
            }
        });

        viewModel.getExportState().observe(this, resource -> {
            if (resource == null) return;
            switch (resource.status) {
                case SUCCESS:
                    onExportSuccess(resource.data);
                    break;
                case ERROR:
                    Toast.makeText(this, errorOrGeneric(resource.message), Toast.LENGTH_LONG).show();
                    break;
                default:
                    break;
            }
        });
    }

    /** Step 1: gate the whole flow behind biometric/device-credential authentication. */
    private void startRevealFlow() {
        if (!BiometricAuthManager.canAuthenticate(this)) {
            Toast.makeText(this, BiometricAuthManager.unavailableReason(this), Toast.LENGTH_LONG).show();
            return;
        }

        BiometricAuthManager.authenticate(
                this,
                getString(R.string.recovery_phrase_biometric_title),
                getString(R.string.recovery_phrase_biometric_subtitle),
                getString(R.string.recovery_phrase_biometric_cancel),
                new BiometricAuthManager.AuthCallback() {
                    @Override
                    public void onSuccess() {
                        showVerifyDialog();
                    }

                    @Override
                    public void onError(String message) {
                        Toast.makeText(RecoveryPhraseActivity.this,
                                message != null ? message : getString(R.string.recovery_phrase_biometric_unavailable_generic),
                                Toast.LENGTH_LONG).show();
                    }

                    @Override
                    public void onCancelled() {
                        // No-op: user chose not to proceed.
                    }
                });
    }

    /** Step 2: collect the account password + emailed OTP code, with a button to (re)send the code. */
    private void showVerifyDialog() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);

        etPassword = new EditText(this);
        etPassword.setHint(R.string.recovery_phrase_hint_password);
        etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        container.addView(etPassword);

        etCode = new EditText(this);
        etCode.setHint(R.string.recovery_phrase_hint_code);
        etCode.setInputType(InputType.TYPE_CLASS_NUMBER);
        LinearLayout.LayoutParams codeParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        codeParams.topMargin = pad / 2;
        container.addView(etCode, codeParams);

        tvCodeStatus = new TextView(this);
        tvCodeStatus.setVisibility(View.GONE);
        tvCodeStatus.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.textSecondary));
        LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        statusParams.topMargin = pad / 4;
        container.addView(tvCodeStatus, statusParams);

        verifyDialog = new AlertDialog.Builder(this)
                .setTitle(R.string.recovery_phrase_dialog_title)
                .setMessage(R.string.recovery_phrase_dialog_message)
                .setView(container)
                .setNeutralButton(R.string.recovery_phrase_send_code, null)
                .setPositiveButton(R.string.recovery_phrase_reveal_action, null)
                .setNegativeButton(R.string.recovery_phrase_cancel, (dialog, which) -> dialog.dismiss())
                .create();

        verifyDialog.setOnShowListener(dialogInterface -> {
            // Overriding the click listeners after show() keeps the dialog open on validation errors.
            verifyDialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> viewModel.requestOtp());
            verifyDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String password = etPassword.getText() != null ? etPassword.getText().toString() : "";
                String code = etCode.getText() != null ? etCode.getText().toString() : "";
                viewModel.exportMnemonic(password, code);
            });
        });

        verifyDialog.show();

        // Kick off the OTP email immediately so the user usually just has to check their inbox.
        viewModel.requestOtp();
    }

    private void onExportSuccess(MnemonicResponse data) {
        if (data == null || data.mnemonic == null || data.mnemonic.trim().isEmpty()) {
            Toast.makeText(this, R.string.recovery_phrase_generic_error, Toast.LENGTH_LONG).show();
            return;
        }

        String[] words = data.mnemonic.trim().split("\\s+");
        if (words.length != wordViews.length) {
            Toast.makeText(this, R.string.recovery_phrase_generic_error, Toast.LENGTH_LONG).show();
            return;
        }

        revealedPhrase = data.mnemonic.trim();
        for (int i = 0; i < wordViews.length; i++) {
            wordViews[i].setText(words[i]);
        }

        binding.btnReveal.setVisibility(View.GONE);
        binding.btnCopyPhrase.setVisibility(View.VISIBLE);

        if (verifyDialog != null && verifyDialog.isShowing()) {
            verifyDialog.dismiss();
        }
        viewModel.clearExportState();
    }

    private String errorOrGeneric(String message) {
        return message != null && !message.trim().isEmpty() ? message : getString(R.string.recovery_phrase_generic_error);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
