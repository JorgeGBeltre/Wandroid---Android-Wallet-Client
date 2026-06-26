package com.wallet.wandroid.network;

import java.util.List;
import retrofit2.Call;
import retrofit2.http.*;

/**
 * Retrofit interface mapping every endpoint of the WalletApp .NET 8 backend.
 * Base URL: http://10.0.2.2:5001 (Android emulator → localhost)
 */
public interface ApiService {

    // ========== AUTH ==========

    @POST("api/auth/register")
    Call<AuthResponse> register(@Body RegisterRequest request);

    @POST("api/auth/login")
    Call<AuthResponse> login(@Body LoginRequest request);

    /** Google Sign-In: pass the Firebase IdToken obtained on-device */
    @POST("api/auth/google")
    Call<AuthResponse> googleLogin(@Body GoogleLoginRequest request);

    @POST("api/auth/refresh")
    Call<AuthResponse> refreshToken(@Body Object request);

    @POST("api/auth/logout")
    Call<Void> logout(@Header("Authorization") String token);

    // ========== WALLET ==========

    @GET("api/wallet")
    Call<List<WalletDto>> getWallets(@Header("Authorization") String token);

    // ========== CARDS ==========

    /** Add a debit or credit card to the user's account */
    @POST("api/cards")
    Call<CardResponse> addCard(
        @Header("Authorization") String token,
        @Body AddCardRequest request
    );

    /** List all saved cards for the authenticated user */
    @GET("api/cards")
    Call<List<CardResponse>> getCards(@Header("Authorization") String token);

    /** Remove a card */
    @DELETE("api/cards/{cardId}")
    Call<Void> deleteCard(
        @Header("Authorization") String token,
        @Path("cardId") String cardId
    );

    /** Set a card as the default payment method */
    @PATCH("api/cards/{cardId}/default")
    Call<Void> setDefaultCard(
        @Header("Authorization") String token,
        @Path("cardId") String cardId
    );

    // ========== PAYPAL ==========

    /** Create a PayPal order — returns the approvalUrl to open in browser/WebView */
    @POST("api/paypal/create-order")
    Call<PayPalOrderResponse> createPayPalOrder(
        @Header("Authorization") String token,
        @Body PayPalCreateOrderRequest request
    );

    /** Capture a PayPal order after the user has approved it */
    @POST("api/paypal/capture-order")
    Call<PayPalCaptureResponse> capturePayPalOrder(
        @Header("Authorization") String token,
        @Body PayPalCaptureRequest request
    );

    // ========== KYC ==========

    /** Get a one-time KYC SDK token from the backend to start identity verification */
    @GET("api/kyc/token")
    Call<KycTokenResponse> getKycToken(@Header("Authorization") String token);

    /** Simulate webhook (dev/testing only) */
    @POST("api/kyc/webhook-simulate")
    Call<Void> simulateKycWebhook(@Body KycWebhookPayload payload);
}
