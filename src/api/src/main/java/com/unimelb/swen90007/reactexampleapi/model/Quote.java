package com.unimelb.swen90007.reactexampleapi.model;

import java.time.Instant;

import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidPostcodeException;
import com.unimelb.swen90007.reactexampleapi.util.TimeUtil;

/**
 * Fare quote. Encapsulates validation and pricing rules.
 */
public final class Quote {
    private final int priceCents;
    private final String pickupPostcode;
    private final String dropPostcode;
    private final Instant scheduledAt;

    private Quote(int priceCents, String pickupPostcode, String dropPostcode, Instant scheduledAt) {
        this.priceCents = priceCents;
        this.pickupPostcode = pickupPostcode;
        this.dropPostcode = dropPostcode;
        this.scheduledAt = scheduledAt;
    }

    public int getPriceCents() {
        return priceCents;
    }

    public String getPickupPostcode() {
        return pickupPostcode;
    }

    public String getDropPostcode() {
        return dropPostcode;
    }

    public Instant getScheduledAt() {
        return scheduledAt;
    }

    public static Quote calculate(String pickupPostcode, String dropPostcode) throws InvalidPostcodeException {
        RideRules.validatePostcode(pickupPostcode);
        RideRules.validatePostcode(dropPostcode);

        int a = Integer.parseInt(pickupPostcode);
        int b = Integer.parseInt(dropPostcode);

        int price;
        if (a == 3045 || b == 3045) {
            price = 6000;  // airport example
        }
        else if (a < 3000 || a > 3999 || b < 3000 || b > 3999) {
            price = 50000; // outside VIC
        }
        else if (inRange(a, 3300, 3999) || inRange(b, 3300, 3999)) {
            price = 22000; // regional VIC
        }
        else {
            price = 4000;  // metro flat
        }

        return new Quote(price, pickupPostcode, dropPostcode, TimeUtil.now());
    }

    // inputs are validated; no trimming here to keep strictness
    private static boolean inRange(int v, int lo, int hi) { return v >= lo && v <= hi; }
}
