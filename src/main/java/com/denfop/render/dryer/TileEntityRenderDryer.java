package com.denfop.render.dryer;

import com.denfop.blockentity.mechanism.BlockEntityDryer;
import com.denfop.render.RenderFluidBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.denfop.render.animation.SmoothMechanicalValue;
import java.util.WeakHashMap;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import static net.minecraft.world.item.ItemDisplayContext.GROUND;

public class TileEntityRenderDryer implements BlockEntityRenderer<BlockEntityDryer> {
    private final BlockEntityRendererProvider.Context contex;
    private static final boolean VAPOR = !"LOW".equalsIgnoreCase(System.getProperty("industrialupgrade.mechanicalAnimation",
            "HIGH"));
    private final WeakHashMap<BlockEntityDryer, Visual> visuals = new WeakHashMap<>();
    private static final class Visual {
        final SmoothMechanicalValue level = new SmoothMechanicalValue();
        final SmoothMechanicalValue flow = new SmoothMechanicalValue();
        FluidStack fluid = FluidStack.EMPTY;
        long lastTick = Long.MIN_VALUE;
        long lastVapor = Long.MIN_VALUE;
    }

    public TileEntityRenderDryer(BlockEntityRendererProvider.Context p_173636_) {
        this.contex = p_173636_;
    }

    @Override
    public void render(BlockEntityDryer te, float partialTicks, PoseStack poseStack,
            MultiBufferSource bufferSource, int packedLight, int combinedOverlay) {
        if (te.getLevel() == null)
            return;
        FluidTank tank = te.fluidTank1;
        FluidStack actual = tank.getFluid();
        long tick = te.getLevel().getGameTime();
        double now = tick + Math.max(0, Math.min(1, partialTicks));
        Visual visual = visuals.computeIfAbsent(te, t -> new Visual());
        float target = tank.getCapacity() <= 0 ? 0 : (float) SmoothMechanicalValue.clamp((double) tank.getFluidAmount() / tank
                .getCapacity());
        if (visual.lastTick == Long.MIN_VALUE || tick < visual.lastTick) {
            visual.level.reset(target, tick);
            visual.flow.reset(te.getActive() && target > 0 ? 1 : 0, tick);
            visual.lastVapor = tick;
        }
        if (!actual.isEmpty() && (visual.fluid.isEmpty() || visual.fluid.getFluid() != actual.getFluid())) {
            visual.fluid = actual.copy();
            visual.level.reset(target, tick);
        }
        if (visual.lastTick != tick) {
            visual.level.aim(target, tick, 8);
            visual.flow.aim(te.getActive() && target > 0 ? 1 : 0, tick, 6);
            visual.lastTick = tick;
        }
        float height = (float) visual.level.sample(now);
        float flow = (float) visual.flow.sample(now);
        if (!visual.fluid.isEmpty() && height > 0.001f) {
            poseStack.pushPose();
            poseStack.translate(0.17, 1.2, 0.17);
            RenderFluidBlock.renderFluid(visual.fluid, bufferSource, te.getLevel(), te.getPos(), poseStack,
                    height * 0.4f, 0.83f, 0.83f);
            poseStack.popPose();
            poseStack.pushPose();
            poseStack.translate(0.7, 0.7, 0.7);

            float outlet = 0.4f * Math.min(1f, height * 8f) * (0.75f + 0.25f * flow);
            RenderFluidBlock.renderFluid(visual.fluid, bufferSource, te.getLevel(), te.getPos(), poseStack,
                    outlet, 0.3f, 0.3f);
            poseStack.popPose();
        } else if (actual.isEmpty()) {
            visual.fluid = FluidStack.EMPTY;
        }

        if (VAPOR && te.getActive() && target > 0 && tick - visual.lastVapor >= 8 &&
                net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(
                        te.getBlockPos().getX() + 0.5, te.getBlockPos().getY() + 1.0, te.getBlockPos().getZ()
                + 0.5) < 24 * 24) {
            visual.lastVapor = tick;
            te.getLevel().addParticle(net.minecraft.core.particles.ParticleTypes.CLOUD,
                    te.getBlockPos().getX() + 0.5, te.getBlockPos().getY() + 1.65, te.getBlockPos().getZ()
                    + 0.5, 0, 0.025, 0);
        }
        ItemStack itemstack = te.outputSlot.get(0);
        if (!itemstack.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5, 0.65, 0.4);

            poseStack.mulPose(Axis.XP.rotationDegrees(90));
            contex.getItemRenderer().renderStatic(itemstack, GROUND,
                    packedLight, combinedOverlay, poseStack, bufferSource, te.getLevel(), 0);
            poseStack.popPose();
        }
    }
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox(BlockEntityDryer tile) {
        return new net.minecraft.world.phys.AABB(tile.getBlockPos()).inflate(1.0, 2.0, 1.0);
    }
}
