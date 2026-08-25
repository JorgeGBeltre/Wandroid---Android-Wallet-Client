package com.wallet.wandroid.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.GoogleAuthProvider;
import com.wallet.wandroid.R;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.databinding.ActivityLoginBinding;
import com.wallet.wandroid.presentation.viewmodel.LoginViewModel;
import com.wallet.wandroid.ui.main.MainActivity;
import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class LoginActivity extends AppCompatActivity {
    private static final String TAG = "LoginActivity";
    private static final int RC_SIGN_IN = 9001;

    private ActivityLoginBinding binding;
    private FirebaseAuth mAuth;
    private GoogleSignInClient mGoogleSignInClient;
    private LoginViewModel viewModel;

    // Tracks which flow produced the current loginState value, so a SUCCESS-but-no-session
    // result can be routed correctly: password login → 2FA code dialog; Google sign-in →
    // ConfirmEmailActivity (first-time email OTP). Only one flow runs at a time per submission.
    private boolean pendingPasswordLogin = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        viewModel = new ViewModelProvider(this).get(LoginViewModel.class);

        // Configure Google Sign-In
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.web_client_id))
                .requestEmail()
                .build();
        mGoogleSignInClient = GoogleSignIn.getClient(this, gso);

        // Email/Password login
        binding.btnLogin.setOnClickListener(v -> performEmailLogin());

        // Google Sign-In button
        binding.btnGoogleSignIn.setOnClickListener(v -> {
            Intent signInIntent = mGoogleSignInClient.getSignInIntent();
            startActivityForResult(signInIntent, RC_SIGN_IN);
        });

        // Navigate to register
        binding.tvRegister.setOnClickListener(v ->
            startActivity(new Intent(this, RegisterActivity.class))
        );

        // Navigate to forgot password
        binding.tvForgotPassword.setOnClickListener(v -> 
            startActivity(new Intent(this, ForgotPasswordActivity.class))
        );

        // Navigate to phone auth
        binding.btnPhoneSignIn.setOnClickListener(v -> 
            startActivity(new Intent(this, PhoneAuthActivity.class))
        );

        // Observe login state
        viewModel.getLoginState().observe(this, resource -> {
            if (resource != null) {
                switch (resource.status) {
                    case LOADING:
                        setLoading(true);
                        break;
                    case SUCCESS:
                        setLoading(false);
                        if (viewModel.isLoggedIn()) {
                            // Email login, a password+2FA login just verified, or an already-verified
                            // Google account: session saved → enter.
                            Toast.makeText(this, "¡Bienvenido!", Toast.LENGTH_SHORT).show();
                            startActivity(new Intent(this, MainActivity.class));
                            finish();
                        } else if (pendingPasswordLogin && resource.data != null && resource.data.isRequiresTwoFactor()) {
                            // Password login succeeded but no session was created: the account has
                            // 2FA enabled (requiresTwoFactor == true). Collect the TOTP code.
                            showTwoFactorCodeDialog();
                        } else {
                            // Onboarding verification pending (Email, Phone, or Google pending user)
                            String nextStep = resource.data != null ? resource.data.getNextStep() : "";
                            String emailParam = resource.data != null ? resource.data.getEmail() : "";
                            String sessionTokenParam = (resource.data != null && resource.data.getSignupSessionToken() != null) ? resource.data.getSignupSessionToken() : "";

                            if ("PhoneVerification".equalsIgnoreCase(nextStep)) {
                                Intent phoneIntent = new Intent(this, PhoneAuthActivity.class);
                                phoneIntent.putExtra("email", emailParam);
                                phoneIntent.putExtra("sessionToken", sessionTokenParam);
                                startActivity(phoneIntent);
                            } else {
                                Intent confirm = new Intent(this, ConfirmEmailActivity.class);
                                confirm.putExtra("email", emailParam);
                                confirm.putExtra("sessionToken", sessionTokenParam);
                                startActivity(confirm);
                            }
                            finish();
                        }
                        break;
                    case ERROR:
                        setLoading(false);
                        Toast.makeText(this, resource.message, Toast.LENGTH_LONG).show();
                        break;
                }
            }
        });
    }

    private void performEmailLogin() {
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please enter email and password", Toast.LENGTH_SHORT).show();
            return;
        }

        pendingPasswordLogin = true;
        viewModel.login(email, password);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                GoogleSignInAccount account = task.getResult(ApiException.class);
                firebaseAuthWithGoogle(account.getIdToken());
            } catch (ApiException e) {
                Log.w(TAG, "Google sign in failed", e);
                Toast.makeText(this, "Google sign-in failed: " + e.getStatusCode(), Toast.LENGTH_LONG).show();
            }
        }
    }

    private void firebaseAuthWithGoogle(String idToken) {
        setLoading(true);
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        // Send the GOOGLE OAuth ID token (the one Google Sign-In returned, i.e. the
                        // `idToken` argument = account.getIdToken()) to our backend at
                        // POST /api/v1/auth/google, which validates it with GoogleJsonWebSignature.
                        // NOT the Firebase ID token (mAuth.getCurrentUser().getIdToken()) — the backend
                        // validates Google OAuth tokens, not Firebase securetoken JWTs.
                        pendingPasswordLogin = false;
                        viewModel.googleLogin(idToken);
                    } else {
                        setLoading(false);
                        Log.w(TAG, "signInWithCredential:failure", task.getException());
                        Toast.makeText(this, "Firebase Auth failed.", Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void setLoading(boolean loading) {
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnLogin.setEnabled(!loading);
        binding.btnGoogleSignIn.setEnabled(!loading);
    }

    /**
     * The account has 2FA enabled: the password was already validated by the backend
     * (requiresTwoFactor == true, no tokens issued). Collect the 6-digit TOTP code and
     * complete the login via POST /api/v1/auth/login/verify-2fa.
     */
    private void showTwoFactorCodeDialog() {
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setHint(getString(R.string.two_factor_auth_code_hint));
        int padding = (int) (24 * getResources().getDisplayMetrics().density);
        input.setPadding(padding, padding / 2, padding, padding / 2);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.login_2fa_dialog_title)
                .setMessage(R.string.login_2fa_dialog_message)
                .setView(input)
                .setCancelable(false)
                .setPositiveButton(R.string.login_2fa_dialog_confirm, null)
                .setNegativeButton(android.R.string.cancel, (d, which) -> {
                    pendingPasswordLogin = false;
                    d.dismiss();
                })
                .create();

        // Override the positive button so an invalid/empty code doesn't dismiss the dialog.
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String code = input.getText().toString().trim();
            if (code.isEmpty()) {
                input.setError(getString(R.string.two_factor_auth_enter_code));
                return;
            }
            String email = binding.etEmail.getText().toString().trim();
            String password = binding.etPassword.getText().toString().trim();
            dialog.dismiss();
            viewModel.verifyLogin2fa(email, password, code);
        }));

        dialog.show();
    }
}
