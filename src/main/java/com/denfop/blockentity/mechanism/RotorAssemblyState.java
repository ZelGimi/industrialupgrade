package com.denfop.blockentity.mechanism;

import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.items.ItemWaterRotor;
import com.denfop.items.ItemWindRotor;
import com.denfop.network.packet.PacketUpdateFieldTile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class RotorAssemblyState {
    public static final String FIELD = "rotorAssemblyVisual";
    public static final float FIRST_BLADE = .14F;
    public static final float BLADE_DURATION = .17F;
    public static final float WELD_PHASE = .76F;
    private long snapshot;
    private long lastSent = Long.MIN_VALUE;
    private long lastSendTick = Long.MIN_VALUE;
    private float previous, target;
    private long receiveTick;

    public long snapshot() {
        return snapshot;
    }

    public int itemId() {
        return (int) (snapshot >>> 32);
    }

    public boolean running() {
        return (snapshot & 2048L) != 0;
    }

    public static float clamp(float x) {
        return Math.max(0F, Math.min(1F, x));
    }

    public static float smooth(float x) {
        x = clamp(x);
        return x * x * (3F - 2F * x);
    }

    public static float bladePhase(float progress, int blade) {
        return (progress - FIRST_BLADE - blade * BLADE_DURATION) / BLADE_DURATION;
    }

    public static float fraction(int progress, int length) {
        return clamp(progress / (float) Math.max(1, length));
    }

    public void publish(
            BlockEntityBase tile, ItemStack output, int progress, int length, boolean working) {
        if (!(tile.getLevel() instanceof ServerLevel level)) return;
        int id = 0;
        if (progress > 0
                && !output.isEmpty()
                && (output.getItem() instanceof ItemWindRotor
                        || output.getItem() instanceof ItemWaterRotor)) {
            id = Item.getId(output.getItem());
        }
        int amount = id == 0 ? 0 : Math.round(fraction(progress, length) * 1024F);
        long next = ((long) id << 32) | amount | (working && id != 0 ? 2048L : 0L);
        snapshot = next;
        long time = level.getGameTime();
        boolean transition =
                lastSent == Long.MIN_VALUE
                        || (lastSent >>> 32) != (next >>> 32)
                        || ((lastSent ^ next) & 2048L) != 0
                        || amount == 1024
                        || (lastSent & 2047L) > amount;
        if (next != lastSent && (transition || time - lastSendTick >= 2)) {
            new PacketUpdateFieldTile(tile, FIELD, next);
            lastSent = next;
            lastSendTick = time;
        }
    }

    public void accept(BlockEntityBase tile, long next, boolean initial) {
        float newProgress = (next & 2047L) / 1024F;
        long now = tile.getLevel() == null ? 0 : tile.getLevel().getGameTime();
        boolean continuous =
                !initial
                        && (next >>> 32) == (snapshot >>> 32)
                        && newProgress >= target
                        && (next & 2048L) != 0;
        previous = continuous ? renderProgress(now, 0F) : newProgress;
        target = newProgress;
        receiveTick = now;
        snapshot = next;
    }

    public float renderProgress(long now, float partialTick) {
        return previous + (target - previous) * clamp((now - receiveTick + partialTick) / 2F);
    }

    public static void weld(
            BlockEntityBase tile, ItemStack output, int before, int after, int length) {
        if (!(tile.getLevel() instanceof ServerLevel level)
                || output.isEmpty()
                || !(output.getItem() instanceof ItemWindRotor
                        || output.getItem() instanceof ItemWaterRotor)) return;
        float from = fraction(before, length), to = fraction(after, length);
        for (int blade = 0; blade < 4; blade++) {
            float weld = FIRST_BLADE + (blade + WELD_PHASE) * BLADE_DURATION;
            if (from >= weld || to < weld) continue;

            double dx = 1.25D / 16D, dz = 0D;
            switch (tile.getFacing()) {
                case EAST -> {
                    dz = dx;
                    dx = 0D;
                }
                case SOUTH -> dx = -dx;
                case WEST -> {
                    dz = -dx;
                    dx = 0D;
                }
                default -> {}
            }
            BlockPos pos = tile.getBlockPos();
            level.sendParticles(
                    ParticleTypes.ELECTRIC_SPARK,
                    pos.getX() + .5D + dx,
                    pos.getY() + 6.3D / 16D,
                    pos.getZ() + .5D + dz,
                    9,
                    .035D,
                    .035D,
                    .035D,
                    .07D);
            level.sendParticles(
                    ParticleTypes.SMOKE,
                    pos.getX() + .5D + dx,
                    pos.getY() + 6.3D / 16D,
                    pos.getZ() + .5D + dz,
                    1,
                    .015D,
                    .015D,
                    .015D,
                    .015D);
        }
    }
}
