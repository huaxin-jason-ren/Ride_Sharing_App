package com.unimelb.swen90007.reactexampleapi.model;

import com.unimelb.swen90007.reactexampleapi.model.exception.InvalidPostcodeException;

public final class RideRules {
    private static final java.util.regex.Pattern AU_PC = java.util.regex.Pattern.compile("\\d{4}");

    public static void validatePostcode(String p1) throws InvalidPostcodeException {
        if (p1 == null || !AU_PC.matcher(p1).matches()) {
            throw new InvalidPostcodeException("Invalid postcode (expected 4 digits)");
        }
    }

}