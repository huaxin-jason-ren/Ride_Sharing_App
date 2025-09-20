package com.unimelb.swen90007.reactexampleapi.util;

import java.time.Instant;

public class TimeUtil {
    public static Instant now() {
        return java.time.Clock.systemUTC().instant();
    }
}
