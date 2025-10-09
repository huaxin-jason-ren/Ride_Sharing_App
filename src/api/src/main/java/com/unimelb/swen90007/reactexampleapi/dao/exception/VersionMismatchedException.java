package com.unimelb.swen90007.reactexampleapi.dao.exception;

public class VersionMismatchedException extends Exception {
    public VersionMismatchedException(String message) {
        super(message);
    }
    
    public VersionMismatchedException(String message, Throwable cause) {
        super(message, cause);
    }
}
