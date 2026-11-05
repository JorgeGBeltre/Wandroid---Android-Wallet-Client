package com.wallet.wandroid.ui.auth;

import android.content.Intent;
import android.os.Bundle;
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
import javax.inject.Inject;

@AndroidEntryPoint
public class RegisterActivity extends AppCompatActivity {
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
        String fullName = binding.etFullName.getText().toString().trim();
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();

        if (fullName.isEmpty() || email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Por favor completa todos los campos", Toast.LENGTH_SHORT).show();
            return;
        }

        viewModel.register(email, password, fullName);
    }
}
