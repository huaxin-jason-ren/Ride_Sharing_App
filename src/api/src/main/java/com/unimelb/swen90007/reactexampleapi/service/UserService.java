package com.unimelb.swen90007.reactexampleapi.service;

import com.unimelb.swen90007.reactexampleapi.dao.PostgresUserDao;
import com.unimelb.swen90007.reactexampleapi.dao.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.UserDao;
import com.unimelb.swen90007.reactexampleapi.model.*;

import java.util.Optional;

public class UserService {

    private final UserDao userDao;

    public UserService(UserDao userDao) {
        this.userDao = userDao;
    }


    public User register(String name, String email, String rawPassword, Role role) {
        try {
            //  simple check if exists
            Optional<User> existing = userDao.findByEmail(email);
            if (existing.isPresent()) {
                throw new IllegalArgumentException("Email already registered: " + email);
            }

            //will change next week
            User toCreate = (role == Role.RIDER)
                    ? new Rider(0, name, email,rawPassword)   // id=0 for temporary
                    : new Driver(0, name, email,rawPassword);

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
