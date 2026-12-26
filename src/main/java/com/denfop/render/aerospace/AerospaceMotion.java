package com.denfop.render.aerospace;

public final class AerospaceMotion {
    private AerospaceMotion() {}

    public static double clamp(double x) {
        return Double.isFinite(x) ? Math.max(0, Math.min(1, x)) : 0;
    }

    public static double smooth(double x) {
        x = clamp(x);
        return x * x * (3 - 2 * x);
    }

    public static double ramp(double p, double a, double b) {
        return smooth((p - a) / (b - a));
    }

    public static double pulse(double p, double a, double b) {
        if (p <= a || p >= b) return 0;
        return Math.sin(Math.PI * (p - a) / (b - a)) * Math.sin(Math.PI * (p - a) / (b - a));
    }

    public static int activeArm(double p, int n) {
        return Math.min(n - 1, Math.max(0, (int) (clamp((p - .06) / .91) * n)));
    }

    public static double armPower(double p, int n, int index) {
        double a = .06 + .91 * index / n, b = .06 + .91 * (index + 1) / n;
        return pulse(p, a, b);
    }

    public static double[] rotate(double[] point, double[] pivot, char axis, double degrees) {
        double[] q = {point[0] - pivot[0], point[1] - pivot[1], point[2] - pivot[2]};
        int i = axis == 'x' ? 1 : axis == 'y' ? 2 : 0, j = axis == 'x' ? 2 : axis == 'y' ? 0 : 1;
        double a = Math.toRadians(degrees), c = Math.cos(a), s = Math.sin(a), x = q[i], y = q[j];
        q[i] = c * x - s * y;
        q[j] = s * x + c * y;
        for (int k = 0; k < 3; k++) q[k] += pivot[k];
        return q;
    }

    public static double[] tip(
            double[] point, double[] shoulder, double[] elbow, char axis, double a, double b) {
        return rotate(rotate(point, elbow, axis, b), shoulder, axis, a);
    }


    public static double scanYaw(double p) {
        return 720 * ramp(p, .10, .97);
    }

    public record Aim(double yaw, double pitch, double[] muzzle, double[] forward) {}

    public static Aim aim(
            double[] pivot,
            double restYaw,
            double restPitch,
            double length,
            double[] localTarget,
            double blend) {
        double x = localTarget[0] - pivot[0],
                y = localTarget[1] - pivot[1],
                z = localTarget[2] - pivot[2];
        double h = Math.hypot(x, z),
                desired = h < 1e-9 ? restYaw : Math.toDegrees(Math.atan2(x, z));
        double delta = Math.IEEEremainder(desired - restYaw, 360),
                yaw = restYaw + delta * clamp(blend),
                pitch = restPitch + (-Math.toDegrees(Math.atan2(y, h)) - restPitch) * clamp(blend);
        double yr = Math.toRadians(yaw), pr = Math.toRadians(pitch);
        double[] f = {Math.sin(yr) * Math.cos(pr), -Math.sin(pr), Math.cos(yr) * Math.cos(pr)};
        return new Aim(
                yaw,
                pitch,
                new double[] {
                    pivot[0] + length * f[0], pivot[1] + length * f[1], pivot[2] + length * f[2]
                },
                f);
    }

    public static double[] inverseTip(
            double[] point, double[] shoulder, double[] elbow, char axis, double a, double b) {
        return rotate(rotate(point, shoulder, axis, -a), elbow, axis, -b);
    }

    public static double distance(double[] a, double[] b) {
        return Math.sqrt(
                (a[0] - b[0]) * (a[0] - b[0])
                        + (a[1] - b[1]) * (a[1] - b[1])
                        + (a[2] - b[2]) * (a[2] - b[2]));
    }
}
