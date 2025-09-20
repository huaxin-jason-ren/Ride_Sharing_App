package com.unimelb.swen90007.reactexampleapi.model.exception;

// Exception thrown when a time range is invalid
public class InvalidTimeRangeException extends Exception {
    public InvalidTimeRangeException(String message) {
        super(message);
    }
} 