package com.unimelb.swen90007.reactexampleapi.util;

public class StringUtil {
    public static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    public static String safeTrim(String s) {
        return s == null ? null : s.trim();
    }
}
