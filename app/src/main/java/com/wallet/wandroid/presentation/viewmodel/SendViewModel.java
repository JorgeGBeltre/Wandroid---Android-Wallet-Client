package com.wallet.wandroid.presentation.viewmodel;

import android.net.Uri;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.wallet.wandroid.core.Resource;
import dagger.hilt.android.lifecycle.HiltViewModel;
import javax.inject.Inject;

@HiltViewModel
public class SendViewModel extends ViewModel {

    private final MutableLiveData<String> recipientToken = new MutableLiveData<>();
    private final MutableLiveData<String> validationError = new MutableLiveData<>();
    private final MutableLiveData<Resource<Void>> sendState = new MutableLiveData<>();

    @Inject
    public SendViewModel() {}

    public LiveData<String> getRecipientToken() {
        return recipientToken;
    }

    public LiveData<String> getValidationError() {
        return validationError;
    }

    public LiveData<Resource<Void>> getSendState() {
        return sendState;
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
     * Deja preparado el flujo para realizar el envío de fondos en el futuro.
     */
    public void prepareSend(String ret, String amount, String memo) {
        if (ret == null || ret.trim().isEmpty()) {
            validationError.setValue("La dirección del destinatario es requerida.");
            return;
        }

        double amtVal = 0;
        try {
            amtVal = Double.parseDouble(amount);
        } catch (Exception e) {
            validationError.setValue("Monto inválido.");
            return;
        }

        if (amtVal <= 0) {
            validationError.setValue("El monto a enviar debe ser mayor a 0.");
            return;
        }

        // Simula la llamada de carga preparando el envío, listo para conectar con backend .NET
        sendState.setValue(Resource.loading());
        
        // Simular éxito temporalmente, para que el flujo quede completo.
        // Posteriormente aquí se realizaría la firma criptográfica y el POST a la API de .NET.
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            sendState.setValue(Resource.success(null));
        }, 1500);
    }
}
