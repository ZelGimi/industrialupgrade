package com.denfop.items.space.teleport;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class TeleportWorldFx {
    private TeleportWorldFx() {}

    public static void chargeTick(
            ServerPlayer player, SpaceTeleportSession session, long remaining) {
        if (player.tickCount % 4 != 0) return;
        ServerLevel level = player.level();
        boolean reverse = session.phase == SpaceTeleportPhase.RETURN_PREP;
        double r = .8 + Math.min(52, Math.max(0, remaining)) * .018;
        double angle = player.tickCount * .15;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + angle;
            level.sendParticles(
                    reverse ? ParticleTypes.PORTAL : ParticleTypes.END_ROD,
                    player.getX() + Math.cos(a) * r,
                    player.getY() + .2 + (i % 3) * .68,
                    player.getZ() + Math.sin(a) * r,
                    1,
                    0,
                    0,
                    0,
                    0);
        }
    }

    public static void pulse(ServerPlayer player, SpaceTeleportFxType type) {
        ServerLevel level = player.level();
        if (type == SpaceTeleportFxType.OUTBOUND_TUNNEL
                || type == SpaceTeleportFxType.RETURN_TUNNEL) {
            level.sendParticles(
                    ParticleTypes.REVERSE_PORTAL,
                    player.getX(),
                    player.getY() + 1,
                    player.getZ(),
                    48,
                    .35,
                    .75,
                    .35,
                    .16);
        } else if (type == SpaceTeleportFxType.ARRIVAL
                || type == SpaceTeleportFxType.RETURN_ARRIVAL) {
            level.sendParticles(
                    ParticleTypes.END_ROD,
                    player.getX(),
                    player.getY() + 1,
                    player.getZ(),
                    40,
                    .45,
                    .7,
                    .45,
                    .12);
            for (int i = 0; i < 20; i++) {
                double a = i * Math.PI / 10;
                level.sendParticles(
                        ParticleTypes.PORTAL,
                        player.getX() + Math.cos(a) * 1.5,
                        player.getY() + .1,
                        player.getZ() + Math.sin(a) * 1.5,
                        1,
                        0,
                        0,
                        0,
                        0);
            }
        }
    }
}
