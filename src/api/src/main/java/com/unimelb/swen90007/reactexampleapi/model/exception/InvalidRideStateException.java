package com.unimelb.swen90007.reactexampleapi.model.exception;

public class InvalidRideStateException extends Exception {
    public InvalidRideStateException(String message) {
        super(message);
    }
    public InvalidRideStateException(String message, Throwable cause) {
        super(message, cause);
    }

}
