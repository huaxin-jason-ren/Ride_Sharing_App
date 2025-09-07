package com.unimelb.swen90007.reactexampleapi.dao.exception;

public class DuplicateEmailException extends DaoException {
    public DuplicateEmailException(String message, Throwable cause) {
        super(message, cause);
    }
}
