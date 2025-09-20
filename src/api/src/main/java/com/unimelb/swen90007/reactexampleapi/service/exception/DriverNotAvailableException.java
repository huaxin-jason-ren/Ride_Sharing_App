package com.unimelb.swen90007.reactexampleapi.service.exception;

public class DriverNotAvailableException extends Exception {
    public DriverNotAvailableException(String message) { super(message); }
    public DriverNotAvailableException(String message, Throwable cause) { super(message, cause); }
}
