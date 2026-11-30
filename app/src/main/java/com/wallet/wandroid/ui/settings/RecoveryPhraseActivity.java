package com.wallet.wandroid.ui.settings;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.ActivityRecoveryPhraseBinding;
import com.wallet.wandroid.network.MnemonicResponse;
import com.wallet.wandroid.presentation.viewmodel.RecoveryPhraseViewModel;
import com.wallet.wandroid.util.BiometricAuthManager;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class RecoveryPhraseActivity extends AppCompatActivity {
    private ActivityRecoveryPhraseBinding binding;
    private RecoveryPhraseViewModel viewModel;
    private GoogleSignInClient googleSignInClient;
    private ActivityResultLauncher<Intent> googleVerifyLauncher;

    private TextView[] wordViews;
    private String revealedPhrase;

    private AlertDialog verifyDialog;
    private EditText etPassword;
    private EditText etCode;
    private TextView tvCodeStatus;
    private String googleFactorToken;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Prevent screenshots, screen recording, and task-switcher snapshots of the
        // seed phrase
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        super.onCreate(savedInstanceState);
        binding = ActivityRecoveryPhraseBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(RecoveryPhraseViewModel.class);

        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.web_client_id))
                .requestEmail()
                .build();
        googleSignInClient = GoogleSignIn.getClient(this, gso);

        googleVerifyLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(result.getData());
                        try {
                            GoogleSignInAccount account = task.getResult(ApiException.class);
                            googleFactorToken = account.getIdToken();
                            if (etPassword != null) {
                                etPassword.setText("");
                                etPassword.setHint("Cuenta Google verificada ✓");
                                etPassword.setEnabled(false);
                            }
                            Toast.makeText(this,
                                    "Identidad de Google verificada. Ingresa el código enviado a tu correo.",
                                    Toast.LENGTH_SHORT).show();
                        } catch (ApiException e) {
                            Toast.makeText(this, "No se pudo verificar con Google (" + e.getStatusCode() + ")",
                                    Toast.LENGTH_SHORT).show();
                        }
                    }
                });

        wordViews = new TextView[] {
                binding.word1, binding.word2, binding.word3, binding.word4,
                binding.word5, binding.word6, binding.word7, binding.word8,
                binding.word9, binding.word10, binding.word11, binding.word12
        };

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnReveal.setOnClickListener(v -> startRevealFlow());

        binding.btnCopyPhrase.setOnClickListener(v -> {
            if (revealedPhrase == null) {
                return;
            }
            new AlertDialog.Builder(this)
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
            if (resource == null)
                return;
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
            if (resource == null)
                return;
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

    private void startRevealFlow() {
        if (!BiometricAuthManager.canAuthenticate(this)) {
            // Device has no biometric sensor or enrolled biometric: proceed directly to the
            // mandatory two-factor server check (Account Password / Google + single-use
            // Email OTP).
            showVerifyDialog();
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
                                message != null ? message
                                        : getString(R.string.recovery_phrase_biometric_unavailable_generic),
                                Toast.LENGTH_LONG).show();
                    }

                    @Override
                    public void onCancelled() {
                    }
                });
    }

    private void showVerifyDialog() {
        googleFactorToken = null;

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);

        etPassword = new EditText(this);
        etPassword.setHint(R.string.recovery_phrase_hint_password);
        etPassword.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        container.addView(etPassword);

        Button btnGoogleFactor = new Button(this);
        btnGoogleFactor.setText("O verificar con cuenta de Google");
        btnGoogleFactor.setAllCaps(false);
        LinearLayout.LayoutParams googleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        googleParams.topMargin = pad / 4;
        btnGoogleFactor.setOnClickListener(v -> googleVerifyLauncher.launch(googleSignInClient.getSignInIntent()));
        container.addView(btnGoogleFactor, googleParams);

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
            verifyDialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> viewModel.requestOtp());
            verifyDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String rawPassword = etPassword.getText() != null ? etPassword.getText().toString() : "";
                String trimmedInput = rawPassword.trim();
                String normalizedPassword = ("EXPORTAR".equalsIgnoreCase(trimmedInput) || "EXPORT".equalsIgnoreCase(trimmedInput))
                        ? trimmedInput
                        : rawPassword;
                String secret = !normalizedPassword.isEmpty() ? normalizedPassword : (googleFactorToken != null ? googleFactorToken : "");
                String code = etCode.getText() != null ? etCode.getText().toString().trim() : "";
                viewModel.exportMnemonic(secret, code);
            });
        });

        verifyDialog.show();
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
        return message != null && !message.trim().isEmpty() ? message
                : getString(R.string.recovery_phrase_generic_error);
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Scrub any revealed mnemonic from memory & UI as soon as the screen leaves the
        // foreground.
        if (revealedPhrase != null) {
            revealedPhrase = null;
            if (wordViews != null) {
                for (TextView wordView : wordViews) {
                    if (wordView != null) {
                        wordView.setText("••••");
                    }
                }
            }
            if (binding != null) {
                binding.btnCopyPhrase.setVisibility(View.GONE);
                binding.btnReveal.setVisibility(View.VISIBLE);
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
