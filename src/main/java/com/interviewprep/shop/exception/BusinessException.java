package com.interviewprep.shop.exception;

/** Generic 422-style business rule violation (e.g., insufficient stock, illegal status transition). */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
