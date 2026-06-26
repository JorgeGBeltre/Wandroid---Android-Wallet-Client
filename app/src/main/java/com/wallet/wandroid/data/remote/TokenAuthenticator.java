package com.wallet.wandroid.data.remote;

import android.content.Context;
import android.content.Intent;
import com.wallet.wandroid.network.ApiService;
import com.wallet.wandroid.network.AuthResponse;
import com.wallet.wandroid.util.TokenManager;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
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

    @Inject
    public TokenAuthenticator(TokenManager tokenManager, Context context) {
        this.tokenManager = tokenManager;
        this.context = context;
    }

    @Override
    public Request authenticate(Route route, Response response) throws IOException {
        if (responseCount(response) >= 3) {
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

            String baseUrl = response.request().url().scheme() + "://" 
                    + response.request().url().host() + ":" 
                    + response.request().url().port() + "/";

            String refreshedToken = refreshAccessToken(baseUrl, expiredToken, refreshToken);
            if (refreshedToken != null) {
                return response.request().newBuilder()
                        .header("Authorization", "Bearer " + refreshedToken)
                        .build();
            } else {
                tokenManager.clearSession();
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
        
        Map<String, String> body = new HashMap<>();
        body.put("token", expiredToken);
        body.put("refreshToken", refreshToken);

        Call<AuthResponse> call = refreshService.refreshToken(body);
        try {
            retrofit2.Response<AuthResponse> res = call.execute();
            if (res.isSuccessful() && res.body() != null && res.body().success) {
                AuthResponse newAuth = res.body();
                tokenManager.saveSession(
                        newAuth.token,
                        newAuth.refreshToken,
                        newAuth.user != null ? newAuth.user.id : tokenManager.getUserId(),
                        newAuth.user != null ? newAuth.user.email : tokenManager.getUserEmail(),
                        newAuth.user != null ? newAuth.user.fullName : tokenManager.getUserName()
                );
                return newAuth.token;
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
