package com.wallet.wandroid.core;

public class Resource<T> {
    public enum Status {
        LOADING, SUCCESS, ERROR, EMPTY, UNAUTHORIZED
    }

    public final Status status;
    public final T data;
    public final String message;
    public final Throwable exception;

    private Resource(Status status, T data, String message, Throwable exception) {
        this.status = status;
        this.data = data;
        this.message = message;
        this.exception = exception;
    }

    public static <T> Resource<T> loading() {
        return new Resource<>(Status.LOADING, null, null, null);
    }

    public static <T> Resource<T> success(T data) {
        return new Resource<>(Status.SUCCESS, data, null, null);
    }

    public static <T> Resource<T> error(String message, Throwable exception) {
        return new Resource<>(Status.ERROR, null, message, exception);
    }

    public static <T> Resource<T> empty() {
        return new Resource<>(Status.EMPTY, null, null, null);
    }

    public static <T> Resource<T> unauthorized() {
        return new Resource<>(Status.UNAUTHORIZED, null, null, null);
    }
}
