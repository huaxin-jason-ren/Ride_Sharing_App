package com.unimelb.swen90007.reactexampleapi.service.driver;

import com.unimelb.swen90007.reactexampleapi.dao.RideDao;
import com.unimelb.swen90007.reactexampleapi.dao.exception.ConflictDaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.service.ConflictException;

import java.util.List;
import java.util.Optional;

public class DriverRideService {
    private final RideDao rides;

    public DriverRideService(RideDao rides) { this.rides = rides; }

    public List<Ride> listAvailable() {
        try { return rides.findAvailable(); }
        catch (DaoException e) { throw new RuntimeException("listAvailable failed", e); }
    }

    public Ride accept(int rideId, int driverId) {
        // domain check uses Ride entity after we fetch it
        Ride r = getById(rideId);
        r.acceptByDriver(driverId);
        try {
            rides.assignDriver(rideId, driverId);
        } catch (ConflictDaoException e) {
            throw new ConflictException("Ride not in REQUESTED or already assigned", e);
        } catch (DaoException e) {
            throw new RuntimeException("accept failed", e);
        }
        return getById(rideId);
    }

    public Optional<Ride> getCurrent(int driverId) {
        try { return rides.findCurrentForDriver(driverId); }
        catch (DaoException e) { throw new RuntimeException("getCurrent failed", e); }
    }

    private Ride getById(int rideId) {
        try { return rides.findById(rideId).orElseThrow(() -> new IllegalArgumentException("Ride not found: " + rideId)); }
        catch (DaoException e) { throw new RuntimeException("getById failed", e); }
    }
}
