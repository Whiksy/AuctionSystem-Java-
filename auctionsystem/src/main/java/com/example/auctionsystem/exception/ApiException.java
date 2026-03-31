package com.example.auctionsystem.exception;

public class ApiException extends RuntimeException {
    public ApiException(String message) {
        super(message);
    }
}