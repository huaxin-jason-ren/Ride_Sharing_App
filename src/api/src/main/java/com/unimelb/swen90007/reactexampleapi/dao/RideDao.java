package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.*;

import java.util.List;
import java.util.Optional;

public interface RideDao {
    Ride insert(Ride ride) throws DaoException;
    Optional<Ride> findById(int id) throws DaoException;
    Optional<Ride> findCurrentForRider(int riderId) throws DaoException;
    Optional<Ride> findCurrentForDriver(int driverId) throws DaoException;
    List<Ride> findAvailable() throws DaoException;                 // REQUESTED & no driver
    void assignDriver(int rideId, int driverUserId) throws DaoException; // set driver + ACCEPTED
    void markEnroute(int rideId, int driverUserId) throws DaoException;
    void markCompleted(int rideId, int driverUserId) throws DaoException;
    void save(Ride ride) throws DaoException; // Save/update existing ride
}

