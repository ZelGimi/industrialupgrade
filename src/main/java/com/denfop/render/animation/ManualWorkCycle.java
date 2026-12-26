package com.denfop.render.animation;

import java.util.ArrayDeque;

public final class ManualWorkCycle<T> {
    public record Frame<T>(double phase, T item) {}

    private record Stroke<T>(double start, int duration, T item) {}
    private final ArrayDeque<Stroke<T>> strokes = new ArrayDeque<>();
    private double lastClock = Double.NEGATIVE_INFINITY;

    private void prune(double time) {
        while (!strokes.isEmpty() && time >= strokes.peekFirst().start() + strokes.peekFirst().duration()) {
            strokes.removeFirst();
        }
    }

    public void enqueue(long tick, int duration, T item) {
        if (tick < lastClock)
            strokes.clear();
        lastClock = tick;
        prune(tick);
        Stroke<T> tail = strokes.peekLast();
        double start = tail == null ? tick : Math.max(tick, tail.start() + tail.duration());
        strokes.addLast(new Stroke<>(start, Math.max(1, duration), item));
    }

    public Frame<T> sample(double time) {
        prune(time);
        Stroke<T> stroke = strokes.peekFirst();
        if (stroke == null || time < stroke.start())
            return null;
        return new Frame<>(clamp((time - stroke.start()) / stroke.duration()), stroke.item());
    }

    public static double clamp(double x) {
        return Math.max(0, Math.min(1, x));
    }

    private static double ease(double x) {
        x = clamp(x);
        return x * x * (3 - 2 * x);
    }

    public static double pressure(double phase) {
        if (phase <= 0 || phase >= 1)
            return 0;
        if (phase < .40)
            return ease(phase / .40);
        if (phase <= .52)
            return 1;
        return 1 - ease((phase - .52) / .48);
    }

    public static double degrees(double phase) {
        return 360 * ease(phase);
    }

    public static double compressorHeight(boolean block, double pressure) {
        double rest = block ? 2.4 : 1.2;
        return Math.min(rest, 2.5 - 2.1 * clamp(pressure)) / 16.0;
    }

    public static double compressorWidth(boolean block, double pressure) {
        double restHeight = (block ? 2.4 : 1.2) / 16.0;
        double deformation = 1 - compressorHeight(block, pressure) / restHeight;
        return .30 + .05 * deformation;
    }
}
