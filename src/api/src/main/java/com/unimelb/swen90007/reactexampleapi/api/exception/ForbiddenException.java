package com.unimelb.swen90007.reactexampleapi.api.exception;

public class ForbiddenException extends Exception {
    public ForbiddenException(String message) {
        super(message);
    }
    public ForbiddenException(String message, Throwable cause) {
        super(message, cause);
    }
}
