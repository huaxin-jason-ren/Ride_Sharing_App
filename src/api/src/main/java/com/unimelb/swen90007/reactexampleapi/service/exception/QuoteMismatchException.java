package com.unimelb.swen90007.reactexampleapi.service.exception;

public class QuoteMismatchException extends Exception {
    public QuoteMismatchException(String message) {
        super(message);
    }
    public QuoteMismatchException(String message, Throwable cause) {
        super(message, cause);
    }

}
