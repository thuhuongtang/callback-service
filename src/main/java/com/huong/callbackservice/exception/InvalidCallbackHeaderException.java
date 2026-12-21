package com.huong.callbackservice.exception;

public class InvalidCallbackHeaderException extends RuntimeException {
    public InvalidCallbackHeaderException(String message){
        super(message);
    }
}
