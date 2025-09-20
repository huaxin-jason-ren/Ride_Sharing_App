package com.unimelb.swen90007.reactexampleapi.model.exception;

public class InvalidRideException extends Exception {
    public InvalidRideException(String message) {
        super(message);
    }
    public InvalidRideException(String message, Throwable cause) {
        super(message, cause);
    }

}
