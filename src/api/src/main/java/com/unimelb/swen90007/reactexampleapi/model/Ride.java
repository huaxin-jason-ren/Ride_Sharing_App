package com.unimelb.swen90007.reactexampleapi.model;

import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public class Ride {
    private final int id;
    private final int riderUserId;
    private Integer driverUserId; // nullable until accepted
    private final String pickupPostcode;
    private final String dropPostcode;
    private final Instant scheduledAt;
    private final int priceCents;
    private final String currency;
    private RideStatus status;

    // Allowed state transitions
    private static final Map<RideStatus, Set<RideStatus>> ALLOWED = new EnumMap<>(RideStatus.class);
    static {
        ALLOWED.put(RideStatus.REQUESTED, EnumSet.of(RideStatus.ACCEPTED, RideStatus.CANCELLED));
        ALLOWED.put(RideStatus.ACCEPTED,  EnumSet.of(RideStatus.ENROUTE));
        ALLOWED.put(RideStatus.ENROUTE,   EnumSet.of(RideStatus.COMPLETED));
        ALLOWED.put(RideStatus.COMPLETED, EnumSet.noneOf(RideStatus.class));
        ALLOWED.put(RideStatus.CANCELLED, EnumSet.noneOf(RideStatus.class));
    }

    // constructor for DB-loaded rides
    public Ride(int id, int riderUserId, Integer driverUserId,
                String pickupPostcode, String dropPostcode,
                Instant scheduledAt, int priceCents, String currency,
                RideStatus status) {
        this.id = id;
        this.riderUserId = riderUserId;
        this.driverUserId = driverUserId;
        this.pickupPostcode = pickupPostcode;
        this.dropPostcode = dropPostcode;
        this.scheduledAt = scheduledAt;
        this.priceCents = priceCents;
        this.currency = currency;
        this.status = status;
    }

    // factory for creating a new ride
    public static Ride toCreate(int riderUserId, String pickupPostcode, String dropPostcode,
                                Instant scheduledAt, int priceCents, String currency) {
        return new Ride(0, riderUserId, null,
                pickupPostcode.trim(), dropPostcode.trim(),
                scheduledAt, priceCents, currency, RideStatus.REQUESTED);
    }

    // --- Domain behavior ---

    public void acceptByDriver(int driverUserId) {
        requireTransition(RideStatus.ACCEPTED);
        if (this.driverUserId != null) throw new IllegalStateException("Ride already has a driver");
        this.driverUserId = driverUserId;
        this.status = RideStatus.ACCEPTED;
    }

    public void begin() {
        requireTransition(RideStatus.ENROUTE);
        ensureDriverAssigned();
        this.status = RideStatus.ENROUTE;
    }

    public void complete() {
        requireTransition(RideStatus.COMPLETED);
        ensureDriverAssigned();
        this.status = RideStatus.COMPLETED;
    }

    public void cancelByRider(int riderUserId) {
        if (riderUserId != this.riderUserId) {
            throw new IllegalArgumentException("Only the requesting rider can cancel");
        }
        requireTransition(RideStatus.CANCELLED);
        this.status = RideStatus.CANCELLED;
    }

    private void requireTransition(RideStatus target) {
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
    public String getCurrency() { return currency; }
    public RideStatus getStatus() { return status; }

    public boolean isTerminal() {
        return status == RideStatus.CANCELLED || status == RideStatus.COMPLETED;
    }
}
