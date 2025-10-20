package com.unimelb.swen90007.reactexampleapi.dao;

import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.*;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface RideDao extends DaoInterface<Ride> {
    public static RideDao getInstance() {
        return PostgresRideDao.getInstance();
    }

    Optional<Ride> findById(Connection conn, int id) throws DaoException;    
    Optional<Ride> findCurrentForRider(Connection conn, int riderId) throws DaoException;
    Optional<Ride> findCurrentForDriver(Connection conn, int driverId) throws DaoException;
    List<Ride> findAvailable(Connection conn) throws DaoException;
    List<Ride> findByRiderId(Connection conn, int riderId) throws DaoException;
    List<Ride> findByDriverId(Connection conn, int driverId) throws DaoException;
    List<Ride> findRiderHistoryWithPayment(Connection conn, int riderId) throws DaoException;
    List<Ride> findDriverHistoryWithPayment(Connection conn, int driverId) throws DaoException;

}

