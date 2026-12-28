package com.tatu.traceability.common.exception;

public class ResourceConflictException extends RuntimeException {
    public ResourceConflictException() { super(); }
    public ResourceConflictException(String message) { super(message); }
    public ResourceConflictException(String message, Throwable cause) { super(message, cause); }
}
