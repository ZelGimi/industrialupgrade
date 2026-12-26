package com.denfop.render.animation;


final class SmoothMechanicalValue {
    private double from;
    private double target;
    private double start;
    private double duration;

    double sample(double time) {
        if (duration <= 0) return target;
        double t = ManualWorkCycle.clamp((time - start) / duration);
        return from + (target - from) * t * t * (3 - 2 * t);
    }

    void reset(double value, double time) {
        from = value;
        target = value;
        start = time;
        duration = 0;
    }

    void aim(double value, double time, double ticks) {
        if (Math.abs(value - target) < 1e-6) return;
        from = sample(time);
        target = value;
        start = time;
        duration = ticks;
    }
}
