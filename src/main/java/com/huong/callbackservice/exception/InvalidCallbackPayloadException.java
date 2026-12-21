package com.huong.callbackservice.exception;

public class InvalidCallbackPayloadException extends RuntimeException {
    public InvalidCallbackPayloadException(String message, Throwable cause) {
        super(message, cause);
    }
}
