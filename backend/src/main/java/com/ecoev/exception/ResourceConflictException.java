package com.ecoev.exception;

/**
 * Thrown when an operation conflicts with the current resource or session state.
 */
public class ResourceConflictException extends RuntimeException {

    public ResourceConflictException(String message) {
        super(message);
    }
}
