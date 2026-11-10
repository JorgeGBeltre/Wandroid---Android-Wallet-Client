package com.wallet.wandroid.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.wallet.wandroid.databinding.ActivityRegisterBinding;
import com.wallet.wandroid.domain.model.User;
import com.wallet.wandroid.presentation.viewmodel.RegisterViewModel;
import com.wallet.wandroid.ui.main.MainActivity;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.AndroidEntryPoint;
import java.util.regex.Pattern;
import javax.inject.Inject;

@AndroidEntryPoint
public class RegisterActivity extends AppCompatActivity {
    private static final Pattern UPPER_CASE = Pattern.compile("[A-Z]");
    private static final Pattern LOWER_CASE = Pattern.compile("[a-z]");
    private static final Pattern DIGIT = Pattern.compile("[0-9]");
    private static final Pattern SPECIAL_CHAR = Pattern.compile("[^a-zA-Z0-9]");

    private ActivityRegisterBinding binding;
    private RegisterViewModel viewModel;

    @Inject
    TokenManager tokenManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        viewModel = new ViewModelProvider(this).get(RegisterViewModel.class);

        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnRegister.setOnClickListener(v -> performRegister());
        binding.tvLogin.setOnClickListener(v -> finish());

        viewModel.getRegisterState().observe(this, resource -> {
            if (resource != null) {
                switch (resource.status) {
                    case LOADING:
                        binding.progressBar.setVisibility(View.VISIBLE);
                        binding.btnRegister.setEnabled(false);
                        break;
                    case SUCCESS:
                        binding.progressBar.setVisibility(View.GONE);
                        binding.btnRegister.setEnabled(true);
                        User user = resource.data;
                        if (user != null && user.isOnboardingRequired()) {
                            Toast.makeText(this, "Registro exitoso. Por favor verifica tu correo.", Toast.LENGTH_SHORT).show();
                            String registeredEmail = binding.etEmail.getText().toString().trim();
                            Intent intent = new Intent(this, ConfirmEmailActivity.class);
                            intent.putExtra("email", registeredEmail);
                            if (user.getSignupSessionToken() != null) {
                                intent.putExtra("sessionToken", user.getSignupSessionToken());
                            }
                            startActivity(intent);
                        } else if (tokenManager.isLoggedIn()) {
                            Toast.makeText(this, "¡Cuenta creada con éxito!", Toast.LENGTH_SHORT).show();
                            Intent intent = new Intent(this, MainActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                        } else {
                            Toast.makeText(this, "Cuenta registrada. Inicia sesión.", Toast.LENGTH_SHORT).show();
                        }
                        finish();
                        break;
                    case ERROR:
                        binding.progressBar.setVisibility(View.GONE);
                        binding.btnRegister.setEnabled(true);
                        Toast.makeText(this, resource.message, Toast.LENGTH_LONG).show();
                        break;
                }
            }
        });
    }

    private void performRegister() {
        String fullName = binding.etFullName.getText() != null
                ? binding.etFullName.getText().toString().trim() : "";
        String email = binding.etEmail.getText() != null
                ? binding.etEmail.getText().toString().trim() : "";
        String password = binding.etPassword.getText() != null
                ? binding.etPassword.getText().toString() : "";

        binding.tilFullName.setError(null);
        binding.tilEmail.setError(null);
        binding.tilPassword.setError(null);

        if (fullName.isEmpty()) {
            binding.tilFullName.setError("Ingresa tu nombre completo");
            return;
        }
        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.setError("Ingresa un correo electrónico válido");
            return;
        }
        if (password.length() < 8) {
            binding.tilPassword.setError("La contraseña debe tener al menos 8 caracteres");
            return;
        }
        if (!UPPER_CASE.matcher(password).find()
                || !LOWER_CASE.matcher(password).find()
                || !DIGIT.matcher(password).find()
                || !SPECIAL_CHAR.matcher(password).find()) {
            binding.tilPassword.setError("Incluye mayúscula, minúscula, número y símbolo especial");
            return;
        }

        viewModel.register(email, password, fullName);
    }
}
