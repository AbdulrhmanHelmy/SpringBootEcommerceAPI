package com.helmy.ecommerce.common;

public class ExternalServiceException extends RuntimeException {
    public ExternalServiceException(Throwable cause) {
        super("External service operation failed", cause);
    }
}
