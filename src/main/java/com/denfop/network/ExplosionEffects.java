package com.denfop.network;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;


public final class ExplosionEffects {

    private ExplosionEffects() {}

    public static void send(Level level, Vec3 center, float radius) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        var effect = new ClientboundExplodePacket(center, radius, 0, Optional.empty(),
                ParticleTypes.EXPLOSION, SoundEvents.GENERIC_EXPLODE, WeightedList.of());
        for (ServerPlayer player : serverLevel.players()) {
            if (player.distanceToSqr(center) <= 32.0 * 32.0) {
                player.connection.send(effect);
            }
        }
    }
}
