package com.denfop.api.storage.statistics;

public final class RateWindow {
    private long start, in, out, craft;
    private double incoming, outgoing, crafted;
    private boolean ready;

    public void reset(long now) {
        start = now;
        in = out = craft = 0;
        incoming = outgoing = crafted = 0;
        ready = false;
    }

    private static long plus(long a, long b) {
        return b > Long.MAX_VALUE - a ? Long.MAX_VALUE : a + b;
    }

    public void recordDelta(long delta) {
        if (delta > 0)
            in = plus(in, delta);
        else if (delta < 0)
            out = plus(out, delta == Long.MIN_VALUE ? Long.MAX_VALUE : -delta);
    }

    public void recordCraft(long count) {
        if (count > 0)
            craft = plus(craft, count);
    }

    public void sample(long now) {
        long elapsed = now - start;
        if (elapsed < 250_000_000L)
            return;
        double seconds = elapsed / 1_000_000_000.0;
        incoming = in / seconds;
        outgoing = out / seconds;
        crafted = craft / seconds;
        start = now;
        in = out = craft = 0;
        ready = true;
    }

    public boolean ready() {
        return ready;
    }

    public double incoming() {
        return incoming;
    }

    public double outgoing() {
        return outgoing;
    }

    public double crafted() {
        return crafted;
    }
}
