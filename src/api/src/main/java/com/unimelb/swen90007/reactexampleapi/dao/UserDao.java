package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.*;

import java.sql.Connection;
import java.util.Optional;

public interface UserDao extends DaoInterface<User> {
    public static UserDao getInstance() {
        return PostgresUserDao.getInstance();
    }
    
    Optional<User> findById(Connection conn, int id) throws DaoException;
    Optional<User> findByEmail(Connection conn, String email) throws DaoException;
    
    // Flexible eager loading methods
    Optional<User> findById(Connection conn, int id, EagerLoadOption... options) throws DaoException;
    Optional<User> findByEmail(Connection conn, String email, EagerLoadOption... options) throws DaoException;
}
