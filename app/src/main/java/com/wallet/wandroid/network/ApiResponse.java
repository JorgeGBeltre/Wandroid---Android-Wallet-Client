package com.wallet.wandroid.network;

import java.util.List;

public class ApiResponse<T> {
    public boolean success;
    public String message;
    public T data;
    public List<String> errors;
}
