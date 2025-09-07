package com.unimelb.swen90007.reactexampleapi.model;

import java.time.Instant;

public class Ride {
    private final int id;
    private final int riderUserId;
    private Integer driverUserId; // nullable until accepted
    private final String pickupPostcode;
    private final String dropPostcode;
    private final Instant scheduledAt;
    private final int priceCents;
    private final String currency;
    private final double distanceKm;
    private RideStatus status;

    // constructor for rows loaded from DB
    public Ride(int id, int riderUserId, Integer driverUserId,
                String pickupPostcode, String dropPostcode,
                Instant scheduledAt, int priceCents, String currency,
                double distanceKm, RideStatus status) {
        this.id = id;
        this.riderUserId = riderUserId;
        this.driverUserId = driverUserId;
        this.pickupPostcode = pickupPostcode;
        this.dropPostcode = dropPostcode;
        this.scheduledAt = scheduledAt;
        this.priceCents = priceCents;
        this.currency = currency;
        this.distanceKm = distanceKm;
        this.status = status;
    }

    // factory for “to create”
    public static Ride toCreate(int riderUserId, String pickupPostcode, String dropPostcode,
                                Instant scheduledAt, int priceCents, String currency, double distanceKm) {
        return new Ride(0, riderUserId, null, pickupPostcode, dropPostcode,
                scheduledAt, priceCents, currency, distanceKm, RideStatus.REQUESTED);
    }

    // getters
    public int getId() { return id; }
    public int getRiderUserId() { return riderUserId; }
    public Integer getDriverUserId() { return driverUserId; }
    public String getPickupPostcode() { return pickupPostcode; }
    public String getDropPostcode() { return dropPostcode; }
    public Instant getScheduledAt() { return scheduledAt; }
    public int getPriceCents() { return priceCents; }
    public String getCurrency() { return currency; }
    public double getDistanceKm() { return distanceKm; }
    public RideStatus getStatus() { return status; }

    // mutable after creation
    public void setDriverUserId(Integer driverUserId) { this.driverUserId = driverUserId; }
    public void setStatus(RideStatus status) { this.status = status; }
}
