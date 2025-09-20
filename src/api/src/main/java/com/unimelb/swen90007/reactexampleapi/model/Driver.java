package com.unimelb.swen90007.reactexampleapi.model;

import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideStateException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidUserException;
import com.unimelb.swen90007.reactexampleapi.service.exception.DriverNotAvailableException;

public class Driver extends User {
    protected Driver(int id, String name,String email,String passwordHash) throws InvalidUserException {
        super(id, name, email, passwordHash, Role.DRIVER);
    }

    public boolean canSeeRide(Schedule schedule, Ride ride) {
        return schedule.isAvailable(ride.getScheduledAt());
    }

    public void acceptRide(Schedule schedule, Ride ride) throws DriverNotAvailableException, InvalidRideStateException {
        if (!canSeeRide(schedule, ride)) {
            throw new DriverNotAvailableException("Ride not within driver's availability");
        }
        
        ride.acceptByDriver(this.getId());
    }
}
