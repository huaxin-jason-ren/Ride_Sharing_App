package com.unimelb.swen90007.reactexampleapi.service.exception;

public class RideNotFoundException extends Exception {
    public RideNotFoundException(String message) {
        super(message);
    }
    public RideNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }

}
