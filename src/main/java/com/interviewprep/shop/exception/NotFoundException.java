package com.interviewprep.shop.exception;

public class NotFoundException extends RuntimeException {
    public NotFoundException(String entity, Object id) {
        super("%s with id %s not found".formatted(entity, id));
    }
}
