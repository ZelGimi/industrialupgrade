package com.denfop.client.space;

import com.denfop.items.space.teleport.SpaceTeleportFxType;

public final class TeleportAnimationTimeline {
    public static final long MIN_TRANSIT_MS = 1400, MAX_TRANSIT_MS = 45000;
    private SpaceTeleportFxType type = SpaceTeleportFxType.NONE, pending = SpaceTeleportFxType.NONE;
    private long start, duration, lastSignal;
    private int arrivalTicks;
    private boolean worldReady, reverse, emergency;
    private String body = "";

    public static boolean charge(SpaceTeleportFxType t) {
        return t == SpaceTeleportFxType.OUTBOUND_CHARGE || t == SpaceTeleportFxType.RETURN_CHARGE;
    }

    public static boolean tunnel(SpaceTeleportFxType t) {
        return t == SpaceTeleportFxType.OUTBOUND_TUNNEL || t == SpaceTeleportFxType.RETURN_TUNNEL;
    }

    public static boolean arrival(SpaceTeleportFxType t) {
        return t == SpaceTeleportFxType.ARRIVAL || t == SpaceTeleportFxType.RETURN_ARRIVAL;
    }

    public void signal(SpaceTeleportFxType t, int ticks, String name, boolean back, long now) {
        if (t == SpaceTeleportFxType.NONE) {
            clear();
            return;
        }
        lastSignal = now;
        if (arrival(t)) {
            if (type == t && reverse == back)
                return;
            if (!tunnel(type) || reverse != back)
                begin(
                        back
                                ? SpaceTeleportFxType.RETURN_TUNNEL
                                : SpaceTeleportFxType.OUTBOUND_TUNNEL,
                        (int) (MIN_TRANSIT_MS / 50),
                        name,
                        back,
                        now);
            if (pending == t) return;
            pending = t;
            arrivalTicks = Math.max(1, Math.min(200, ticks));
            worldReady = false;
            return;
        }
        if (tunnel(t) && type == t && reverse == back) return;
        if (charge(t)) emergency = back && ticks > 36;
        begin(t, ticks, name, back, now);
        pending = SpaceTeleportFxType.NONE;
        worldReady = false;
    }

    private void begin(SpaceTeleportFxType t, int ticks, String name, boolean back, long now) {
        type = t;
        body = name == null ? "" : name;
        reverse = back;
        start = now;
        duration = Math.max(1, Math.min(200, ticks)) * 50L;
        if (tunnel(t)) duration = Math.max(duration, MIN_TRANSIT_MS);
    }

    public void renderedWorld() {
        if (pending != SpaceTeleportFxType.NONE) worldReady = true;
    }

    public void update(long now) {
        long elapsed = Math.max(0, now - start);
        if (tunnel(type)) {
            if (pending != SpaceTeleportFxType.NONE && worldReady && elapsed >= duration) {
                SpaceTeleportFxType next = pending;
                pending = SpaceTeleportFxType.NONE;
                begin(next, arrivalTicks, body, reverse, now);
            } else if (elapsed >= MAX_TRANSIT_MS) clear();
        } else if ((arrival(type) && elapsed >= duration)
                || (charge(type) && now - lastSignal > duration + 15000)) clear();
    }

    public void cancelPreparation() {
        if (charge(type)) clear();
    }

    public void clear() {
        type = pending = SpaceTeleportFxType.NONE;
        body = "";
        reverse = emergency = worldReady = false;
        start = duration = lastSignal = 0;
    }

    public SpaceTeleportFxType type() {
        return type;
    }

    public boolean reverse() {
        return reverse;
    }

    public boolean emergency() {
        return emergency;
    }

    public String body() {
        return body;
    }

    public boolean waiting(long now) {
        return tunnel(type) && now - start >= duration && !worldReady;
    }

    public float progress(long now) {
        return type == SpaceTeleportFxType.NONE
                ? 1
                : Math.max(0, Math.min(1, (now - start) / (float) duration));
    }

    public float seconds(long now) {
        return Math.max(0, now - start) / 1000f;
    }

    public static long now() {
        return System.nanoTime() / 1_000_000L;
    }

    public static float smooth(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    public float intensity(long now) {
        float p = smooth(progress(now));
        return charge(type) ? p : tunnel(type) ? 1 : arrival(type) ? 1 - p : 0;
    }
}
