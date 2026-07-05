package com.wallet.wandroid.presentation.viewmodel;

import android.net.Uri;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModel;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.data.remote.RetRemoteDataSource;
import com.wallet.wandroid.domain.usecase.GetPricesUseCase;
import com.wallet.wandroid.network.ResolveRetResponse;
import com.wallet.wandroid.network.SendCryptoRequest;
import com.wallet.wandroid.network.SendCryptoResponse;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.math.BigDecimal;
import java.util.Map;
import javax.inject.Inject;

@HiltViewModel
public class SendViewModel extends ViewModel {

    private final RetRemoteDataSource retRemoteDataSource;
    private final TokenManager tokenManager;
    private final GetPricesUseCase getPricesUseCase;

    private final MutableLiveData<String> recipientToken = new MutableLiveData<>();
    private final MutableLiveData<String> validationError = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> sendState = new MutableLiveData<>();
    /** Fires with the recipient's display name when the OTP must be collected. */
    private final MutableLiveData<String> otpRequiredEvent = new MutableLiveData<>();
    /** Live USD price per asset symbol (symbol upper-cased), e.g. {"ETH": 3120.50}. */
    private final MediatorLiveData<Resource<Map<String, Double>>> prices = new MediatorLiveData<>();

    // Network the sender transfers on. The recipient holds a wallet per chain, so the
    // sender chooses; defaults to Solana Devnet (works on the public RPC out of the box).
    // A future network picker in the UI can call setNetwork(...).
    private String network = "SOL_DEVNET";

    private String resolvedAddress;
    private String recipientName;
    private BigDecimal pendingAmount;

    @Inject
    public SendViewModel(RetRemoteDataSource retRemoteDataSource, TokenManager tokenManager,
                          GetPricesUseCase getPricesUseCase) {
        this.retRemoteDataSource = retRemoteDataSource;
        this.tokenManager = tokenManager;
        this.getPricesUseCase = getPricesUseCase;
        loadPrices();
    }

    public LiveData<String> getRecipientToken() {
        return recipientToken;
    }

    public LiveData<Resource<Map<String, Double>>> getPrices() {
        return prices;
    }

    /** Loads (or refreshes) the live USD price map used for the fiat estimate. */
    public void loadPrices() {
        prices.setValue(Resource.loading());
        LiveData<Resource<Map<String, Double>>> source = getPricesUseCase.execute();
        prices.addSource(source, resource -> {
            if (resource == null) return;
            prices.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                prices.removeSource(source);
            }
        });
    }

    public LiveData<String> getValidationError() {
        return validationError;
    }

    public LiveData<Resource<Void>> getSendState() {
        return sendState;
    }

    public LiveData<String> getOtpRequiredEvent() {
        return otpRequiredEvent;
    }

    public void setNetwork(String network) {
        this.network = network;
    }

    public String getNetwork() {
        return network;
    }

    /** Marks the OTP prompt as handled so it is not re-shown on configuration change. */
    public void onOtpPromptHandled() {
        otpRequiredEvent.setValue(null);
    }

    /**
     * Valida y procesa el código QR escaneado.
     * Debe cumplir con el formato: safetix://receive?ret=<64_HEX_CHARS>
     */
    public void processScannedQr(String qrContent) {
        if (qrContent == null || qrContent.trim().isEmpty()) {
            validationError.setValue("El código QR está vacío.");
            return;
        }

        try {
            Uri uri = Uri.parse(qrContent);
            if (!"safetix".equalsIgnoreCase(uri.getScheme())) {
                validationError.setValue("Esquema de QR no válido. Debe comenzar con 'safetix://'.");
                return;
            }

            if (!"receive".equalsIgnoreCase(uri.getHost())) {
                validationError.setValue("Acción no reconocida en el QR. Debe ser 'receive'.");
                return;
            }

            String ret = uri.getQueryParameter("ret");
            if (ret == null || ret.trim().isEmpty()) {
                validationError.setValue("Falta el parámetro 'ret' en el QR.");
                return;
            }

            // Validar longitud de 64 caracteres y formato hexadecimal
            if (!ret.matches("^[0-9a-fA-F]{64}$")) {
                validationError.setValue("Formato del token RET no válido. Debe ser hexadecimal de 64 caracteres.");
                return;
            }

            // Validación exitosa: setear el token del destinatario
            recipientToken.setValue(ret);
            validationError.setValue(null); // Clear previous errors
        } catch (Exception e) {
            validationError.setValue("Error al procesar la estructura del QR: " + e.getMessage());
        }
    }

    /**
     * Inicia el envío real: resuelve el RET (si aplica) a una dirección on-chain,
     * solicita el OTP de transacción y deja el flujo listo para confirmar con el código.
     */
    public void prepareSend(String recipient, String amount, String memo) {
        if (recipient == null || recipient.trim().isEmpty()) {
            validationError.setValue("La dirección del destinatario es requerida.");
            return;
        }

        BigDecimal amt;
        try {
            amt = new BigDecimal(amount.trim());
        } catch (Exception e) {
            validationError.setValue("Monto inválido.");
            return;
        }

        if (amt.compareTo(BigDecimal.ZERO) <= 0) {
            validationError.setValue("El monto a enviar debe ser mayor a 0.");
            return;
        }

        validationError.setValue(null);
        this.pendingAmount = amt;

        String r = recipient.trim();

        if (tokenManager.isDemoMode()) {
            sendState.setValue(Resource.error("El envío no está disponible en modo demo.", null));
            return;
        }

        sendState.setValue(Resource.loading());

        if (r.matches("^[0-9a-fA-F]{64}$")) {
            // It's a safetix RET → ask the backend who currently owns it.
            observeOnce(retRemoteDataSource.resolveRet(r, network), res -> {
                if (res.status == Resource.Status.SUCCESS && res.data != null) {
                    ResolveRetResponse data = res.data;
                    resolvedAddress = data.toAddress;
                    recipientName = data.recipientName;
                    requestOtp();
                } else {
                    sendState.setValue(Resource.error(
                            res.message != null ? res.message : "No se pudo resolver el código Safetix.", null));
                }
            });
        } else {
            // Treat as a raw on-chain address.
            resolvedAddress = r;
            recipientName = r;
            requestOtp();
        }
    }

    private void requestOtp() {
        observeOnce(retRemoteDataSource.requestSendOtp(), res -> {
            if (res.status == Resource.Status.SUCCESS) {
                otpRequiredEvent.setValue(recipientName != null ? recipientName : resolvedAddress);
            } else {
                sendState.setValue(Resource.error(
                        res.message != null ? res.message : "No se pudo enviar el código de verificación.", null));
            }
        });
    }

    /** Confirma el envío con el OTP introducido por el usuario. */
    public void confirmSendWithOtp(String otp) {
        if (resolvedAddress == null || pendingAmount == null) {
            sendState.setValue(Resource.error("Falta información del envío. Inténtalo de nuevo.", null));
            return;
        }
        if (otp == null || otp.trim().isEmpty()) {
            sendState.setValue(Resource.error("Introduce el código de verificación.", null));
            return;
        }

        if (tokenManager.isDemoMode()) {
            sendState.setValue(Resource.error("El envío no está disponible en modo demo.", null));
            return;
        }

        sendState.setValue(Resource.loading());
        SendCryptoRequest request =
                new SendCryptoRequest(network, resolvedAddress, pendingAmount, otp.trim());

        observeOnce(retRemoteDataSource.sendCrypto(request), res -> {
            if (res.status == Resource.Status.SUCCESS) {
                SendCryptoResponse data = res.data;
                if (data != null && !data.success) {
                    sendState.setValue(Resource.error(
                            data.errorMessage != null ? data.errorMessage : "La transacción falló.", null));
                } else {
                    sendState.setValue(Resource.success(null));
                }
            } else {
                sendState.setValue(Resource.error(
                        res.message != null ? res.message : "La transacción falló.", null));
            }
        });
    }

    /** Observes a one-shot remote LiveData until it reaches a terminal (non-loading) state. */
    private <T> void observeOnce(LiveData<Resource<T>> source, OnTerminal<T> callback) {
        source.observeForever(new Observer<Resource<T>>() {
            @Override
            public void onChanged(Resource<T> value) {
                if (value == null || value.status == Resource.Status.LOADING) {
                    return;
                }
                source.removeObserver(this);
                callback.onTerminal(value);
            }
        });
    }

    private interface OnTerminal<T> {
        void onTerminal(Resource<T> result);
    }
}
