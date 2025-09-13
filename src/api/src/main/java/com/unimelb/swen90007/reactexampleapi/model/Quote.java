package com.unimelb.swen90007.reactexampleapi.model;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Fare quote with ETA. Encapsulates validation and pricing rules.
 */
public final class Quote {
    public final int priceCents;
    public final int etaMinutes;

    private static final Duration MIN_LEAD = Duration.ofMinutes(5);

    private Quote(int priceCents, int etaMinutes) {
        this.priceCents = priceCents;
        this.etaMinutes = etaMinutes;
    }

    /** Factory with validation and deterministic calculation. */
    public static Quote of(String pickupPostcode, String dropPostcode, Instant when) {
        RideRules.validatePostcodes(pickupPostcode, dropPostcode);
        RideRules.validateScheduledAt(when, Clock.systemUTC(), MIN_LEAD);
        return calculate(strip(pickupPostcode), strip(dropPostcode));
    }

    /** Immediate quote where time comes from backend; skips time validation. */
    public static Quote ofImmediate(String pickupPostcode, String dropPostcode) {
        RideRules.validatePostcodes(pickupPostcode, dropPostcode);
        return calculate(strip(pickupPostcode), strip(dropPostcode));
    }

    private static Quote calculate(String p1, String p2) {
        int a = Integer.parseInt(p1);
        int b = Integer.parseInt(p2);

        int price;
        if (p1.equals("3045") || p2.equals("3045"))                      price = 6000;  // airport example
        else if (a < 3000 || a > 3999 || b < 3000 || b > 3999)              price = 50000; // outside VIC
        else if (inRange(a, 3300, 3999) || inRange(b, 3300, 3999))          price = 22000; // regional VIC
        else                                                                 price = 4000;  // metro flat

        int eta = Math.max(8, Math.abs(a - b));
        return new Quote(price, eta);
    }

    private static String strip(String s) { return s == null ? null : s.trim(); }
    private static boolean inRange(int v, int lo, int hi) { return v >= lo && v <= hi; }
}
