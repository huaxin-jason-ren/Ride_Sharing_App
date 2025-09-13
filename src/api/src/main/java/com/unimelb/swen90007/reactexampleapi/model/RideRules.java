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

    /**
     * Validates that the requested ride time is at least a minimum lead time
     * after the current clock instant.
     *
     * Why this is needed:
     *  - Prevents scheduling rides in the past or "right now", which would be infeasible.
     *  - Enforces a buffer (e.g., 5 minutes) so drivers and the system have time
     *    to allocate and prepare before the ride starts.
     *  - Centralizes the business rule in one place so it can be updated easily
     *    if the lead-time requirement changes.
     */
    public static void validateScheduledAt(Instant when, Clock clock, Duration minLead) {
        if (when == null || when.isBefore(clock.instant().plus(minLead))) {
            throw new IllegalArgumentException("scheduledAt must be ≥ now + " + minLead.toMinutes() + " minutes");
        }
    }

    /** Convenience overload using a default min lead of 5 minutes and system clock. */
    public static void validateScheduledAt(Instant when) {
        validateScheduledAt(when, Clock.systemUTC(), Duration.ofMinutes(5));
    }
}