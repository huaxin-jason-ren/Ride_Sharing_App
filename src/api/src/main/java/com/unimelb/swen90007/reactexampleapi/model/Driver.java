package com.unimelb.swen90007.reactexampleapi.model;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

import com.unimelb.swen90007.reactexampleapi.dao.ScheduleDao;
import com.unimelb.swen90007.reactexampleapi.dao.RideDao;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideStateException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidUserException;
import com.unimelb.swen90007.reactexampleapi.service.exception.DriverNotAvailableException;

public class Driver extends User {
    private Schedule schedule;
    private Ride currentRide;
    private List<Ride> rides; // Foreign key mapping - list of all rides

    protected Driver(int id, String name,String email,String passwordHash, int version) throws InvalidUserException {
        super(id, name, email, passwordHash, Role.DRIVER, version);
    }

    public Schedule getSchedule(Connection conn) throws DaoException {
        if (schedule == null) {
            var optSchedule = ScheduleDao.getInstance().findByDriverId(conn, this.getId());
            if (optSchedule.isPresent()) {
                schedule = optSchedule.get();
            } else {
                schedule = Schedule.createBlank(this.getId());
            }
        }
        return schedule;
    }

    public Optional<Ride> getCurrentRide(Connection conn) throws DaoException {
        if (currentRide == null) {
            var ride = RideDao.getInstance().findCurrentForDriver(conn, this.getId());
            if (ride.isPresent()) {
                currentRide = ride.get();
            }
        }
        
        return Optional.ofNullable(currentRide);
    }

    public boolean canSeeRide(Connection conn, Ride ride) throws DaoException {
        return getSchedule(conn).isAvailable(ride.getScheduledAt());
    }

    public void acceptRide(Connection conn, Ride ride) throws DriverNotAvailableException, InvalidRideStateException, DaoException {
        if (!canSeeRide(conn, ride)) {
            throw new DriverNotAvailableException("Ride not within driver's availability");
        }
        
        ride.acceptByDriver(this.getId());
    }
    
    /**
     * Get all rides for this driver (foreign key mapping).
     * Uses lazy loading - only loads from database when first accessed.
     */
    public List<Ride> getRides(Connection conn) throws DaoException {
        if (rides == null) {
            rides = RideDao.getInstance().findByDriverId(conn, this.getId());
        }
        return rides;
    }
}
