package com.unimelb.swen90007.reactexampleapi.dao.exception;

public class ConflictDaoException extends DaoException {
    public ConflictDaoException(String message) { super(message); }
    public ConflictDaoException(String message, Throwable cause) { super(message, cause); }
}
