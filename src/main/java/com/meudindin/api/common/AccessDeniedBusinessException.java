package com.meudindin.api.common;

public class AccessDeniedBusinessException extends RuntimeException {
    public AccessDeniedBusinessException() {
        super("Forbidden");
    }
}
