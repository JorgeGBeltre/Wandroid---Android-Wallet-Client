package com.wallet.wandroid.network;

import java.util.List;
import retrofit2.Call;
import retrofit2.http.*;

/**
 * Retrofit interface mapping every endpoint of the WalletApp .NET 8 backend.
 * Base URL: http://10.0.2.2:5001/api/v1/ (Android emulator → localhost)
 */
public interface ApiService {

    // ========== AUTH ==========

    @POST("api/v1/auth/register")
    Call<ApiResponse<AuthResponse>> register(@Body RegisterRequest request);

    @POST("api/v1/auth/signup/email")
    Call<ApiResponse<SignupSessionResponse>> signupEmail(@Body SignupEmailRequest request);

    @POST("api/v1/auth/signup/phone")
    Call<ApiResponse<SignupSessionResponse>> signupPhone(@Body SignupPhoneRequest request);

    @POST("api/v1/auth/verification/email/send")
    Call<ApiResponse<SignupSessionResponse>> sendVerificationEmail(@Body SendVerificationOtpRequest request);

    @POST("api/v1/auth/verification/email/verify")
    Call<ApiResponse<SignupSessionResponse>> verifyVerificationEmail(@Body VerifyOtpRequest request);

    @POST("api/v1/auth/verification/phone/send")
    Call<ApiResponse<SignupSessionResponse>> sendVerificationPhone(@Body SendVerificationOtpRequest request);

    @POST("api/v1/auth/verification/phone/verify")
    Call<ApiResponse<SignupSessionResponse>> verifyVerificationPhone(@Body VerifyOtpRequest request);

    @POST("api/v1/auth/verification/resend")
    Call<ApiResponse<SignupSessionResponse>> resendVerification(@Body SendVerificationOtpRequest request);

    @POST("api/v1/auth/signup/accept-terms")
    Call<ApiResponse<SignupSessionResponse>> acceptTerms(@Body AcceptTermsRequest request);

    @POST("api/v1/auth/signup/complete")
    Call<ApiResponse<AuthResponse>> completeSignup(@Body CompleteSignupRequest request);

    @POST("api/v1/auth/login")
    Call<ApiResponse<AuthResponse>> login(@Body LoginRequest request);

    /** Complete a password login that required a TOTP code (requiresTwoFactor == true). */
    @POST("api/v1/auth/login/verify-2fa")
    Call<ApiResponse<AuthResponse>> verifyLogin2fa(@Body VerifyLogin2faRequest request);

    /** Google Sign-In: pass the Firebase IdToken obtained on-device */
    @POST("api/v1/auth/google")
    Call<ApiResponse<AuthResponse>> googleLogin(@Body GoogleLoginRequest request);

    /** Confirm the emailed OTP (first-time Google sign-in / activation) and receive tokens. */
    @POST("api/v1/auth/activate")
    Call<ApiResponse<AuthResponse>> activate(@Body ActivateRequest request);

    @POST("api/v1/auth/refresh")
    Call<ApiResponse<AuthResponse>> refreshToken(@Body RefreshRequest request);

    @POST("api/v1/auth/logout")
    Call<ApiResponse<Void>> logout(@Body LogoutRequest request);

    @POST("api/v1/auth/change-password")
    Call<ApiResponse<Void>> changePassword(@Body ChangePasswordRequest request);

    @POST("api/v1/auth/forgot-password")
    Call<ApiResponse<Void>> forgotPassword(@Body ForgotPasswordRequest request);

    @POST("api/v1/auth/reset-password")
    Call<ApiResponse<Void>> resetPassword(@Body ResetPasswordRequest request);

    /** Request a single-use OTP to authorize permanent account deletion (for Google/Phone accounts). */
    @POST("api/v1/auth/account/request-delete-otp")
    Call<ApiResponse<Void>> requestDeleteAccountOtp();

    /** Permanently delete the authenticated user's account and revoke all active sessions. */
    @POST("api/v1/auth/account/delete")
    Call<ApiResponse<Void>> deleteAccount(@Body DeleteAccountRequest request);

    /** Query whether TOTP 2FA is currently active on the authenticated user's account. */
    @GET("api/v1/auth/2fa/status")
    Call<ApiResponse<TwoFactorStatusResponse>> get2faStatus();

    /** Begin TOTP 2FA enrollment: returns the secret + otpauth URI to render as a QR. */
    @POST("api/v1/auth/2fa/enable")
    Call<ApiResponse<TwoFactorSetupResponse>> enable2fa();

    /** Confirm enrollment (or an existing session) with a 6-digit TOTP code. */
    @POST("api/v1/auth/2fa/verify")
    Call<ApiResponse<Void>> verify2fa(@Body TwoFactorCodeRequest request);

    /** Disable 2FA after confirming a current TOTP code. */
    @POST("api/v1/auth/2fa/disable")
    Call<ApiResponse<Void>> disable2fa(@Body TwoFactorCodeRequest request);

    // ========== WALLET ==========

    @GET("api/v1/wallet")
    Call<ApiResponse<List<WalletDto>>> getWallets();

    /** Aggregated balances (total USD + per-asset) computed by the backend from on-chain reads. */
    @GET("api/v1/wallet/balance")
    Call<ApiResponse<WalletBalanceResponse>> getBalance();

    /** Crypto transaction history for the authenticated user. */
    @GET("api/v1/wallet/transactions")
    Call<ApiResponse<PagedResponse<TransactionDto>>> getTransactions(@Query("page") int page, @Query("pageSize") int pageSize);

    /** Live USD prices per asset symbol, computed by the backend's price oracle. */
    @GET("api/v1/wallet/prices")
    Call<ApiResponse<List<PriceDto>>> getPrices();

    /** Sends a one-time code by email, required (together with the account password) to export the real seed phrase. */
    @POST("api/v1/wallet/mnemonic/request-otp")
    Call<ApiResponse<Void>> requestMnemonicOtp();

    /** Reveals the user's real encrypted mnemonic. Requires both the account password and the emailed code. */
    @POST("api/v1/wallet/mnemonic/export")
    Call<ApiResponse<MnemonicResponse>> exportMnemonic(@Body ExportMnemonicRequest body);

    // ========== DEFI ==========

    /** Real DeFi yield opportunities (project, symbol, APY, chain) sourced from DeFiLlama. */
    @GET("api/v1/defi/yields")
    Call<ApiResponse<List<YieldDto>>> getYields();

    // ========== SAFETIX RET (P2P transfer) ==========

    /** Receiver publishes its current rotating Entry Token (RET) — called on every 30s rotation. */
    @POST("api/v1/wallet/ret/register")
    Call<ApiResponse<Void>> registerRet(@Body RegisterRetRequest request);

    /** Sender resolves a scanned RET to the recipient's address on the chosen network (single-use). */
    @POST("api/v1/wallet/ret/resolve")
    Call<ApiResponse<ResolveRetResponse>> resolveRet(@Body ResolveRetRequest request);

    /** Request the one-time code (email/SMS) required to confirm a transfer. */
    @POST("api/v1/wallet/send/request-otp")
    Call<ApiResponse<Void>> requestSendOtp();

    /** Broadcast a transfer to the blockchain. */
    @POST("api/v1/wallet/send")
    Call<ApiResponse<SendCryptoResponse>> sendCrypto(@Body SendCryptoRequest request);

    @POST("api/v1/wallet/send")
    Call<ApiResponse<SendCryptoResponse>> sendCrypto(
            @Header("Idempotency-Key") String idempotencyKey,
            @Body SendCryptoRequest request);

    // ========== CARDS ==========

    /** Add a debit or credit card to the user's account */
    @POST("api/v1/cards")
    Call<ApiResponse<CardResponse>> addCard(@Body AddCardRequest request);

    /** List all saved cards for the authenticated user */
    @GET("api/v1/cards")
    Call<ApiResponse<List<CardResponse>>> getCards();

    /** Remove a card */
    @DELETE("api/v1/cards/{cardId}")
    Call<ApiResponse<Void>> deleteCard(@Path("cardId") String cardId);

    /** Set a card as the default payment method */
    @PATCH("api/v1/cards/{cardId}/default")
    Call<ApiResponse<Void>> setDefaultCard(@Path("cardId") String cardId);

    /** Tokenize contactless card read via NFC and bind to user */
    @POST("api/v1/payment-methods/nfc/tokenize")
    Call<ApiResponse<TokenizeNfcCardResponse>> tokenizeNfcCard(@Body TokenizeNfcCardRequest request);

    // ========== PAYPAL ==========

    /** Create a PayPal order — returns the approvalUrl to open in browser/WebView */
    @POST("api/v1/paypal/create-order")
    Call<ApiResponse<PayPalOrderResponse>> createPayPalOrder(@Body PayPalCreateOrderRequest request);

    @POST("api/v1/paypal/create-order")
    Call<ApiResponse<PayPalOrderResponse>> createPayPalOrder(
            @Header("Idempotency-Key") String idempotencyKey,
            @Body PayPalCreateOrderRequest request);

    /** Capture a PayPal order after the user has approved it */
    @POST("api/v1/paypal/capture-order")
    Call<ApiResponse<PayPalCaptureResponse>> capturePayPalOrder(@Body PayPalCaptureRequest request);

    @POST("api/v1/paypal/capture-order")
    Call<ApiResponse<PayPalCaptureResponse>> capturePayPalOrder(
            @Header("Idempotency-Key") String idempotencyKey,
            @Body PayPalCaptureRequest request);

    // ========== KYC ==========

    /**
     * Get a one-time KYC SDK token from the backend to start identity verification.
     * Until a real provider (Sumsub/Veriff) is configured server-side, this honestly
     * returns success:false ("Kyc.NotConfigured") instead of a usable token.
     */
    @GET("api/v1/kyc/token")
    Call<ApiResponse<KycTokenResponse>> getKycToken();

    /** Get current KYC verification status for the authenticated user. */
    @GET("api/v1/kyc/status")
    Call<ApiResponse<KycStatusResponse>> getKycStatus();

    /** Submit identity document details for KYC verification. */
    @POST("api/v1/kyc/submit")
    Call<ApiResponse<KycStatusResponse>> submitKyc(@Body KycSubmitRequest request);

    // ========== SWAPPED.COM ON-RAMP & OFF-RAMP ==========

    /** Get signed On-ramp widget URL to buy cryptocurrency */
    @POST("api/v1/swapped/onramp-url")
    Call<ApiResponse<SwappedModels.SwappedWidgetUrlResponse>> getSwappedOnrampUrl(@Body SwappedModels.SwappedGetWidgetUrlRequest request);

    /** Get signed Off-ramp widget URL to sell cryptocurrency */
    @POST("api/v1/swapped/offramp-url")
    Call<ApiResponse<SwappedModels.SwappedWidgetUrlResponse>> getSwappedOfframpUrl(@Body SwappedModels.SwappedGetOfframpWidgetUrlRequest request);

    /** Get live pricing and fee breakdown */
    @POST("api/v1/swapped/pricing")
    Call<ApiResponse<SwappedModels.SwappedPricingResponse>> getSwappedPricing(@Body SwappedModels.SwappedPricingRequest request);
}
