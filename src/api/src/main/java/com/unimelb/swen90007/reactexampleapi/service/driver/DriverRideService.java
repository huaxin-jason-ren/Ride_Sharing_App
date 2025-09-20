package com.unimelb.swen90007.reactexampleapi.service.driver;

import com.unimelb.swen90007.reactexampleapi.dao.RideDao;
import com.unimelb.swen90007.reactexampleapi.service.ScheduleService;
import com.unimelb.swen90007.reactexampleapi.service.UserService;
import com.unimelb.swen90007.reactexampleapi.dao.exception.ActiveRideException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.Driver;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.model.Schedule;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideStateException;
import com.unimelb.swen90007.reactexampleapi.service.exception.DriverNotAvailableException;
import com.unimelb.swen90007.reactexampleapi.service.exception.InternalServiceException;
import com.unimelb.swen90007.reactexampleapi.service.exception.RideNotFoundException;
import com.unimelb.swen90007.reactexampleapi.service.exception.UserNotFoundException;

import java.util.List;
import java.util.Optional;

public class DriverRideService {
    private final RideDao rideDao;
    private final ScheduleService scheduleService;
    private final UserService userService;

    public DriverRideService(RideDao rides, ScheduleService schedules, UserService users) {     
        this.rideDao = rides; 
        this.scheduleService = schedules; 
        this.userService = users; 
    }

    public List<Ride> listAvailable(int driverId) throws InternalServiceException, UserNotFoundException {
        try {
            List<Ride> rides = rideDao.findAvailable();
            Driver driver = this.userService.findDriverById(driverId);
            Schedule schedule = scheduleService.findByDriverId(driverId);

            return rides.stream().filter(r -> driver.canSeeRide(schedule, r)).toList();
        } catch (DaoException e) {
            throw new InternalServiceException("DriverRideService.listAvailable RideDao.findAvailable failed", e);
        }
    }

    public Ride accept(int rideId, int driverId) throws DriverNotAvailableException, InvalidRideStateException, ActiveRideException, InternalServiceException, RideNotFoundException, UserNotFoundException {
        try {
            // Load ride, driver and schedule
            Ride ride = findById(rideId);
            Driver driver = this.userService.findDriverById(driverId);
            Schedule schedule = scheduleService.findByDriverId(driverId);

            // Accept the ride
            driver.acceptRide(schedule, ride);
            rideDao.assignDriver(rideId, driverId);

            return ride;
        } catch (DaoException e) {
            throw new InternalServiceException("DriverRideService.accept RideDao.assignDriver failed", e);
        }
    }

    public Optional<Ride> getCurrent(int driverId) throws InternalServiceException {
        try { 
            return rideDao.findCurrentForDriver(driverId); 
        }
        catch (DaoException e) { 
            throw new InternalServiceException("DriverRideService.getCurrent RideDao.findCurrentForDriver failed", e); 
        }
    }

    private Ride findById(int rideId) throws InternalServiceException, RideNotFoundException {
        try { 
            Optional<Ride> ride = rideDao.findById(rideId);
            if (ride.isEmpty()) {
                throw new RideNotFoundException("Ride not found: " + rideId);
            }
            return ride.get();
        }
        catch (DaoException e) { 
            throw new InternalServiceException("DriverRideService.getById RideDao.findById failed", e); 
        }
    }
}
