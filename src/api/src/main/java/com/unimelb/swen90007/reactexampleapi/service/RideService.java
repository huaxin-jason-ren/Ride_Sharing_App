package com.unimelb.swen90007.reactexampleapi.service;

import com.unimelb.swen90007.reactexampleapi.dao.RideDao;
import com.unimelb.swen90007.reactexampleapi.dao.exception.ConflictDaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import static com.unimelb.swen90007.reactexampleapi.model.RideRules.*;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public class RideService {
    private final RideDao rides;
    private final Clock clock;
    private static final Duration MIN_LEAD = Duration.ofMinutes(5);

    public RideService(RideDao rides) { this(rides, Clock.systemUTC()); }
    public RideService(RideDao rides, Clock clock) {
        this.rides = rides;
        this.clock = clock;
    }

    // -------- Rider: request a ride --------
    public Ride requestRide(int riderUserId, String pickupPostcode,
                            String dropPostcode, Instant scheduledAt,
                            Integer expectedPriceCents) {
        validateRider(riderUserId);
        validateInputs(pickupPostcode, dropPostcode, scheduledAt);

        var q = quoteInternal(pickupPostcode, dropPostcode, scheduledAt);
        if (expectedPriceCents != null && expectedPriceCents != q.priceCents) {
            throw new ConflictException("Quote mismatch"); // map to 409 and return q
        }
        Ride toCreate = Ride.toCreate(
                riderUserId,
                pickupPostcode.trim(),
                dropPostcode.trim(),
                scheduledAt,
                q.priceCents,
                q.currency
        );
        try {
            return rides.insert(toCreate);
        } catch (DaoException e) {
            throw new RuntimeException("requestRide failed: " + rootMessage(e), e);
        }
    }

    public Optional<Ride> getCurrentForRider(int riderUserId) {
        validateRider(riderUserId);
        try { return rides.findCurrentForRider(riderUserId); }
        catch (DaoException e) { throw new RuntimeException("getCurrentForRider failed", e); }
    }

    public Optional<Ride> getCurrentForDriver(int driverUserId) {
        validateDriver(driverUserId);
        try { return rides.findCurrentForDriver(driverUserId); }
        catch (DaoException e) { throw new RuntimeException("getCurrentForDriver failed", e); }
    }

    // -------- Driver: list available (unassigned) rides --------
    public List<Ride> listAvailable() {
        try { return rides.findAvailable(); }
        catch (DaoException e) { throw new RuntimeException("listAvailable failed", e); }
    }

    // -------- Driver: accept a ride (domain + DB guard) --------
    public void acceptRide(int rideId, int driverUserId) {
        validateDriver(driverUserId);
        final Ride r = getById(rideId); // throws if not found
        // domain check first (prevents illegal transitions inside this process)
        r.acceptByDriver(driverUserId);
        try {
            // DB-level guarded update (prevents races across processes)
            rides.assignDriver(rideId, driverUserId);
        } catch (ConflictDaoException e) {
            throw new ConflictException("Ride not in REQUESTED or already assigned", e);
        } catch (DaoException e) {
            throw new RuntimeException("acceptRide failed", e);
        }
    }

    // -------- Common: get by id --------
    public Ride getById(int rideId) {
        try {
            return rides.findById(rideId)
                    .orElseThrow(() -> new IllegalArgumentException("Ride not found: " + rideId));
        } catch (DaoException e) {
            throw new RuntimeException("getById failed", e);
        }
    }

    // -------- Quote DTO (no distance) --------
    public static class Quote {
        public final int priceCents;
        public final String currency;
        public final int etaMinutes;
        public Quote(int priceCents, String currency, int etaMinutes) {
            this.priceCents = priceCents; this.currency = currency; this.etaMinutes = etaMinutes;
        }
    }

    public Quote quote(String pickupPostcode, String dropPostcode, Instant when) {
        validateInputs(pickupPostcode, dropPostcode, when);
        return quoteInternal(pickupPostcode, dropPostcode, when);
    }

    // Very simple zone-based calculator (kept deterministic)
    private Quote quoteInternal(String p1, String p2, Instant when) {
        p1 = p1.trim(); p2 = p2.trim();
        int a = parsePostcode(p1), b = parsePostcode(p2);

        int price;
        if (p1.equals("3045") || p2.equals("3045"))                         price = 6000;  // airport example
        else if (a < 3000 || a > 3999 || b < 3000 || b > 3999)             price = 50000; // outside VIC
        else if (inRange(a, 3300, 3999) || inRange(b, 3300, 3999))         price = 22000; // regional VIC
        else                                                                price = 4000;  // metro flat

        // Keep a rough ETA that mimics distance without storing distance
        int eta = Math.max(8, Math.abs(a - b)); // cheap proxy; tweak as desired
        return new Quote(price, "AUD", eta);
    }

    // -------- validation helpers --------
    private void validateInputs(String p1, String p2, Instant when) {
        validatePostcodes(p1, p2);
        validateScheduledAt(when, clock, MIN_LEAD);
    }

    private static String rootMessage(Throwable t) {
        Throwable cur = t;
        while (cur.getCause() != null) cur = cur.getCause();
        return cur.getMessage();
    }
    private void validateRider(int id)  { if (id <= 0) throw new IllegalArgumentException("Invalid rider id");  }
    private void validateDriver(int id) { if (id <= 0) throw new IllegalArgumentException("Invalid driver id"); }
    private static boolean inRange(int v, int lo, int hi) { return v >= lo && v <= hi; }
    private static int parsePostcode(String s) { return Integer.parseInt(s.trim()); }
}

