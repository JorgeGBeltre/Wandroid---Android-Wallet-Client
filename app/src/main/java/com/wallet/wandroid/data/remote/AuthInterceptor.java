package com.wallet.wandroid.data.remote;

import com.wallet.wandroid.util.TokenManager;
import java.io.IOException;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class AuthInterceptor implements Interceptor {
    private final TokenManager tokenManager;

    @Inject
    public AuthInterceptor(TokenManager tokenManager) {
        this.tokenManager = tokenManager;
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        Request originalRequest = chain.request();
        
        // Skip adding Authorization header if already present
        if (originalRequest.header("Authorization") != null) {
            return chain.proceed(originalRequest);
        }

        String token = tokenManager.getToken();
        if (token != null && !token.isEmpty() && !tokenManager.isDemoMode()) {
            Request authorisedRequest = originalRequest.newBuilder()
                    .header("Authorization", "Bearer " + token)
                    .build();
            return chain.proceed(authorisedRequest);
        }

        return chain.proceed(originalRequest);
    }
}
