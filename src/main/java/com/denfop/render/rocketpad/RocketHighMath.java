package com.denfop.render.rocketpad;

public final class RocketHighMath {
    public static final int DURATION = 360;
    public static final int LIFTOFF = 110;

    private RocketHighMath() {}

    public static double clamp(double x) {
        return Math.max(0, Math.min(1, x));
    }

    public static double smooth(double x) {
        x = clamp(x);
        return x * x * (3 - 2 * x);
    }

    public static int phase(double age) {
        return age < 40 ? 0 : age < 80 ? 1 : age < 110 ? 2 : age < 160 ? 3 : age < 300 ? 4 : 5;
    }

    public static double height(double age) {
        return 180 * Math.pow(clamp((age - LIFTOFF) / 250), 2.5);
    }

    public static double speed(double age) {
        return 36 * Math.pow(clamp((age - LIFTOFF) / 250), 1.5);
    }

    public static double drift(double age) {
        return 14 * Math.pow(clamp((age - LIFTOFF) / 250), 3);
    }

    public static double thrust(double age) {
        return age < 80 ? 0 : age < 110 ? smooth((age - 80) / 30) : age < 300 ? 1 : 1 - smooth((age - 300) / 60);
    }

    public static double tilt(double age) {
        return 9 * smooth((age - 130) / 160);
    }

    public static double shake(double age, long seed, int axis) {
        return Math.sin(age * 1.8 + (seed & 1023) * 0.27 + axis * 2.1) * 0.035 * thrust(age) * (1 - smooth((age
                - 120) / 45));
    }
}
