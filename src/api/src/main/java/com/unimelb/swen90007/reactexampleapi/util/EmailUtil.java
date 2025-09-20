package com.unimelb.swen90007.reactexampleapi.util;

public class EmailUtil {
    public static boolean isValid(String email) {
        return email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    }

    public static String canonicalize(String email) {
        return email.toLowerCase(java.util.Locale.ROOT);
    }
}
