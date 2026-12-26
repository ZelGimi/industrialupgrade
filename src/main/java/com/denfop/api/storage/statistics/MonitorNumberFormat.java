package com.denfop.api.storage.statistics;

import java.util.Locale;


public final class MonitorNumberFormat {
    private static final String[] ITEM_UNITS = {"", "K", "M", "B", "T", "P", "E"};
    private static final String[] FLUID_UNITS = {"B", "kB", "MB", "GB", "TB", "PB", "EB"};

    private MonitorNumberFormat() {}

    public static String format(double value, boolean fluid) {
        if (!Double.isFinite(value)) return "?";
        value = Math.max(0, value);
        if (fluid) {
            if (value < 1000) return number(value) + " mB";
            value /= 1000;
        }

        int unit = 0;
        while (value >= 1000 && unit < ITEM_UNITS.length - 1) {
            value /= 1000;
            unit++;
        }

        if (value >= 999.5 && unit < ITEM_UNITS.length - 1) {
            value /= 1000;
            unit++;
        }
        return number(value) + (fluid ? " " + FLUID_UNITS[unit] : ITEM_UNITS[unit]);
    }

    private static String number(double value) {
        if (value > 0 && value < 0.01) return "<0.01";
        int decimals = value >= 100 ? 0 : value >= 10 ? 1 : 2;
        String result = String.format(Locale.ROOT, "%." + decimals + "f", value);
        if (decimals == 0) return result;
        int end = result.length();
        while (result.charAt(end - 1) == '0') end--;
        if (result.charAt(end - 1) == '.') end--;
        return result.substring(0, end);
    }
}
