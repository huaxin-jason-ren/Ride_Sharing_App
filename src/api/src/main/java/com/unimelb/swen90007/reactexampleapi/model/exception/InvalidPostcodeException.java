package com.unimelb.swen90007.reactexampleapi.model.exception;

public class InvalidPostcodeException extends Exception {
    public InvalidPostcodeException(String message) {
        super(message);
    }
    public InvalidPostcodeException(String message, Throwable cause) {
        super(message, cause);
    }

}
