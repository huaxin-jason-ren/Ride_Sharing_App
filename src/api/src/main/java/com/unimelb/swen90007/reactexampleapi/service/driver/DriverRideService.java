package com.unimelb.swen90007.reactexampleapi.service.driver;

import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.service.RideService;

import java.util.List;
import java.util.Optional;

public class DriverRideService {
    private final RideService rides;

    public DriverRideService(RideService rides) { this.rides = rides; }

    public List<Ride> listAvailable() { return rides.listAvailable(); }

    public Ride accept(int rideId, int driverId) {
        rides.acceptRide(rideId, driverId);
        return rides.getById(rideId);
    }

    public Optional<Ride> getCurrent(int driverId) { return rides.getCurrentForDriver(driverId); }
}
