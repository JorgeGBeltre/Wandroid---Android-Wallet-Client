package com.wallet.wandroid.presentation.viewmodel;

import android.net.Uri;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModel;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.data.remote.RetRemoteDataSource;
import com.wallet.wandroid.domain.model.Wallet;
import com.wallet.wandroid.domain.usecase.GetPricesUseCase;
import com.wallet.wandroid.domain.usecase.GetWalletsUseCase;
import com.wallet.wandroid.network.ResolveRetResponse;
import com.wallet.wandroid.network.SendCryptoRequest;
import com.wallet.wandroid.network.SendCryptoResponse;
import com.wallet.wandroid.util.TokenManager;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import javax.inject.Inject;

@HiltViewModel
public class SendViewModel extends ViewModel {

    private final RetRemoteDataSource retRemoteDataSource;
    private final TokenManager tokenManager;
    private final GetPricesUseCase getPricesUseCase;
    private final GetWalletsUseCase getWalletsUseCase;

    private final MutableLiveData<String> recipientToken = new MutableLiveData<>();
    private final MutableLiveData<String> validationError = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> sendState = new MutableLiveData<>();
    private final MutableLiveData<String> otpRequiredEvent = new MutableLiveData<>();
    private final MediatorLiveData<Resource<Map<String, Double>>> prices = new MediatorLiveData<>();
    private final MediatorLiveData<Resource<List<Wallet>>> wallets = new MediatorLiveData<>();

    private String network = "SOL_DEVNET";
    private String tokenSymbol = null;

    private String resolvedAddress;
    private String recipientName;
    private String lastResolvedRet;
    private String lastResolvedNetwork;
    private BigDecimal pendingAmount;
    private String pendingIdempotencyKey;

    @Inject
    public SendViewModel(
            RetRemoteDataSource retRemoteDataSource,
            TokenManager tokenManager,
            GetPricesUseCase getPricesUseCase,
            GetWalletsUseCase getWalletsUseCase) {
        this.retRemoteDataSource = retRemoteDataSource;
        this.tokenManager = tokenManager;
        this.getPricesUseCase = getPricesUseCase;
        this.getWalletsUseCase = getWalletsUseCase;
        loadWallets();
        loadPrices();
    }

    public LiveData<String> getRecipientToken() {
        return recipientToken;
    }

    public LiveData<Resource<Map<String, Double>>> getPrices() {
        return prices;
    }

    public LiveData<Resource<List<Wallet>>> getWallets() {
        return wallets;
    }

    public void loadWallets() {
        wallets.setValue(Resource.loading());
        LiveData<Resource<List<Wallet>>> source = getWalletsUseCase.execute(false);
        wallets.addSource(source, resource -> {
            if (resource == null) return;
            wallets.setValue(resource);
            if (resource.status != Resource.Status.LOADING) {
                wallets.removeSource(source);
            }
        });
    }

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

    public void setTokenSymbol(String tokenSymbol) {
        this.tokenSymbol = tokenSymbol;
    }

    public String getTokenSymbol() {
        return tokenSymbol;
    }

    public void onOtpPromptHandled() {
        otpRequiredEvent.setValue(null);
    }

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

            if (!ret.matches("^[0-9a-fA-F]{64}$")) {
                validationError.setValue("Formato del token RET no válido. Debe ser hexadecimal de 64 caracteres.");
                return;
            }

            recipientToken.setValue(ret);
            validationError.setValue(null);
        } catch (Exception e) {
            validationError.setValue("Error al procesar la estructura del QR: " + e.getMessage());
        }
    }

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
        this.pendingIdempotencyKey = java.util.UUID.randomUUID().toString();

        String r = recipient.trim();

        if (tokenManager.isDemoMode()) {
            sendState.setValue(Resource.error("El envío no está disponible en modo demo.", null));
            return;
        }

        sendState.setValue(Resource.loading());

        if (r.matches("^[0-9a-fA-F]{64}$")) {
            if (r.equalsIgnoreCase(lastResolvedRet)
                    && network.equalsIgnoreCase(lastResolvedNetwork)
                    && resolvedAddress != null) {
                requestOtp();
                return;
            }
            observeOnce(retRemoteDataSource.resolveRet(r, network), res -> {
                if (res.status == Resource.Status.SUCCESS && res.data != null) {
                    ResolveRetResponse data = res.data;
                    lastResolvedRet = r;
                    lastResolvedNetwork = network;
                    resolvedAddress = data.toAddress;
                    recipientName = data.recipientName;
                    recipientToken.setValue(data.toAddress);
                    requestOtp();
                } else {
                    sendState.setValue(Resource.error(
                            res.message != null ? res.message : "No se pudo resolver el código Safetix.", null));
                }
            });
        } else {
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
                new SendCryptoRequest(network, resolvedAddress, pendingAmount, otp.trim(), tokenSymbol);

        String idemKey = pendingIdempotencyKey != null
                ? pendingIdempotencyKey
                : java.util.UUID.randomUUID().toString();

        observeOnce(retRemoteDataSource.sendCrypto(idemKey, request), res -> {
            if (res.status == Resource.Status.SUCCESS) {
                SendCryptoResponse data = res.data;
                if (data != null && !data.success) {
                    pendingIdempotencyKey = java.util.UUID.randomUUID().toString();
                    sendState.setValue(Resource.error(
                            data.errorMessage != null ? data.errorMessage : "La transacción falló.", null));
                } else {
                    sendState.setValue(Resource.success(null));
                }
            } else {
                pendingIdempotencyKey = java.util.UUID.randomUUID().toString();
                sendState.setValue(Resource.error(
                        res.message != null ? res.message : "La transacción falló.", null));
            }
        });
    }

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
