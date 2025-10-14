package com.unimelb.swen90007.reactexampleapi.service;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateEmailException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.VersionMismatchedException;

import java.sql.Connection;

import com.unimelb.swen90007.reactexampleapi.dao.EagerLoadOption;
import com.unimelb.swen90007.reactexampleapi.dao.UnitOfWork;
import com.unimelb.swen90007.reactexampleapi.dao.UserDao;
import com.unimelb.swen90007.reactexampleapi.model.*;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidUserException;
import com.unimelb.swen90007.reactexampleapi.util.EmailUtil;
import com.unimelb.swen90007.reactexampleapi.service.exception.InternalServiceException;
import com.unimelb.swen90007.reactexampleapi.service.exception.UserNotFoundException;

public class UserService {
    public UserService() {
    }

    public User register(String name, String email, String rawPassword, User.Role role) throws InvalidUserException, InternalServiceException, DuplicateEmailException {
        try {
            UnitOfWork.start();

            User newUser = User.create(name, email, rawPassword, role);

            UnitOfWork.commit();

            // After user id is available, create initial related records
            try {
                UnitOfWork.start();
                // Persist a zero-balance wallet for every user
                Wallet.create(newUser.getId());
                // Persist a blank schedule only for drivers
                if (newUser.isDriver()) {
                    Schedule.createBlank(newUser.getId());
                }
                UnitOfWork.commit();
            } catch (DuplicateException | VersionMismatchedException | DaoException e) {
                throw new InternalServiceException("UserService.register related record creation failed: " + e.getMessage(), e);
            } finally {
                UnitOfWork.end();
            }

            return newUser;
        } catch (DuplicateException e) {
            throw new DuplicateEmailException("Email already exists", e);
        } catch (VersionMismatchedException | DaoException e) {
            throw new InternalServiceException("UserService.register UserDao.create failed: " + e.getMessage(), e);
        } finally {
            UnitOfWork.end();
        }
    }

    public User findByEmail(String email) throws InternalServiceException, UserNotFoundException {
        try {
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();

            String canonical = EmailUtil.canonicalize(email);
            // Load user with wallet and schedule for drivers
            var user = UserDao.getInstance().findByEmail(conn, canonical, 
                EagerLoadOption.WALLET, EagerLoadOption.SCHEDULE);

            UnitOfWork.commit();

            if (user.isEmpty()) {
                throw new UserNotFoundException("User not found");
            }

            return user.get();
        } catch (DuplicateException | VersionMismatchedException | DaoException e) {
            throw new InternalServiceException("UserService.findByEmail UserDao.findByEmail failed", e);
        } finally {
            UnitOfWork.end();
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
}
