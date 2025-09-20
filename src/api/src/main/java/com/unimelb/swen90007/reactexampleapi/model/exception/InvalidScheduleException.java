package com.unimelb.swen90007.reactexampleapi.model.exception;

// Exception thrown when a schedule is invalid
public class InvalidScheduleException extends Exception {
    public InvalidScheduleException(String message) {
        super(message);
    }

    public InvalidScheduleException(String message, Throwable cause) {
        super(message, cause);
    }
} 