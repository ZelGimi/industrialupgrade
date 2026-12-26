package com.denfop.render.animation;

public final class SmoothMechanicalValue {
    private double from, target, start, duration;
    private boolean initialized;

    public double sample(double time) {
        if (!initialized || duration <= 0)
            return target;
        double t = Math.max(0, Math.min(1,(time - start) / duration));
        return from + (target - from) * t * t * (3 - 2 * t);
    }

    public void reset(double value, double time) {
        from = target = value;
        start = time;
        duration = 0;
        initialized = true;
    }

    public void aim(double value, double time, double ticks) {
        if (!initialized) {
            reset(value, time);
            return;
        }
        if (Math.abs(value - target) < 1e-6)
            return;
        from = sample(time);
        target = value;
        start = time;
        duration = Math.max(0, ticks);
    }

    public double target() {
        return target;
    }

    public static double clamp(double x) {
        return Math.max(0, Math.min(1, x));
    }

    public static double press(double progress) {
        return Math.sin(Math.PI * clamp(progress));
    }

    public static double nextTurn(double previous, double fraction) {
        double next = Math.floor(previous / 360) * 360 + 360 * clamp(fraction);
        if (next < previous - 1e-6)
            next += 360;
        return next;
    }
}
