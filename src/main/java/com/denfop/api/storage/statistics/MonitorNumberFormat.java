package com.denfop.api.storage.statistics;

import java.util.Locale;

public final class MonitorNumberFormat {
    private static final String[] ITEM = {"", "K", "M", "B", "T", "P", "E"};
    private static final String[] FLUID = {"B", "kB", "MB", "GB", "TB", "PB", "EB"};

    private MonitorNumberFormat() {}

    public static String format(double value, boolean fluid) {
        if (!Double.isFinite(value))
            return "?";
        value = Math.max(0, value);
        if (fluid && value < 1000)
            return number(value) + " mB";
        if (fluid)
            value /= 1000;
        int unit = 0;
        while (value >= 1000 && unit < ITEM.length - 1) {
            value /= 1000;
            unit++;
        }

        if (value >= 999.5 && unit < ITEM.length - 1) {
            value /= 1000;
            unit++;
        }
        return number(value) + (fluid ? " " + FLUID[unit] : ITEM[unit]);
    }

    private static String number(double value) {
        if (value > 0 && value < .01)
            return "<0.01";
        int decimals = value >= 100 ? 0 : value >= 10 ? 1 : 2;
        String s = String.format(Locale.ROOT, "%." + decimals + "f", value);
        if (decimals == 0)
            return s;
        while (s.endsWith("0"))
            s = s.substring(0, s.length() - 1);
        return s.endsWith(".") ? s.substring(0, s.length() - 1) : s;
    }
}
