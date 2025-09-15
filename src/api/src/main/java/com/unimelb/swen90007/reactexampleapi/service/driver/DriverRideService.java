package com.unimelb.swen90007.reactexampleapi.service.driver;

import com.unimelb.swen90007.reactexampleapi.dao.RideDao;
import com.unimelb.swen90007.reactexampleapi.dao.ScheduleDao;
import com.unimelb.swen90007.reactexampleapi.dao.WalletDao;
import com.unimelb.swen90007.reactexampleapi.dao.exception.ConflictDaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.model.Schedule;
import com.unimelb.swen90007.reactexampleapi.service.ConflictException;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

public class DriverRideService {
    private final RideDao rides;
    private final ScheduleDao schedules;
    private final WalletDao wallets;

    public DriverRideService(RideDao rides, ScheduleDao schedules, WalletDao wallets) { this.rides = rides; this.schedules = schedules; this.wallets = wallets; }

    public List<Ride> listAvailable(int driverId) {
        try {
            List<Ride> all = rides.findAvailable();
            Optional<Schedule> s = schedules.findByDriverId(driverId);
            if (s.isEmpty()) return all; // optional schedule: no restriction
            Schedule schedule = s.get();
            return all.stream()
                    .filter(r -> isWithinAvailability(schedule, r.getScheduledAt()))
                    .toList();
        }
        catch (DaoException e) { throw new RuntimeException("listAvailable failed", e); }
    }

    public Ride accept(int rideId, int driverId) {
        // Check schedule window if configured
        Ride r = getById(rideId);
        Optional<Schedule> s = schedules.findByDriverId(driverId);
        if (s.isPresent() && !isWithinAvailability(s.get(), r.getScheduledAt())) {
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
        Ride r = getById(rideId);
        if (!Integer.valueOf(driverId).equals(r.getDriverUserId())) throw new IllegalArgumentException("Driver mismatch");
        try { rides.markEnroute(rideId, driverId); }
        catch (DaoException e) { throw new RuntimeException("enroute failed", e); }
        return getById(rideId);
    }

    public Ride complete(int rideId, int driverId) {
        Ride before = getById(rideId);
        if (!Integer.valueOf(driverId).equals(before.getDriverUserId())) throw new IllegalArgumentException("Driver mismatch");
        try {
            rides.markCompleted(rideId, driverId);
        } catch (DaoException e) {
            throw new RuntimeException("complete failed", e);
        }
        Ride after = getById(rideId);
        // credit driver wallet with fare on completion
        try { wallets.ensure(driverId); wallets.credit(driverId, after.getPriceCents()); }
        catch (DaoException e) { throw new RuntimeException("wallet credit failed", e); }
        return after;
    }

    private Ride getById(int rideId) {
        try { return rides.findById(rideId).orElseThrow(() -> new IllegalArgumentException("Ride not found: " + rideId)); }
        catch (DaoException e) { throw new RuntimeException("getById failed", e); }
    }

    private boolean isWithinAvailability(Schedule schedule, Instant when) {
        ZonedDateTime z = when.atZone(ZoneId.systemDefault());
        int day = z.getDayOfWeek().getValue(); // 1=Mon .. 7=Sun
        int hour = z.getHour();
        int minute = z.getMinute() < 30 ? 0 : 30; // snap to slot
        try {
            return schedule.isAvailable(day, hour, minute);
        } catch (Exception e) {
            return false;
        }
    }
}
