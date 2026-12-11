package com.denfop.blockentity.transport.tiles;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Selects the face of the cable's central cube, independently of its connected arms. */
public final class CableFaceTarget {
    private CableFaceTarget() {
    }

    public static AABB getCenter(BlockEntityMultiCable cable) {
        return cable.getAabbs(false).get(0).move(cable.getBlockPos());
    }

    public static Direction selectOrNull(BlockEntityMultiCable cable, Player player) {
        return select(cable, player).orElse(null);
    }

    public static Optional<Direction> select(BlockEntityMultiCable cable, Player player) {
        AABB center = getCenter(cable);
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(8.0));
        Optional<Vec3> intersection = center.clip(eye, end);
        if (intersection.isEmpty()) {
            return Optional.empty();
        }

        Vec3 hit = intersection.get();
        Direction closest = Direction.WEST;
        double distance = Math.abs(hit.x - center.minX);
        double[] distances = {
                Math.abs(hit.y - center.minY), Math.abs(hit.y - center.maxY),
                Math.abs(hit.z - center.minZ), Math.abs(hit.z - center.maxZ),
                Math.abs(hit.x - center.maxX)
        };
        Direction[] faces = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST};
        for (int i = 0; i < faces.length; i++) {
            if (distances[i] < distance) {
                distance = distances[i];
                closest = faces[i];
            }
        }
        return Optional.of(closest);
    }
}
