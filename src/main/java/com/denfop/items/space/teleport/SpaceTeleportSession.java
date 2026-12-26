package com.denfop.items.space.teleport;

import net.minecraft.nbt.CompoundTag;

public class SpaceTeleportSession {

    public static final String TAG_NAME = "space_teleport_session";

    public String trackedItemUuid = "";
    public String targetBodyName = "";
    public String originDimension = "";
    public double originX;
    public double originY;
    public double originZ;
    public float originYaw;
    public float originPitch;
    public SpaceTeleportPhase phase = SpaceTeleportPhase.INACTIVE;
    public SpaceTeleportReason reason = SpaceTeleportReason.NONE;
    public long phaseEndGameTime = 0L;

    public SpaceTeleportSession() {
    }

    public SpaceTeleportSession(final CompoundTag tag) {
        this.read(tag);
    }

    public boolean isActive() {
        return this.phase != SpaceTeleportPhase.INACTIVE;
    }

    public long getRemainingTicks(final long currentGameTime) {
        return Math.max(0L, this.phaseEndGameTime - currentGameTime);
    }

    public CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        tag.putString("trackedItemUuid", this.trackedItemUuid);
        tag.putString("targetBodyName", this.targetBodyName);
        tag.putString("originDimension", this.originDimension);
        tag.putDouble("originX", this.originX);
        tag.putDouble("originY", this.originY);
        tag.putDouble("originZ", this.originZ);
        tag.putFloat("originYaw", this.originYaw);
        tag.putFloat("originPitch", this.originPitch);
        tag.putInt("phase", this.phase.ordinal());
        tag.putInt("reason", this.reason.ordinal());
        tag.putLong("phaseEndGameTime", this.phaseEndGameTime);
        return tag;
    }

    public void read(final CompoundTag tag) {
        this.trackedItemUuid = tag.getStringOr("trackedItemUuid", "");
        this.targetBodyName = tag.getStringOr("targetBodyName", "");
        this.originDimension = tag.getStringOr("originDimension", "");
        this.originX = tag.getDoubleOr("originX", 0.0D);
        this.originY = tag.getDoubleOr("originY", 0.0D);
        this.originZ = tag.getDoubleOr("originZ", 0.0D);
        this.originYaw = tag.getFloatOr("originYaw", 0.0F);
        this.originPitch = tag.getFloatOr("originPitch", 0.0F);
        this.phase = SpaceTeleportPhase.byOrdinal(tag.getIntOr("phase", 0));
        this.reason = SpaceTeleportReason.byOrdinal(tag.getIntOr("reason", 0));
        this.phaseEndGameTime = tag.getLongOr("phaseEndGameTime", 0L);
    }

    public void clear() {
        this.trackedItemUuid = "";
        this.targetBodyName = "";
        this.originDimension = "";
        this.originX = 0D;
        this.originY = 0D;
        this.originZ = 0D;
        this.originYaw = 0F;
        this.originPitch = 0F;
        this.phase = SpaceTeleportPhase.INACTIVE;
        this.reason = SpaceTeleportReason.NONE;
        this.phaseEndGameTime = 0L;
    }
}