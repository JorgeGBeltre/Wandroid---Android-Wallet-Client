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

        // Skip adding Authorization header if already present or targeting a public auth endpoint
        if (originalRequest.header("Authorization") != null
                || isPublicAuthPath(originalRequest.url().encodedPath())) {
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

    public static boolean isPublicAuthPath(String encodedPath) {
        if (encodedPath == null) return false;
        String p = encodedPath.toLowerCase(java.util.Locale.US);
        return p.endsWith("/api/v1/auth/login")
                || p.endsWith("/api/v1/auth/login/verify-2fa")
                || p.endsWith("/api/v1/auth/register")
                || p.endsWith("/api/v1/auth/google")
                || p.endsWith("/api/v1/auth/activate")
                || p.endsWith("/api/v1/auth/refresh")
                || p.endsWith("/api/v1/auth/forgot-password")
                || p.endsWith("/api/v1/auth/reset-password")
                || p.contains("/api/v1/auth/signup")
                || p.contains("/api/v1/auth/verification");
    }
}
