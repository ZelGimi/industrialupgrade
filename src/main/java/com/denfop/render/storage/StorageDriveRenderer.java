package com.denfop.render.storage;

import com.denfop.api.storage.cell.DriveVisualState;
import com.denfop.blockentity.storage.BlockEntityEntityStorageCells;
import com.denfop.render.animation.ElementalGeometry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.Vec3;

public final class StorageDriveRenderer implements BlockEntityRenderer<BlockEntityEntityStorageCells> {
    private static final int[] COLORS = {0, 0x45E875, 0xFFD248, 0xFF4248};
    private static final Vec3[][] DOTS = new Vec3[25][4];

    static {
        for (int i = 0; i < DOTS.length; i++) {
            double x = (13.5 + (i % 5) * 9) / 64.0 - 0.5;
            double y = 0.5 - (13.5 + (i / 5) * 9) / 64.0;
            double r = 1.2 / 64.0;
            DOTS[i][0] = new Vec3(x - r, y - r, 0);
            DOTS[i][1] = new Vec3(x + r, y - r, 0);
            DOTS[i][2] = new Vec3(x + r, y + r, 0);
            DOTS[i][3] = new Vec3(x - r, y + r, 0);
        }
    }

    public StorageDriveRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public int getViewDistance() {
        return 32;
    }

    @Override
    public void render(BlockEntityEntityStorageCells tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        long states = tile.getDriveVisualState();
        if (states == 0 || tile.getLevel() == null) {
            return;
        }
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        var facing = tile.getFacing();
        double dx = camera.x - tile.getBlockPos().getX() - .5;
        double dz = camera.z - tile.getBlockPos().getZ() - .5;
        if (dx * facing.getStepX() + dz * facing.getStepZ() < .48) {
            return;
        }
        pose.pushPose();
        try {
            pose.translate(.5, .5, .5);
            pose.mulPose(Vector3f.YP.rotationDegrees(-facing.toYRot()));
            pose.translate(0, 0, .502);
            VertexConsumer out = buffers.getBuffer(ElementalGeometry.AURA);
            for (int i = 0; i < 25; i++) {
                int state = DriveVisualState.at(states, i);
                if (state == 0) {
                    continue;
                }
                Vec3[] dot = DOTS[i];
                ElementalGeometry.quad(out, pose, dot[0], dot[1], dot[2], dot[3], COLORS[state], 1f);
            }
        } finally {
            pose.popPose();
        }
    }
}
