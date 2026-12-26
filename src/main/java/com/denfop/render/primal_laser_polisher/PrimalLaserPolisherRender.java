package com.denfop.render.primal_laser_polisher;

import com.denfop.blockentity.mechanism.BlockEntityPrimalLaserPolisher;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.denfop.render.animation.ManualWorkCycle;
import net.minecraft.client.renderer.RenderType;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemStack;

import static net.minecraft.world.item.ItemDisplayContext.GROUND;

public class PrimalLaserPolisherRender implements BlockEntityRenderer<BlockEntityPrimalLaserPolisher> {
    private final BlockEntityRendererProvider.Context contex;

    public PrimalLaserPolisherRender(BlockEntityRendererProvider.Context p_173636_) {
        this.contex = p_173636_;
    }

    @Override
    public void render(BlockEntityPrimalLaserPolisher tile, float partialTicks, PoseStack poseStack,
            MultiBufferSource bufferSource, int packedLight, int combinedOverlay) {
        if (tile.getLevel() == null)
            return;
        double now = tile.getLevel().getGameTime() + Math.max(0, Math.min(1, partialTicks));
        ManualWorkCycle.Frame<ItemStack> frame = tile.primalManualCycle == null
                ? null : tile.primalManualCycle.sample(now);
        ItemStack input = tile.inputSlotA.get(0);
        ItemStack output = tile.outputSlot.get(0);
        ItemStack itemStack = frame != null ? frame.item() : (output.isEmpty() ? input : output);
        if (itemStack.isEmpty())
            return;

        float yaw = switch (tile.getFacing()) {
            case EAST -> -90;
            case SOUTH -> 180;
            case WEST -> 90;
            default -> 0;
        };
        poseStack.pushPose();
        poseStack.translate(.5, .5, .5);
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.translate(-.5, -.5, -.5);

        poseStack.pushPose();
        poseStack.translate(0.5, 0.88, 0.4);
        poseStack.mulPose(Axis.XP.rotationDegrees(90));
        contex.getItemRenderer().renderStatic(itemStack, GROUND,
                packedLight, combinedOverlay, poseStack, bufferSource, tile.getLevel(), 0);
        poseStack.popPose();

        boolean daylight = tile.getLevel().isDay();
        boolean exposed = daylight && tile.getLevel().canSeeSky(tile.getBlockPos().above())
                && tile.getLevel().getBlockState(tile.getBlockPos().above()).isAir();

        if (exposed && (!input.isEmpty() || frame != null)) {
            VertexConsumer light = bufferSource.getBuffer(RenderType.lightning());
            beam(light, poseStack, .5f, 1.40f, .5f, .15f,
                    .5f, 1.22f, .5f, .047f, 255, 224, 147, 24, 60);
        }
        if (frame != null) {
            double phase = frame.phase();

            float power = (float)(smooth(phase / .16) * smooth((1 - phase) / .22));
            if (power > .002f) {
                float scan = (float)(.5 + .073 * Math.sin((smooth(phase) - .5) * Math.PI));
                VertexConsumer light = bufferSource.getBuffer(RenderType.lightning());

                beam(light, poseStack, .5f, 1.21875f, .5f, .042f,
                        scan, .895f, .4f, .020f, 255, 175, 54,(int)(76 * power),(int)(62 * power));
                beam(light, poseStack, .5f, 1.21875f, .5f, .012f,
                        scan, .895f, .4f, .006f, 255, 246, 195,(int)(205 * power),(int)(180 * power));
            }
        }
        poseStack.popPose();
    }

    private static double smooth(double x) {
        x = Math.max(0, Math.min(1, x));
        return x * x * (3 - 2 * x);
    }

    private static void beam(VertexConsumer out, PoseStack pose,
            float x0, float y0, float z0, float w0,
            float x1, float y1, float z1, float w1,
            int r, int g, int b, int a0, int a1) {
        for (int side = 0; side < 4; side++) {
            int next = (side + 1) & 3;
            corner(out, pose, x0, y0, z0, w0, side, r, g, b, a0);
            corner(out, pose, x0, y0, z0, w0, next, r, g, b, a0);
            corner(out, pose, x1, y1, z1, w1, next, r, g, b, a1);
            corner(out, pose, x1, y1, z1, w1, side, r, g, b, a1);
        }
    }

    private static void corner(VertexConsumer out, PoseStack pose, float x, float y, float z,
            float w, int corner, int r, int g, int b, int a) {
        float px = x + ((corner == 0 || corner == 3) ? -w : w);
        float pz = z + (corner < 2 ? -w : w);
        out.addVertex(pose.last().pose(), px, y, pz).setColor(r, g, b, a);
    }

    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox(BlockEntityPrimalLaserPolisher tile) {
        return new net.minecraft.world.phys.AABB(tile.getBlockPos()).expandTowards(0, 0.45, 0);
    }
}
