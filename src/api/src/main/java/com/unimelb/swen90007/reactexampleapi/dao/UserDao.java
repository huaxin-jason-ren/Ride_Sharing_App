package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateEmailException;
import com.unimelb.swen90007.reactexampleapi.model.*;
import java.util.*;

public interface UserDao {
    User create(User user) throws DaoException, DuplicateEmailException;

    Optional<User> findById(int id) throws DaoException;

    Optional<User> findByEmail(String email) throws DaoException;
}
