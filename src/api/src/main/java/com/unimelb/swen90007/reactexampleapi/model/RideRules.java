package com.unimelb.swen90007.reactexampleapi.model;


public final class RideRules {
    private RideRules() {}
    private static final java.util.regex.Pattern AU_PC = java.util.regex.Pattern.compile("\\d{4}");

    public static void validatePostcodes(String p1, String p2) {
        if (p1 == null || p2 == null || !AU_PC.matcher(p1).matches() || !AU_PC.matcher(p2).matches()) {
            throw new IllegalArgumentException("Invalid postcode (expected 4 digits)");
        }
    }

}