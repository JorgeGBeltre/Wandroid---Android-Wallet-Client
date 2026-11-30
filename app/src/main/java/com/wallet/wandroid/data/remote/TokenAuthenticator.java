package com.wallet.wandroid.data.remote;

import android.content.Context;
import android.content.Intent;
import com.wallet.wandroid.BuildConfig;
import com.wallet.wandroid.data.local.WalletDatabase;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.AuthResponse;
import com.wallet.wandroid.network.ApiResponse;
import com.wallet.wandroid.network.RefreshRequest;
import com.wallet.wandroid.util.TokenManager;
import java.io.IOException;
import java.util.concurrent.Executor;
import javax.inject.Inject;
import javax.inject.Singleton;
import okhttp3.Authenticator;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.Route;
import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

@Singleton
public class TokenAuthenticator implements Authenticator {
    private final TokenManager tokenManager;
    private final Context context;
    private final WalletDatabase walletDatabase;
    private final Executor executor;

    @Inject
    public TokenAuthenticator(TokenManager tokenManager, Context context, WalletDatabase walletDatabase, Executor executor) {
        this.tokenManager = tokenManager;
        this.context = context;
        this.walletDatabase = walletDatabase;
        this.executor = executor;
    }

    @Override
    public Request authenticate(Route route, Response response) throws IOException {
        if (responseCount(response) >= 3) {
            return null;
        }
        if (AuthInterceptor.isPublicAuthPath(response.request().url().encodedPath())) {
            return null;
        }

        String expiredToken = tokenManager.getToken();
        String refreshToken = tokenManager.getRefreshToken();
        
        if (expiredToken == null || refreshToken == null || tokenManager.isDemoMode()) {
            return null;
        }

        synchronized (this) {
            String currentToken = tokenManager.getToken();
            if (currentToken != null && !currentToken.equals(expiredToken)) {
                return response.request().newBuilder()
                        .header("Authorization", "Bearer " + currentToken)
                        .build();
            }

            String baseUrl = BuildConfig.BASE_URL;

            String refreshedToken = refreshAccessToken(baseUrl, expiredToken, refreshToken);
            if (refreshedToken != null) {
                return response.request().newBuilder()
                        .header("Authorization", "Bearer " + refreshedToken)
                        .build();
            } else {
                tokenManager.clearSession();
                executor.execute(walletDatabase::clearAllTables);
                redirectToLogin();
                return null;
            }
        }
    }

    private int responseCount(Response response) {
        int result = 1;
        while ((response = response.priorResponse()) != null) {
            result++;
        }
        return result;
    }

    private String refreshAccessToken(String baseUrl, String expiredToken, String refreshToken) {
        OkHttpClient client = new OkHttpClient.Builder().build();
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        ApiService refreshService = retrofit.create(ApiService.class);

        RefreshRequest body = new RefreshRequest(expiredToken, refreshToken);

        Call<ApiResponse<AuthResponse>> call = refreshService.refreshToken(body);
        try {
            retrofit2.Response<ApiResponse<AuthResponse>> res = call.execute();
            if (res.isSuccessful() && res.body() != null && res.body().success) {
                AuthResponse newAuth = res.body().data;
                if (newAuth != null) {
                    tokenManager.saveSession(
                            newAuth.accessToken,
                            newAuth.refreshToken,
                            newAuth.userId != null ? newAuth.userId : tokenManager.getUserId(),
                            newAuth.email != null ? newAuth.email : tokenManager.getUserEmail(),
                            newAuth.fullName != null ? newAuth.fullName : tokenManager.getUserName(),
                            newAuth.kycStatus != null ? newAuth.kycStatus : tokenManager.getKycStatus()
                    );
                    return newAuth.accessToken;
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return null;
    }

    private void redirectToLogin() {
        Intent intent = new Intent(context, com.wallet.wandroid.ui.auth.LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        context.startActivity(intent);
    }
}
