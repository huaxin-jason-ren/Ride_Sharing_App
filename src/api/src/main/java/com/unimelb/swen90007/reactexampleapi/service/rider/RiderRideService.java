package com.unimelb.swen90007.reactexampleapi.service.rider;

import com.unimelb.swen90007.reactexampleapi.dao.RideDao;
import com.unimelb.swen90007.reactexampleapi.dao.WalletDao;
import com.unimelb.swen90007.reactexampleapi.dao.exception.ConflictDaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.Quote;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.service.ConflictException;

import java.util.Optional;

public class RiderRideService {
    private final RideDao rides;
    private final WalletDao wallets;

    public RiderRideService(RideDao rides, WalletDao wallets) { this.rides = rides; this.wallets = wallets; }

    /** Quote using backend time (now). */
    public Quote quoteImmediate(String pickupPostcode, String dropPostcode) {
        return Quote.ofImmediate(pickupPostcode, dropPostcode);
    }

    /** Request ride using backend time (now). */
    public Ride requestRideNow(int riderId, String pickupPostcode, String dropPostcode,
                               Integer expectedPriceCents) {
        var when = java.time.Clock.systemUTC().instant();
        var q = Quote.ofImmediate(pickupPostcode, dropPostcode); // no time validation
        if (expectedPriceCents != null && expectedPriceCents.intValue() != q.priceCents) {
            throw new ConflictException("Quote mismatch");
        }
        // Wallet: ensure rider wallet exists and debit fare if enough
        try {
            wallets.ensure(riderId);
            boolean debited = wallets.debitIfEnough(riderId, q.priceCents);
            if (!debited) throw new ConflictException("Insufficient funds");
        } catch (DaoException e) {
            throw new RuntimeException("wallet debit failed", e);
        }
        Ride toCreate = Ride.toCreate(riderId, pickupPostcode, dropPostcode, when, q.priceCents);
        try {
            return rides.insert(toCreate);
        } catch (ConflictDaoException e) {
            // compensate debit on failure
            try { wallets.credit(riderId, q.priceCents); } catch (DaoException ignore) {}
            throw new ConflictException("Active ride already exists for rider", e);
        } catch (DaoException e) {
            try { wallets.credit(riderId, q.priceCents); } catch (DaoException ignore) {}
            throw new RuntimeException("requestRide failed", e);
        }
    }

    public Optional<Ride> getCurrent(int riderId) {
        try { return rides.findCurrentForRider(riderId); }
        catch (DaoException e) { throw new RuntimeException("getCurrent failed", e); }
    }

    public Ride getById(int id) {
        try { return rides.findById(id).orElseThrow(() -> new IllegalArgumentException("Ride not found: " + id)); }
        catch (DaoException e) { throw new RuntimeException("getById failed", e); }
    }
}
