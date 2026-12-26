package com.denfop.api.storage.statistics;


final class RateWindow {
    private long start;
    private long received;
    private long sent;
    private long completed;
    double incoming;
    double outgoing;
    double crafted;
    boolean ready;

    void reset(long now) {
        start = now;
        received = sent = completed = 0;
        incoming = outgoing = crafted = 0;
        ready = false;
    }

    void transfer(long delta) {
        if (delta > 0) received = add(received, delta);
        if (delta < 0) sent = add(sent, delta == Long.MIN_VALUE ? Long.MAX_VALUE : -delta);
    }

    void complete(long amount) {
        if (amount > 0) completed = add(completed, amount);
    }

    void sample(long now) {
        long elapsed = now - start;
        if (elapsed < 250_000_000L) return;
        double seconds = elapsed / 1_000_000_000.0;
        incoming = received / seconds;
        outgoing = sent / seconds;
        crafted = completed / seconds;
        received = sent = completed = 0;
        start = now;
        ready = true;
    }

    private static long add(long first, long second) {
        return second > Long.MAX_VALUE - first ? Long.MAX_VALUE : first + second;
    }
}
