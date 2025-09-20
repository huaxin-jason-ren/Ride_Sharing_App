package com.unimelb.swen90007.reactexampleapi.model.exception;

public class InvalidUserException extends Exception {
    public InvalidUserException(String message) {
        super(message);
    }
    public InvalidUserException(String message, Throwable cause) {
        super(message, cause);
    }
}
