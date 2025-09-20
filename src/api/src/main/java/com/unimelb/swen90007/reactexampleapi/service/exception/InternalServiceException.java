package com.unimelb.swen90007.reactexampleapi.service.exception;

public class InternalServiceException extends Exception {
    public InternalServiceException(String message) {
        super(message);
    }
    public InternalServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
