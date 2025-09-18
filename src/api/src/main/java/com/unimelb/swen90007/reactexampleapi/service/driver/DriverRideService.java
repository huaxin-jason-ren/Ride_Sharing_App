package com.unimelb.swen90007.reactexampleapi.service.driver;

import com.unimelb.swen90007.reactexampleapi.dao.RideDao;
import com.unimelb.swen90007.reactexampleapi.service.ScheduleService;
import com.unimelb.swen90007.reactexampleapi.service.WalletService;
import com.unimelb.swen90007.reactexampleapi.dao.exception.ConflictDaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.service.ConflictException;

import java.util.List;
import java.util.Optional;

public class DriverRideService {
    private final RideDao rides;
    private final ScheduleService schedules;
    private final WalletService wallets;

    public DriverRideService(RideDao rides, ScheduleService schedules, WalletService wallets) { this.rides = rides; this.schedules = schedules; this.wallets = wallets; }

    public List<Ride> listAvailable(int driverId) {
        try {
            List<Ride> all = rides.findAvailable();
            return all.stream().filter(r -> schedules.isWithinAvailabilityOrUnrestricted(driverId, r.getScheduledAt())).toList();
        }
        catch (DaoException e) { throw new RuntimeException("listAvailable failed", e); }
    }

    public Ride accept(int rideId, int driverId) {
        // Check schedule window if configured
        Ride r = getById(rideId);
        boolean within = schedules.isWithinAvailabilityOrUnrestricted(driverId, r.getScheduledAt());
        if (!within) {
            throw new ConflictException("Ride not within driver's availability");
        }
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

    public Ride enroute(int rideId, int driverId) {
        Ride ride = getById(rideId);
        ride.enroute(rideId, driverId); // Domain validation + state change
        try { 
            rides.save(ride); // Save the modified domain object
        } catch (DaoException e) { 
            throw new RuntimeException("enroute failed", e); 
        } 
        return ride;
    }

    public Ride complete(int rideId, int driverId) {
        Ride ride = getById(rideId);
        ride.complete(rideId, driverId); // Domain validation + state change
        try {
            rides.save(ride); // Save the modified domain object
        } catch (DaoException e) {
            throw new RuntimeException("complete failed", e);
        }
        
        // Payment on completion: debit rider, credit driver
        int riderId = ride.getRiderUserId();
        int fare = ride.getPriceCents();
        
        wallets.ensureWallet(riderId);
        wallets.ensureWallet(driverId);
        
        boolean debited = wallets.debitIfEnough(riderId, fare);
        if (!debited) {
            // TODO: Handle insufficient funds - maybe mark ride as payment failed
            throw new RuntimeException("Rider has insufficient funds for completed ride");
        }
        wallets.credit(driverId, fare);
        
        return ride;
    }

    private Ride getById(int rideId) {
        try { return rides.findById(rideId).orElseThrow(() -> new IllegalArgumentException("Ride not found: " + rideId)); }
        catch (DaoException e) { throw new RuntimeException("getById failed", e); }
    }

    // schedule logic centralized in ScheduleService
}
