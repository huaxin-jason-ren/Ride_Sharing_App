package com.unimelb.swen90007.reactexampleapi.service;

import java.sql.Connection;

import com.unimelb.swen90007.reactexampleapi.dao.EagerLoadOption;
import com.unimelb.swen90007.reactexampleapi.dao.UnitOfWork;
import com.unimelb.swen90007.reactexampleapi.dao.UserDao;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DuplicateException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.VersionMismatchedException;
import com.unimelb.swen90007.reactexampleapi.model.Driver;
import com.unimelb.swen90007.reactexampleapi.model.Schedule;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidTimeRangeException;
import com.unimelb.swen90007.reactexampleapi.service.exception.InternalServiceException;
import com.unimelb.swen90007.reactexampleapi.service.exception.UserNotFoundException;


/**
 * Domain Service for managing Schedules.
 *
 * This class belongs in the "model" layer because it contains core business
 * logic related to the Schedule domain (e.g., adding, removing, and clearing
 * timeslots for a driver).
 *
 * - It is NOT part of the DAO layer: DAOs are only responsible for persisting
 *   and retrieving data, without any business rules.
 *
 * - It is NOT part of the API layer: API classes handle HTTP requests and
 *   responses, but should delegate business rules to services like this.
 *
 * Instead, this service sits in the domain/model layer and orchestrates
 * operations on Schedule entities, while delegating persistence concerns
 * to the DAO.
 */

public class ScheduleService {
    public Schedule findByDriverId(int driverId) throws InternalServiceException, UserNotFoundException {
        try {
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();

            Driver driver = findDriverById(conn, driverId);
            
            // Schedule is now eagerly loaded in the DAO
            Schedule schedule = driver.getSchedule();

            UnitOfWork.commit();
            return schedule;
        }
        catch (DuplicateException | VersionMismatchedException | DaoException e) {
            throw new InternalServiceException("ScheduleService.findByDriverId ScheduleDao.findByDriverId failed", e);
        }
        finally {
            UnitOfWork.end();
        }
    }

    public Schedule addTimeslots(int driverId, int day, int sh, int sm, int eh, int em)
            throws InvalidTimeRangeException, InternalServiceException, VersionMismatchedException, UserNotFoundException {

        try {
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();

            Driver driver = findDriverById(conn, driverId);
            
            // Schedule is now eagerly loaded in the DAO
            Schedule schedule = driver.getSchedule();
            
            schedule.addTimeslots(day, sh, sm, eh, em);

            UnitOfWork.commit();
            return schedule;
        }
        catch (DuplicateException | DaoException e) {
            throw new InternalServiceException("ScheduleService.addTimeslots ScheduleDao.addTimeslots failed", e);
        } 
        finally {
            UnitOfWork.end();
        }
    }

    public Schedule clear(int driverId) throws InternalServiceException, VersionMismatchedException, UserNotFoundException {
        try {
            UnitOfWork.start();
            Connection conn = UnitOfWork.getConnection();

            Driver driver = findDriverById(conn, driverId);
            
            // Schedule is now eagerly loaded in the DAO
            Schedule schedule = driver.getSchedule();
            
            schedule.clear();

            UnitOfWork.commit();
            return schedule;
        }
        catch (DuplicateException | DaoException e) {
            throw new InternalServiceException("ScheduleService.addTimeslots ScheduleDao.addTimeslots failed", e);
        } 
        finally {
            UnitOfWork.end();
        }
    }

    private Driver findDriverById(Connection conn, int driverId) throws UserNotFoundException, DaoException {
        // Load driver with wallet and schedule using flexible eager loading
        var user = UserDao.getInstance().findById(conn, driverId, 
            EagerLoadOption.WALLET, EagerLoadOption.SCHEDULE);
        if (user.isEmpty() || !user.get().isDriver()) {
            throw new UserNotFoundException("User not found");
        }
        return (Driver) user.get();
    }
}

