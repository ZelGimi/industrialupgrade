package com.denfop.client.space;

import com.denfop.items.space.teleport.SpaceTeleportFxType;
import com.denfop.items.space.teleport.SpaceTeleportPhase;
import com.denfop.items.space.teleport.SpaceTeleportReason;

public final class SpaceTeleportClientState {

    public static final SpaceTeleportClientState INSTANCE = new SpaceTeleportClientState();

    private boolean active;
    private SpaceTeleportPhase phase = SpaceTeleportPhase.INACTIVE;
    private String bodyName = "";
    private long ticksUntilCritical;
    private long countdownTicks;
    private double charge;
    private double maxCharge;
    private SpaceTeleportReason reason = SpaceTeleportReason.NONE;
    private boolean itemPresent;
    private long syncReceivedAtMs;

    private final TeleportAnimationTimeline timeline = new TeleportAnimationTimeline();

    private SpaceTeleportClientState() {}

    public void applySync(
            final boolean active,
            final SpaceTeleportPhase phase,
            final String bodyName,
            final long ticksUntilCritical,
            final long countdownTicks,
            final double charge,
            final double maxCharge,
            final SpaceTeleportReason reason,
            final boolean itemPresent) {
        this.active = active;
        this.phase = phase;
        this.bodyName = bodyName == null ? "" : bodyName;
        this.ticksUntilCritical = ticksUntilCritical;
        this.countdownTicks = countdownTicks;
        this.charge = charge;
        this.maxCharge = maxCharge;
        this.reason = reason;
        this.itemPresent = itemPresent;
        this.syncReceivedAtMs = TeleportAnimationTimeline.now();

        if (!active) timeline.cancelPreparation();
        if (!active && timeline.type() == SpaceTeleportFxType.NONE) {
            this.phase = SpaceTeleportPhase.INACTIVE;
            this.reason = SpaceTeleportReason.NONE;
            this.bodyName = "";
        }
    }

    public void startFx(
            final SpaceTeleportFxType type,
            final int durationTicks,
            final String bodyName,
            final boolean reverse) {
        if (type == SpaceTeleportFxType.OBSERVER_CHARGE
                || type == SpaceTeleportFxType.OBSERVER_ARRIVAL
                || type == SpaceTeleportFxType.OBSERVER_CANCEL) {
            TeleportClientEvents.observer(type, bodyName, durationTicks, reverse);
            return;
        }
        timeline.signal(type, durationTicks, bodyName, reverse, TeleportAnimationTimeline.now());
    }

    public boolean isActive() {
        return active;
    }

    public SpaceTeleportPhase getPhase() {
        return phase;
    }

    public String getBodyName() {
        return bodyName;
    }

    public boolean isItemPresent() {
        return itemPresent;
    }

    public double getCharge() {
        return charge;
    }

    public double getMaxCharge() {
        return maxCharge;
    }

    public SpaceTeleportReason getReason() {
        return reason;
    }

    public long getTicksUntilCritical() {
        if (!active) {
            return 0L;
        }
        long elapsedTicks =
                Math.max(0L, (TeleportAnimationTimeline.now() - syncReceivedAtMs) / 50L);
        return Math.max(0L, ticksUntilCritical - elapsedTicks);
    }

    public long getCountdownTicks() {
        if (!active || phase != SpaceTeleportPhase.RETURN_PREP) {
            return 0L;
        }
        long elapsedTicks =
                Math.max(0L, (TeleportAnimationTimeline.now() - syncReceivedAtMs) / 50L);
        return Math.max(0L, countdownTicks - elapsedTicks);
    }

    public boolean hasFx() {
        timeline.update(TeleportAnimationTimeline.now());
        return timeline.type() != SpaceTeleportFxType.NONE;
    }

    public float getFxProgress() {
        return timeline.progress(TeleportAnimationTimeline.now());
    }

    public SpaceTeleportFxType getFxType() {
        return timeline.type();
    }

    public boolean isFxReverse() {
        return timeline.reverse();
    }

    public String getFxBodyName() {
        return timeline.body();
    }

    public TeleportAnimationTimeline timeline() {
        return timeline;
    }

    public void reset() {
        timeline.clear();
        active = false;
        phase = SpaceTeleportPhase.INACTIVE;
        bodyName = "";
        reason = SpaceTeleportReason.NONE;
        ticksUntilCritical = countdownTicks = 0;
        charge = maxCharge = 0;
        itemPresent = false;
    }
}
