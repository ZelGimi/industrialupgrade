package com.denfop.utils;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.VibrationParticleOption;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.gameevent.BlockPositionSource;





public final class WirelessSignalEffect {

    private static final int PULSE_INTERVAL = 24;
    private static final int TRAVEL_TICKS = 18;

    private WirelessSignalEffect() {
    }

    public static boolean isPulseTick(final BlockEntity tile) {
        return !tile.isRemoved()
                && tile.getLevel() instanceof ServerLevel level
                && Math.floorMod(level.getGameTime() + tile.getBlockPos().hashCode(), PULSE_INTERVAL) == 0;
    }

    public static void emit(final BlockEntity tile) {
        if (!isPulseTick(tile) || !(tile.getLevel() instanceof ServerLevel level)) {
            return;
        }
        final BlockPos pos = tile.getBlockPos();
        level.sendParticles(
                new VibrationParticleOption(new BlockPositionSource(pos.above(3)), TRAVEL_TICKS),
                pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D,
                1, 0.0D, 0.0D, 0.0D, 0.0D
        );
    }
}
