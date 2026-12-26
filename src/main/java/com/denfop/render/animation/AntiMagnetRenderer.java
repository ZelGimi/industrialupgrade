package com.denfop.render.animation;

import com.denfop.blockentity.base.BlockEntityAntiMagnet;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Vector3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

public final class AntiMagnetRenderer implements BlockEntityRenderer<BlockEntityAntiMagnet> {
    private static final double TAU = Math.PI * 2;

    public AntiMagnetRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public int getViewDistance() {
        // The original antenna is now a moving part, so keep it at normal terrain distances.
        return 256;
    }

    @Override
    public void render(BlockEntityAntiMagnet tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        if (tile.getLevel() == null) {
            return;
        }
        double now = tile.getLevel().getGameTime() + partial;
        double time = now + (tile.getBlockPos().asLong() & 63);
        pose.pushPose();
        try {
            pose.translate(.5, 1.25, .5);
            pose.mulPose(Vector3f.YP.rotationDegrees((float) ((time * 2.5) % 360)));
            pose.translate(-.5, -1.25, -.5);
            EnvironmentalMachineParts.antenna(buffers.getBuffer(EnvironmentalMachineParts.ANTENNA), pose, light, overlay);
        } finally {
            pose.popPose();
        }
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        double distance = camera.distanceToSqr(tile.getBlockPos().getX() + .5, tile.getBlockPos().getY() + .5,
                tile.getBlockPos().getZ() + .5);
        if (distance >= 48 * 48) {
            return;
        }
        VertexConsumer out = buffers.getBuffer(ElementalGeometry.AURA);
        int count = distance < 24 * 24 ? 20 : 12;
        for (int i = 0; i < 2; i++) {
            double p = (time / 48 + i * .5) % 1;
            ElementalGeometry.ring(out, pose, .28 + p * 1.15, 1.26 + p * .22, time * .025, TAU,
                    count, .008, 0x70BDEB, (float) (.34 * Math.sin(Math.PI * p)));
        }
        BlockPos target = tile.getAntiMagnetVisualTarget();
        long tick = tile.getAntiMagnetVisualTick();
        if (target == null || tick == Long.MIN_VALUE) {
            return;
        }
        double age = Math.max(0, now - tick);
        if (age >= 22 || distance >= 24 * 24) {
            return;
        }
        BlockPos origin = tile.getBlockPos();
        Vec3 start = new Vec3(.5, 1.26, .5);
        Vec3 delta = new Vec3(target.getX() - origin.getX(), target.getY() - origin.getY() - .76,
                target.getZ() - origin.getZ());
        if (delta.lengthSqr() < .01) {
            return;
        }
        double phase = age / 22;
        double strength = Math.sin(Math.PI * phase);
        Vec3 from = start.add(delta.scale(Math.max(0, phase - .15)));
        Vec3 to = start.add(delta.scale(Math.min(1, phase + .10)));
        ElementalGeometry.tube(out, pose, from, to, .027, 0x9EDFFF, (float) (.8 * strength), 4);
        ElementalGeometry.ring(out, pose, .42 + 1.4 * phase, 1.28, 0, TAU,
                24, .018, 0xB4E6FF, (float) (.7 * strength));
    }
}
