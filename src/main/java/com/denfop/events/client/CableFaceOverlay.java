package com.denfop.events.client;

import com.denfop.IUItem;
import com.denfop.blockentity.transport.tiles.BlockEntityMultiCable;
import com.denfop.blockentity.transport.tiles.CableFaceTarget;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;

import java.util.Optional;

public final class CableFaceOverlay {
    private CableFaceOverlay() {
    }

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.screen != null
                || !player.getMainHandItem().is(IUItem.connect_item.getItem())
                || !(minecraft.hitResult instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK
                || !(minecraft.level.getBlockEntity(hit.getBlockPos()) instanceof BlockEntityMultiCable cable)) {
            return;
        }

        Optional<Direction> selected = CableFaceTarget.select(cable, player);
        if (selected.isEmpty()) {
            return;
        }

        AABB center = CableFaceTarget.getCenter(cable);
        AABB face = switch (selected.get()) {
            case DOWN -> new AABB(center.minX, center.minY, center.minZ, center.maxX, center.minY, center.maxZ);
            case UP -> new AABB(center.minX, center.maxY, center.minZ, center.maxX, center.maxY, center.maxZ);
            case NORTH -> new AABB(center.minX, center.minY, center.minZ, center.maxX, center.maxY, center.minZ);
            case SOUTH -> new AABB(center.minX, center.minY, center.maxZ, center.maxX, center.maxY, center.maxZ);
            case WEST -> new AABB(center.minX, center.minY, center.minZ, center.minX, center.maxY, center.maxZ);
            case EAST -> new AABB(center.maxX, center.minY, center.minZ, center.maxX, center.maxY, center.maxZ);
        };

        PoseStack pose = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);

        try {
            LevelRenderer.renderLineBox(pose, buffers.getBuffer(CableOverlayRenderType.FACE_LINES), face,
                    1.0F, 1.0F, 1.0F, 1.0F);
            buffers.endBatch(CableOverlayRenderType.FACE_LINES);
        } finally {
            pose.popPose();
        }
    }
}
