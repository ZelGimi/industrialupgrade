package com.denfop.screen;

final class CraftRequestCount {
    private CraftRequestCount() {}

    static boolean canEdit(String value) {
        return value.isEmpty() || parse(value) >= 0;
    }

    static int parse(String value) {
        if (value.isEmpty()) {
            return -1;
        }
        int result = 0;
        for (int index = 0; index < value.length(); index++) {
            int digit = value.charAt(index) - '0';
            if (digit < 0 || digit > 9 || result > (Integer.MAX_VALUE - digit) / 10) {
                return -1;
            }
            result = result * 10 + digit;
        }
        return result;
    }

    static String adjust(String value, int delta) {
        int current = Math.max(0, parse(value));
        return Long.toString(Math.clamp((long) current + delta, 1, Integer.MAX_VALUE));
    }
}
