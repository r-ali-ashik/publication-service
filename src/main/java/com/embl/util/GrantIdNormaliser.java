package com.embl.util;

import java.util.regex.Pattern;

public final class GrantIdNormaliser {

    private static final Pattern LEADING_PREFIX = Pattern.compile("(?i)^(No\\.?|#)\\s*");

    private GrantIdNormaliser() {
    }

    public static String normalise(String rawGrantId) {
        if (rawGrantId == null) {
            return null;
        }
        String value = rawGrantId.trim();
        if (value.isEmpty()) {
            return null;
        }
        value = LEADING_PREFIX.matcher(value).replaceFirst("").trim();
        if (value.endsWith(".")) {
            value = value.substring(0, value.length() - 1).trim();
        }
        return value.isEmpty() ? null : value;
    }
}
