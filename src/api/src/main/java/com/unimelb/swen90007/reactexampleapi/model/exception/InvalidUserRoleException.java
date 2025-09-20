package com.unimelb.swen90007.reactexampleapi.model.exception;

public class InvalidUserRoleException extends Exception {
    public InvalidUserRoleException(String message) {
        super(message);
    }
    public InvalidUserRoleException(String message, Throwable cause) {
        super(message, cause);
    }
}
