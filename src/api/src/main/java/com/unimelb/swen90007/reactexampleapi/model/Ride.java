package com.unimelb.swen90007.reactexampleapi.model;

import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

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
                Status status) {
        if (id < 0) throw new IllegalArgumentException("id cannot be negative");
        if (riderUserId <= 0) throw new IllegalArgumentException("Invalid rider id");
        if (driverUserId != null && driverUserId <= 0) throw new IllegalArgumentException("Invalid driver id");
        RideRules.validatePostcodes(pickupPostcode, dropPostcode);
        if (scheduledAt == null) throw new IllegalArgumentException("scheduledAt cannot be null");
        if (priceCents < 0) throw new IllegalArgumentException("priceCents must be non-negative");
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
    public static Ride toCreate(int riderUserId, String pickupPostcode, String dropPostcode,
                                Instant scheduledAt, int priceCents) {
        if (riderUserId <= 0) throw new IllegalArgumentException("Invalid rider id");
        RideRules.validatePostcodes(pickupPostcode, dropPostcode);
        return new Ride(0, riderUserId, null,
                pickupPostcode, dropPostcode,
                scheduledAt, priceCents, Status.REQUESTED);
    }

    // --- Domain behavior ---

    public void acceptByDriver(int driverUserId) {
        if (driverUserId <= 0) throw new IllegalArgumentException("Invalid driver id");
        requireTransition(Status.ACCEPTED);
        if (this.driverUserId != null) throw new IllegalStateException("Ride already has a driver");
        this.driverUserId = driverUserId;
        this.status = Status.ACCEPTED;
    }

    public void enroute(int rideID, int driverId) {
        if (!Integer.valueOf(driverId).equals(this.driverUserId)) throw new IllegalArgumentException("Driver mismatch");
        requireTransition(Status.ENROUTE);
        ensureDriverAssigned();
        this.status = Status.ENROUTE;
    }

    public void complete(int rideID, int driverId) {
        if (!Integer.valueOf(driverId).equals(this.driverUserId)) throw new IllegalArgumentException("Driver mismatch");
        requireTransition(Status.COMPLETED);
        ensureDriverAssigned();
        this.status = Status.COMPLETED;
    }

//    public void cancelByRider(int riderUserId) {
//        if (riderUserId != this.riderUserId) {
//            throw new IllegalArgumentException("Only the requesting rider can cancel");
//        }
//        requireTransition(Status.CANCELLED);
//        this.status = Status.CANCELLED;
//    }

    private void requireTransition(Status target) {
        if (!ALLOWED.getOrDefault(this.status, Set.of()).contains(target)) {
            throw new IllegalStateException("Invalid transition: " + status + " -> " + target);
        }
    }

    private void ensureDriverAssigned() {
        if (driverUserId == null) {
            throw new IllegalStateException("Driver must be assigned");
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

    public boolean isTerminal() {
        return status == Status.CANCELLED || status == Status.COMPLETED;
    }
}
