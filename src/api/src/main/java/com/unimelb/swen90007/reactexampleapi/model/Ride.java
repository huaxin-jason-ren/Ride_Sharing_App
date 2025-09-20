package com.unimelb.swen90007.reactexampleapi.model;

import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidPostcodeException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideStateException;

public class Ride {
    public enum Status { REQUESTED, ACCEPTED, ENROUTE, COMPLETED, CANCELLED }
    private final int id;
    private final int riderUserId;
    private Integer driverUserId; // nullable until accepted
    private final String pickupPostcode;
    private final String dropPostcode;
    private final Instant scheduledAt;
    private final int priceCents;
    private Status status;

    // Allowed state transitions
    private static final Map<Status, Set<Status>> ALLOWED = new EnumMap<>(Status.class);
    static {
        ALLOWED.put(Status.REQUESTED, EnumSet.of(Status.ACCEPTED, Status.CANCELLED));
        ALLOWED.put(Status.ACCEPTED,  EnumSet.of(Status.ENROUTE));
        ALLOWED.put(Status.ENROUTE,   EnumSet.of(Status.COMPLETED));
        ALLOWED.put(Status.COMPLETED, EnumSet.noneOf(Status.class));
        ALLOWED.put(Status.CANCELLED, EnumSet.noneOf(Status.class));
    }

    // constructor for DB-loaded rides
    public Ride(int id, int riderUserId, Integer driverUserId,
                String pickupPostcode, String dropPostcode,
                Instant scheduledAt, int priceCents,
                Status status) throws InvalidRideException, InvalidPostcodeException {
        RideRules.validatePostcode(pickupPostcode);
        RideRules.validatePostcode(dropPostcode);
        if (scheduledAt == null) throw new InvalidRideException("scheduledAt cannot be null");
        if (priceCents < 0) throw new InvalidRideException("priceCents must be non-negative");
        
        this.id = id;
        this.riderUserId = riderUserId;
        this.driverUserId = driverUserId;
        this.pickupPostcode = pickupPostcode;
        this.dropPostcode = dropPostcode;
        this.scheduledAt = scheduledAt;
        this.priceCents = priceCents;
        this.status = status;
    }

    // factory for creating a new ride
    public static Ride create(int riderUserId, String pickupPostcode, String dropPostcode,
                                Instant scheduledAt, int priceCents) throws InvalidRideException, InvalidPostcodeException {
        return new Ride(0, riderUserId, null,
                pickupPostcode, dropPostcode,
                scheduledAt, priceCents, Status.REQUESTED);
    }

    // --- Domain behavior ---

    public void acceptByDriver(int driverUserId) throws InvalidRideStateException {
        if (this.driverUserId != null) {
            throw new InvalidRideStateException("Ride already has a driver");
        }
        canTransitOrFail(Status.ACCEPTED);

        this.driverUserId = driverUserId;
        this.status = Status.ACCEPTED;
    }

    public void enroute(int driverId) throws InvalidRideStateException {
        if (!Integer.valueOf(driverId).equals(this.driverUserId)) {
            throw new InvalidRideStateException("Driver mismatch");
        }
        canTransitOrFail(Status.ENROUTE);
        driverAssignedOrFail();

        this.status = Status.ENROUTE;
    }

    public void complete(int rideID, int driverId) throws InvalidRideStateException {
        if (!Integer.valueOf(driverId).equals(this.driverUserId)) {
            throw new InvalidRideStateException("Driver mismatch");
        }
        canTransitOrFail(Status.COMPLETED);
        driverAssignedOrFail();

        this.status = Status.COMPLETED;
    }

    private void canTransitOrFail(Status target) throws InvalidRideStateException {
        if (!ALLOWED.getOrDefault(this.status, Set.of()).contains(target)) {
            throw new InvalidRideStateException("Invalid transition: " + status + " -> " + target);
        }
    }

    private void driverAssignedOrFail() throws InvalidRideStateException {
        if (driverUserId == null) {
            throw new InvalidRideStateException("Driver must be assigned");
        }
    }

    // --- Getters only ---
    public int getId() { return id; }
    public int getRiderUserId() { return riderUserId; }
    public Integer getDriverUserId() { return driverUserId; }
    public String getPickupPostcode() { return pickupPostcode; }
    public String getDropPostcode() { return dropPostcode; }
    public Instant getScheduledAt() { return scheduledAt; }
    public int getPriceCents() { return priceCents; }
    public Status getStatus() { return status; }
}
