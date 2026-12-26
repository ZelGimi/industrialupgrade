package com.denfop.render.animation;

public final class EnergyMatterTimeline {
    private double from, to, received = -1, flashUntil = -1;
    private double anchor, angle, speed, target;
    private boolean working;

    public static double clamp(double v) {
        return Double.isFinite(v) ? Math.max(0, Math.min(1, v)) : 0;
    }

    public static double smooth(double v) {
        v = clamp(v);
        return v * v * (3 - 2 * v);
    }

    public static double range(double p, double a, double b) {
        return smooth((p - a) / (b - a));
    }

    public static int phase(double p, boolean completed) {
        return completed ? 5 : p < .10 ? 1 : p < .40 ? 2 : p < .85 ? 3 : 4;
    }

    public double progress(double now) {
        return from + (to - from) * smooth((now - received) / 4);
    }

    public boolean flash(double now) {
        return now < flashUntil;
    }

    public boolean fresh(double now) {
        return received >= 0 && now - received <= 12;
    }

    private double tau() {
        return target > speed ? 7 : 9;
    }

    private double velocity(double now) {
        double dt = Math.max(0, now - anchor);
        return target + (speed - target) * Math.exp(-dt / tau());
    }

    private double rotation(double now) {
        double dt = Math.max(0, now - anchor), t = tau();
        return angle + target * dt + (speed - target) * t * (-Math.expm1(-dt / t));
    }

    private void aim(double next, double now) {
        if (next == target)
            return;
        angle = rotation(now) % 360;
        speed = velocity(now);
        anchor = now;
        target = next;
    }

    private void expire(double now) {
        if (working && !fresh(now)) {
            aim(0, received + 12);
            working = false;
        }
    }

    public void accept(double p, boolean active, boolean complete, boolean changed, double now) {
        expire(now);
        p = clamp(p);
        double old = progress(now);
        from = changed || p < to || received < 0 ? p : old;
        to = p;
        received = now;
        working = active;
        aim(active ? 7.5 : 0, now);
        if (complete)
            flashUntil = now + 7;
    }

    public double angle(double now) {
        expire(now);
        return rotation(now) % 360;
    }

    public double intensity(double now) {
        expire(now);
        return clamp(velocity(now) / 7.5);
    }

    public double flashStrength(double now) {
        return flash(now) ? clamp((flashUntil - now) / 7) : 0;
    }
}
