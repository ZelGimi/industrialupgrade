package com.denfop.render.oilquarry;

public final class MechanicalAnimationState {
    public enum Phase {
        IDLE,
        STARTING,
        WORKING,
        PAUSED,
        STOPPING
    }

    public enum Quality {
        LOW,
        MEDIUM,
        HIGH,
        ULTRA
    }

    private double angle, previousAngle, velocity, extension, previousExtension;
    private boolean initialized;
    private Phase phase = Phase.IDLE;

    public MechanicalAnimationState(long seed) {
        angle = previousAngle = Math.floorMod(seed, 360);
    }

    public void tick(boolean working, boolean completed, boolean drill, int tier, double progress) {
        double rpm =
                drill
                        ? (switch (Math.max(1, Math.min(4, tier))) {
                            case 1 -> 60;
                            case 2 -> 90;
                            case 3 -> 120;
                            default -> 180;
                        })
                        : 6 + Math.max(0, Math.min(10, tier)) * .8;
        double target = working && !completed ? rpm * .3 : 0;
        double step = rpm * .3 / (target > velocity ? 30 : 24);
        previousAngle = angle;
        previousExtension = extension;
        velocity = approach(velocity, target, step);
        angle += velocity;

        if (angle >= 36000) {
            angle -= 36000;
            previousAngle -= 36000;
        }
        if (drill) {
            double p = clamp(progress);
            double requested = smooth(p / .12) * (1 - smooth((p - .82) / .18));
            if (!initialized) {
                extension = previousExtension = completed ? 0 : requested;
                initialized = true;
            }
            if (completed) requested = 0;
            if (working || completed) extension = approach(extension, requested, .045);
        }
        phase =
                working && !completed
                        ? (velocity < target - 1e-6 ? Phase.STARTING : Phase.WORKING)
                        : velocity > 1e-6 || completed && extension > 1e-6
                                ? Phase.STOPPING
                                : drill && !completed && progress > 0 ? Phase.PAUSED : Phase.IDLE;
    }

    public double angle(double partial) {
        return previousAngle + (angle - previousAngle) * clamp(partial);
    }

    public double extension(double partial) {
        return previousExtension + (extension - previousExtension) * clamp(partial);
    }

    public double velocity() {
        return velocity;
    }

    public Phase phase() {
        return phase;
    }

    private static double clamp(double x) {
        return Math.max(0, Math.min(1, x));
    }

    private static double smooth(double x) {
        x = clamp(x);
        return x * x * (3 - 2 * x);
    }

    private static double approach(double v, double target, double step) {
        return v < target ? Math.min(target, v + step) : Math.max(target, v - step);
    }

    public static final class PumpJackKinematics {
        public static final double O_Z = 8, O_Y = 26, K_Z = 19.025, K_Y = 10.5;
        public static final double R = 2, BEAM = 11.025, ROD = 16;

        public record Pose(
                double crankZ,
                double crankY,
                double beamZ,
                double beamY,
                double beamAngle,
                double rodAngle,
                double cableTopY) {}

        public static Pose solve(double degrees) {
            double t = Math.toRadians(degrees);
            double cz = K_Z + R * Math.sin(t), cy = K_Y + R * Math.cos(t);
            double dz = cz - O_Z, dy = cy - O_Y, d = Math.hypot(dz, dy);
            double a = (BEAM * BEAM - ROD * ROD + d * d) / (2 * d);
            double h = Math.sqrt(Math.max(0, BEAM * BEAM - a * a));

            double bz = O_Z + (a * dz - h * dy) / d, by = O_Y + (a * dy + h * dz) / d;
            double beta = Math.atan2(by - O_Y, bz - O_Z);
            double rod = Math.atan2(bz - cz, by - cy);

            double cableTop = O_Y + (19.5 - O_Y) * Math.cos(beta) + (-4.25 - O_Z) * Math.sin(beta);
            return new Pose(cz, cy, bz, by, -Math.toDegrees(beta), Math.toDegrees(rod), cableTop);
        }
    }
}
