package com.unimelb.swen90007.reactexampleapi.service;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.UserDao;
import com.unimelb.swen90007.reactexampleapi.model.*;
import org.springframework.security.crypto.bcrypt.BCrypt;

import java.util.Locale;
import java.util.Optional;

public class UserService {

    private final UserDao userDao;

    public UserService(UserDao userDao) {
        this.userDao = userDao;
    }


    public User register(String name, String email, String rawPassword, Role role) {
        try {
            //  simple check if exists
            //normalise email)
            String canonicalEmail = email.trim().toLowerCase(Locale.ROOT);

            Optional<User> existing = userDao.findByEmail(canonicalEmail);
            if (existing.isPresent()) {
                throw new IllegalArgumentException("Email already registered: " + canonicalEmail);
            }

            //implement a simple hash  here
            String hash = BCrypt.hashpw(rawPassword, BCrypt.gensalt());

            User toCreate = (role == Role.RIDER)
                    ? new Rider(0, name, email,hash)   // id=0 for temporary
                    : new Driver(0, name, email,hash);

            return userDao.create(toCreate);

        } catch (DaoException e) {
            throw new RuntimeException("UserService.register failed", e);
        }
    }

    //to do

    public Optional<User> login(String email, String rawPassword) {
        return Optional.empty();
    }


    public Optional<User> findById(int userId) {
        try {
            return userDao.findById(userId);
        } catch (DaoException e) {
            throw new RuntimeException("UserService.findById failed", e);
        }
    }


    public void logout(int userId) {

    }
}
