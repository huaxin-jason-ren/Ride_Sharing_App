package com.unimelb.swen90007.reactexampleapi.model;

import java.time.Instant;

import com.unimelb.swen90007.reactexampleapi.dao.UnitOfWork;

/**
 * PaymentRecord model representing a payment transaction for a completed ride.
 * Records the payment from rider to driver when a ride is completed.
 */
public class PaymentRecord {
    private int id;
    private final int rideId;
    private final Instant paymentTimestamp;
    private final int amountCents;
    private int version;

    // Constructor for database-loaded records
    public PaymentRecord(int id, int rideId, Instant paymentTimestamp, int amountCents, int version) {
        if (rideId <= 0) throw new IllegalArgumentException("rideId must be positive");
        if (paymentTimestamp == null) throw new IllegalArgumentException("paymentTimestamp cannot be null");
        if (amountCents < 0) throw new IllegalArgumentException("amountCents must be non-negative");

        this.id = id;
        this.rideId = rideId;
        this.paymentTimestamp = paymentTimestamp;
        this.amountCents = amountCents;
        this.version = version;
    }

    // Factory method for creating new payment records
    public static PaymentRecord create(int rideId, int amountCents) {
        PaymentRecord record = new PaymentRecord(0, rideId, Instant.now(), amountCents, 1);
        UnitOfWork.registerNew(record);
        return record;
    }

    // Getters
    public int getId() { return id; }
    public int getRideId() { return rideId; }
    public Instant getPaymentTimestamp() { return paymentTimestamp; }
    public int getAmountCents() { return amountCents; }
    public int getVersion() { return version; }

    // Setter for ID (used by DAO after insert)
    public void setId(int id) { this.id = id; }
}
