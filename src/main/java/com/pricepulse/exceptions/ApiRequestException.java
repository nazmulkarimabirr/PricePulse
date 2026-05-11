package com.pricepulse.exceptions;

public class ApiRequestException extends Exception {
    public ApiRequestException(String message, Throwable cause) {
        super(message, cause);
    }
}