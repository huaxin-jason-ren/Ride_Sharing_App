package com.unimelb.swen90007.reactexampleapi.model;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.regex.Pattern;

public final class RideRules {
    private RideRules() {}
    private static final Pattern AU_PC = Pattern.compile("\\d{4}");

    public static void validatePostcodes(String p1, String p2) {
        if (p1 == null || p2 == null || !AU_PC.matcher(p1).matches() || !AU_PC.matcher(p2).matches()) {
            throw new IllegalArgumentException("Invalid postcode (expected 4 digits)");
        }
    }

    public static void validateScheduledAt(Instant when, Clock clock, Duration minLead) {
        if (when == null || when.isBefore(clock.instant().plus(minLead))) {
            throw new IllegalArgumentException("scheduledAt must be ≥ now + " + minLead.toMinutes() + " minutes");
        }
    }
}