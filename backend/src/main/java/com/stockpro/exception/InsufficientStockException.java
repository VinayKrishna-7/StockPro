package com.stockpro.exception;

public class InsufficientStockException extends BusinessValidationException {
    public InsufficientStockException(String message) {
        super(message);
    }
}
