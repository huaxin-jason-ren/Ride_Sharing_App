package com.unimelb.swen90007.reactexampleapi.service;

import com.unimelb.swen90007.reactexampleapi.dao.RideDao;
import com.unimelb.swen90007.reactexampleapi.dao.exception.DaoException;
import com.unimelb.swen90007.reactexampleapi.dao.exception.ConflictDaoException;
import com.unimelb.swen90007.reactexampleapi.model.Ride;
import com.unimelb.swen90007.reactexampleapi.model.RideStatus;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public class RideService {
    private final RideDao rides;

    public RideService(RideDao rides) {
        this.rides = rides;
    }

    // -------- Rider: request a ride (MVP: server computes price and distance) --------
    public Ride requestRide(int riderUserId, String pickupPostcode, String dropPostcode, Instant scheduledAt) {
        validateRider(riderUserId);
        validateInputs(pickupPostcode, dropPostcode, scheduledAt);

        var q = quoteInternal(pickupPostcode, dropPostcode, scheduledAt);
        Ride toCreate = Ride.toCreate(
                riderUserId,
                pickupPostcode.trim(),
                dropPostcode.trim(),
                scheduledAt,
                q.priceCents,
                q.currency,
                q.distanceKm
        );
        try {
            return rides.insert(toCreate);
        } catch (DaoException e) {
            throw new RuntimeException("requestRide failed: " + rootMessage(e), e);
        }
    }

    // -------- Driver: list available (unassigned) rides --------
    public List<Ride> listAvailable() {
        try { return rides.findAvailable(); }
        catch (DaoException e) { throw new RuntimeException("listAvailable failed", e); }
    }

    // -------- Driver: accept a ride --------
    public void acceptRide(int rideId, int driverUserId) {
        validateDriver(driverUserId);
        try {
            rides.assignDriver(rideId, driverUserId);
        } catch (ConflictDaoException e) {
            // promote to service-layer conflict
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

    // -------- Quote helper (no HMAC, simple & deterministic) --------
    public static class Quote {
        public final int priceCents;
        public final String currency;
        public final double distanceKm;
        public final int etaMinutes;
        public Quote(int priceCents, String currency, double distanceKm, int etaMinutes) {
            this.priceCents = priceCents; this.currency = currency; this.distanceKm = distanceKm; this.etaMinutes = etaMinutes;
        }
    }

    public Quote quote(String pickupPostcode, String dropPostcode, Instant when) {
        validateInputs(pickupPostcode, dropPostcode, when);
        return quoteInternal(pickupPostcode, dropPostcode, when);
    }

    // Very simple calculator: fake “distance” from postcode difference; flat pricing bands
    private Quote quoteInternal(String p1, String p2, Instant when) {
        p1 = p1.trim(); p2 = p2.trim();
        int a = parsePostcode(p1), b = parsePostcode(p2);
        double dKm = Math.max(1.0, Math.abs(a - b) * 0.3); // cheap proxy; replace later with real distance
        int price;
        if (p1.equals("3045") || p2.equals("3045"))       price = 6000;  // airport example
        else if (a < 3000 || a > 3999 || b < 3000 || b > 3999) price = 50000; // outside VIC metro/regional
        else if (inRange(a, 3300, 3999) || inRange(b, 3300, 3999)) price = 22000; // regional VIC
        else price = 4000; // metro flat

        int eta = Math.max(8, (int)Math.ceil(dKm * 3));
        return new Quote(price, "AUD", dKm, eta);
    }

    // -------- validation helpers --------
    private static final Pattern AU_PC = Pattern.compile("\\d{4}");

    private void validateInputs(String p1, String p2, Instant when) {
        if (p1 == null || p2 == null || !AU_PC.matcher(p1).matches() || !AU_PC.matcher(p2).matches())
            throw new IllegalArgumentException("Invalid postcode (expected 4 digits)");
        if (when == null || when.isBefore(Instant.now().plusSeconds(5 * 60)))
            throw new IllegalArgumentException("scheduledAt must be ≥ now + 5 minutes");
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
