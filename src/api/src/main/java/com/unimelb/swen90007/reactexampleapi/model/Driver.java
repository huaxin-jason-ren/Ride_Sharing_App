package com.unimelb.swen90007.reactexampleapi.model;

import java.util.List;
import java.util.Optional;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideStateException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidUserException;
import com.unimelb.swen90007.reactexampleapi.service.exception.DriverNotAvailableException;

public class Driver extends User {
    private Schedule schedule;
    private Ride currentRide;

    protected Driver(int id, String name,String email,String passwordHash, int version) throws InvalidUserException {
        super(id, name, email, passwordHash, Role.DRIVER, version);
    }

    // Schedule should be loaded by service layer and passed to domain methods
    public void setSchedule(Schedule schedule) {
        this.schedule = schedule;
    }
    
    public Schedule getSchedule() {
        return schedule;
    }

    // Current ride should be loaded by service layer and passed to domain methods
    public void setCurrentRide(Ride ride) {
        this.currentRide = ride;
    }
    
    public Optional<Ride> getCurrentRide() {
        return Optional.ofNullable(currentRide);
    }

    public boolean canSeeRide(Ride ride) {
        return getSchedule().isAvailable(ride.getScheduledAt());
    }

    public void acceptRide(Ride ride) throws DriverNotAvailableException, InvalidRideStateException {
        if (!canSeeRide(ride)) {
            throw new DriverNotAvailableException("Ride not within driver's availability");
        }
        
        ride.acceptByDriver(this);
    }
    
}
