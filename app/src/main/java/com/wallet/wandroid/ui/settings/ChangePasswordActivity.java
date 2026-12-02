package com.wallet.wandroid.ui.settings;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.data.local.WalletDatabase;
import com.wallet.wandroid.data.remote.AuthRemoteDataSource;
import com.wallet.wandroid.databinding.ActivityChangePasswordBinding;
import com.wallet.wandroid.ui.auth.LoginActivity;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.concurrent.Executor;
import java.util.regex.Pattern;
import javax.inject.Inject;

@AndroidEntryPoint
public class ChangePasswordActivity extends AppCompatActivity {

    private ActivityChangePasswordBinding binding;

    @Inject
    AuthRemoteDataSource authRemoteDataSource;

    @Inject
    TokenManager tokenManager;

    @Inject
    WalletDatabase walletDatabase;

    @Inject
    Executor executor;

    private static final Pattern UPPER_CASE = Pattern.compile("[A-Z]");
    private static final Pattern LOWER_CASE = Pattern.compile("[a-z]");
    private static final Pattern DIGIT = Pattern.compile("[0-9]");
    private static final Pattern SPECIAL_CHAR = Pattern.compile("[^a-zA-Z0-9]");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChangePasswordBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnSubmitChangePassword.setOnClickListener(v -> attemptChangePassword());
    }

    private void attemptChangePassword() {
        String currentPassword = binding.etCurrentPassword.getText() != null
                ? binding.etCurrentPassword.getText().toString() : "";
        String newPassword = binding.etNewPassword.getText() != null
                ? binding.etNewPassword.getText().toString() : "";
        String confirmPassword = binding.etConfirmPassword.getText() != null
                ? binding.etConfirmPassword.getText().toString() : "";

        binding.tilCurrentPassword.setError(null);
        binding.tilNewPassword.setError(null);
        binding.tilConfirmPassword.setError(null);

        if (TextUtils.isEmpty(currentPassword)) {
            binding.tilCurrentPassword.setError("Ingresa tu contraseña actual");
            return;
        }

        if (TextUtils.isEmpty(newPassword) || newPassword.length() < 8) {
            binding.tilNewPassword.setError("La nueva contraseña debe tener al menos 8 caracteres");
            return;
        }

        if (!UPPER_CASE.matcher(newPassword).find()) {
            binding.tilNewPassword.setError("Debe incluir al menos una letra mayúscula");
            return;
        }

        if (!LOWER_CASE.matcher(newPassword).find()) {
            binding.tilNewPassword.setError("Debe incluir al menos una letra minúscula");
            return;
        }

        if (!DIGIT.matcher(newPassword).find()) {
            binding.tilNewPassword.setError("Debe incluir al menos un número");
            return;
        }

        if (!SPECIAL_CHAR.matcher(newPassword).find()) {
            binding.tilNewPassword.setError("Debe incluir al menos un símbolo especial");
            return;
        }

        if (newPassword.equals(currentPassword)) {
            binding.tilNewPassword.setError("La nueva contraseña no puede ser igual a la actual");
            return;
        }

        if (!newPassword.equals(confirmPassword)) {
            binding.tilConfirmPassword.setError("Las contraseñas no coinciden");
            return;
        }

        binding.progressBar.setVisibility(View.VISIBLE);
        binding.btnSubmitChangePassword.setEnabled(false);

        authRemoteDataSource.changePassword(currentPassword, newPassword).observe(this, resource -> {
            if (resource == null) return;

            if (resource.status == Resource.Status.SUCCESS) {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(this, "Contraseña actualizada exitosamente. Inicia sesión de nuevo.", Toast.LENGTH_LONG).show();

                // Clear session and local Room cache since all server sessions and tokens were revoked
                tokenManager.clearSession();
                executor.execute(walletDatabase::clearAllTables);

                Intent intent = new Intent(this, LoginActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(intent);
                finish();
            } else if (resource.status == Resource.Status.ERROR) {
                binding.progressBar.setVisibility(View.GONE);
                binding.btnSubmitChangePassword.setEnabled(true);
                String msg = !TextUtils.isEmpty(resource.message) ? resource.message : "Error al cambiar contraseña";
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            }
        });
    }
}
