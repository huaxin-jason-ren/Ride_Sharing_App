package com.unimelb.swen90007.reactexampleapi.service;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.UserDao;
import com.unimelb.swen90007.reactexampleapi.model.*;
import com.unimelb.swen90007.reactexampleapi.model.User.Role;
import org.springframework.security.crypto.bcrypt.BCrypt;

import java.util.Locale;
import java.util.Optional;

public class UserService {

    private final UserDao userDao;

    public UserService(UserDao userDao) {
        this.userDao = userDao;
    }


    public User register(String name, String email, String rawPassword, User.Role role) throws DaoException {
        User newUser = User.register(name, email, rawPassword, role);
        return userDao.create(newUser);
    }
    public Optional<User> findByEmail(String email) throws DaoException {
        if (email == null) return Optional.empty();
        String canonical = email.trim().toLowerCase(Locale.ROOT);
        return userDao.findByEmail(canonical);
    }



}
