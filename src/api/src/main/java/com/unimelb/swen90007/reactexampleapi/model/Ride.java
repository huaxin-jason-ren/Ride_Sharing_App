package com.unimelb.swen90007.reactexampleapi.model;

import java.sql.Connection;
import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.unimelb.swen90007.reactexampleapi.dao.UnitOfWork;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidPostcodeException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideException;
import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidRideStateException;

public class Ride {
    public enum Status { REQUESTED, ACCEPTED, ENROUTE, COMPLETED, CANCELLED }
    private int id;
    private final Rider rider;
    private Driver driver;
    private final String pickupPostcode;
    private final String dropPostcode;
    private final Instant scheduledAt;
    private final int priceCents;
    private Status status;
    private int version;
    private PaymentRecord paymentRecord;

    // Allowed state transitions
    private static final Map<Status, Set<Status>> ALLOWED = new EnumMap<>(Status.class);
    static {
        ALLOWED.put(Status.REQUESTED, EnumSet.of(Status.ACCEPTED, Status.CANCELLED));
        ALLOWED.put(Status.ACCEPTED,  EnumSet.of(Status.ENROUTE));
        ALLOWED.put(Status.ENROUTE,   EnumSet.of(Status.COMPLETED));
        ALLOWED.put(Status.COMPLETED, EnumSet.noneOf(Status.class));
        ALLOWED.put(Status.CANCELLED, EnumSet.noneOf(Status.class));
    }

    // constructor for DB-loaded rides with eager loaded objects
    public Ride(int id, Rider rider, Driver driver,
                String pickupPostcode, String dropPostcode,
                Instant scheduledAt, int priceCents,
                Status status, int version) throws InvalidRideException, InvalidPostcodeException {
        RideRules.validatePostcode(pickupPostcode);
        RideRules.validatePostcode(dropPostcode);
        if (scheduledAt == null) throw new InvalidRideException("scheduledAt cannot be null");
        if (priceCents < 0) throw new InvalidRideException("priceCents must be non-negative");
        if (rider == null) throw new InvalidRideException("rider cannot be null");
        
        this.id = id;
        this.rider = rider;
        this.driver = driver;
        this.pickupPostcode = pickupPostcode;
        this.dropPostcode = dropPostcode;
        this.scheduledAt = scheduledAt;
        this.priceCents = priceCents;
        this.status = status;
        this.version = version;
    }

    // factory for creating a new ride with rider object
    public static Ride create(Rider rider, String pickupPostcode, String dropPostcode,
                                Instant scheduledAt, int priceCents) throws InvalidRideException, InvalidPostcodeException {
        Ride ride = new Ride(0, rider, null,
                pickupPostcode, dropPostcode,
                scheduledAt, priceCents, Status.REQUESTED, 1);
                
        UnitOfWork.registerNew(ride);
        return ride;
    }

    // --- Domain behavior ---

    public void acceptByDriver(Driver driver) throws InvalidRideStateException {
        if (this.driver != null) {
            throw new InvalidRideStateException("Ride already has a driver");
        }
        canTransitOrFail(Status.ACCEPTED);

        this.driver = driver;
        this.status = Status.ACCEPTED;

        UnitOfWork.registerDirty(this);
    }

    public void enroute(Driver driver) throws InvalidRideStateException {
        if (this.driver == null || driver.getId() != this.driver.getId()) {
            throw new InvalidRideStateException("Driver mismatch");
        }
        canTransitOrFail(Status.ENROUTE);
        driverAssignedOrFail();

        this.status = Status.ENROUTE;

        UnitOfWork.registerDirty(this);
    }

    public void cancel(Rider rider) throws InvalidRideStateException {
        if (this.rider == null || rider.getId() != this.rider.getId()) {
            throw new InvalidRideStateException("Rider mismatch");
        }
        canTransitOrFail(Status.CANCELLED);
        this.status = Status.CANCELLED;
        UnitOfWork.registerDirty(this);

    }


    public void complete(Driver driver) throws InvalidRideStateException {
        if (this.driver == null || driver.getId() != this.driver.getId()) {
            throw new InvalidRideStateException("Driver mismatch");
        }
        canTransitOrFail(Status.COMPLETED);
        driverAssignedOrFail();

        this.status = Status.COMPLETED;

        UnitOfWork.registerDirty(this);
    }

    private void canTransitOrFail(Status target) throws InvalidRideStateException {
        if (!ALLOWED.getOrDefault(this.status, Set.of()).contains(target)) {
            throw new InvalidRideStateException("Invalid transition: " + status + " -> " + target);
        }
    }

    private void driverAssignedOrFail() throws InvalidRideStateException {
        if (driver == null) {
            throw new InvalidRideStateException("Driver must be assigned");
        }
    }

    // --- Getters only ---
    public int getId() { return id; }
    public Rider getRider() { return rider; }
    public Driver getDriver() { return driver; }
    public String getPickupPostcode() { return pickupPostcode; }
    public String getDropPostcode() { return dropPostcode; }
    public Instant getScheduledAt() { return scheduledAt; }
    public int getPriceCents() { return priceCents; }
    public Status getStatus() { return status; }
    public int getVersion() { return version; }

    public void setId(int id) { this.id = id; }
    public PaymentRecord getPaymentRecord() {
        return paymentRecord;
    }

    public void setPaymentRecord(PaymentRecord record) {
        this.paymentRecord = record;
    }



    /**
     * Get the payment record for this ride .
     * Returns null if no payment record exists (ride not completed).
     */
    // public PaymentRecord getPaymentRecord(Connection conn) throws DaoException {
    //     if (paymentRecord == null) {
    //         List<PaymentRecord> records = PaymentRecordDao.getInstance().findByRideId(conn, this.id);
    //         if (!records.isEmpty()) {
    //             paymentRecord = records.get(0); // Should only be one payment per ride
    //         }
    //     }
    //     return paymentRecord;
    // }
}
