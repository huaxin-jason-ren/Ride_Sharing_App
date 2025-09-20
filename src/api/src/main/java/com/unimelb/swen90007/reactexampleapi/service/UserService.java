package com.unimelb.swen90007.reactexampleapi.service;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateEmailException;
import com.unimelb.swen90007.reactexampleapi.dao.UserDao;
import com.unimelb.swen90007.reactexampleapi.model.*;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidUserException;
import com.unimelb.swen90007.reactexampleapi.util.EmailUtil;
import com.unimelb.swen90007.reactexampleapi.service.exception.InternalServiceException;
import com.unimelb.swen90007.reactexampleapi.service.exception.UserNotFoundException;

public class UserService {
    private final UserDao userDao;

    public UserService(UserDao userDao) {
        this.userDao = userDao;
    }

    public User register(String name, String email, String rawPassword, User.Role role) throws InvalidUserException, InternalServiceException, DuplicateEmailException {
        try {
            User newUser = User.create(name, email, rawPassword, role);
            return userDao.create(newUser);
        } catch (DaoException e) {
            throw new InternalServiceException("UserService.register UserDao.create failed: " + e.getMessage(), e);
        }
    }

    public User findByEmail(String email) throws InternalServiceException, UserNotFoundException {
        try {
            String canonical = EmailUtil.canonicalize(email);
            var user = userDao.findByEmail(canonical);
            if (user.isEmpty()) {
                throw new UserNotFoundException("User not found");
            }
            return user.get();
        } catch (DaoException e) {
            throw new InternalServiceException("UserService.findByEmail UserDao.findByEmail failed", e);
        }
    }

    public Driver findDriverByEmail(String email) throws InternalServiceException, UserNotFoundException {
        User user = findByEmail(email);
        if (!user.isDriver()) {
            throw new UserNotFoundException("User must be a driver");
        }
        return (Driver) user;
    }

    public Rider findRiderByEmail(String email) throws InternalServiceException, UserNotFoundException {
        User user = findByEmail(email);
        if (!user.isRider()) {
            throw new UserNotFoundException("User must be a rider");
        }
        return (Rider) user;
    }

    public User findById(int id) throws InternalServiceException, UserNotFoundException {
        try {
            var user = userDao.findById(id);
            if (user.isEmpty()) {
                throw new UserNotFoundException("User not found");
            }
            return user.get();
        }
        catch (DaoException e) {
            throw new InternalServiceException("UserService.findById UserDao.findById failed", e);
        }
    }

    public Driver findDriverById(int id) throws InternalServiceException, UserNotFoundException {
        User user = findById(id);
        if (!user.isDriver()) {
            throw new UserNotFoundException("User must be a driver");
        }
        return (Driver) user;
    }

    public Rider findRiderById(int id) throws InternalServiceException, UserNotFoundException {
        User user = findById(id);
        if (!user.isRider()) {
            throw new UserNotFoundException("User must be a rider");
        }
        return (Rider) user;
    }
}
