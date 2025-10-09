package com.unimelb.swen90007.reactexampleapi.dao;

import java.sql.Connection;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.VersionMismatchedException;

public interface DaoInterface<T> {
    void insert(Connection c, T object) throws DaoException, DuplicateException;
    void update(Connection c, T object) throws DaoException, VersionMismatchedException;
}
