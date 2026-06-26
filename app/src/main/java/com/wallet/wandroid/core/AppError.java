package com.wallet.wandroid.core;

public enum AppError {
    NETWORK_ERROR("Error de red. Verifica tu conexión."),
    TIMEOUT("La solicitud tardó demasiado. Intenta de nuevo."),
    UNAUTHORIZED("Sesión expirada o no autorizada."),
    SERVER_ERROR("Error en el servidor. Inténtalo más tarde."),
    PARSE_ERROR("Error al procesar los datos."),
    UNKNOWN("Ha ocurrido un error inesperado.");

    private final String defaultMessage;

    AppError(String defaultMessage) {
        this.defaultMessage = defaultMessage;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
