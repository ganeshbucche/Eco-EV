package com.ecoev.exception;

/**
 * Thrown when a client request contains invalid business arguments.
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
