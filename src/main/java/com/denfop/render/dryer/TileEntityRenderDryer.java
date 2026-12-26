package com.denfop.render.dryer;

import com.denfop.api.transfer.MachineFluidTank;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;
import java.util.IdentityHashMap;
import java.util.EnumMap;
import java.util.Map;

import com.denfop.blockentity.mechanism.BlockEntityDryer;
import com.denfop.render.RenderFluidBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import static net.minecraft.world.item.ItemDisplayContext.GROUND;

public class TileEntityRenderDryer
        implements BlockEntityRenderer<BlockEntityDryer, TileEntityRenderDryer.State> {
    private final BlockEntityRendererProvider.Context contex;

    public TileEntityRenderDryer(BlockEntityRendererProvider.Context p_173636_) {
        this.contex = p_173636_;
    }

    private void prepareRenderState(
            BlockEntityDryer te,
            float partialTicks,
            PoseStack poseStack,
            State bufferSource,
            int packedLight,
            int combinedOverlay) {
        MachineFluidTank tank = te.fluidTank1;
        FluidStack fluidStack = tank.getFluid();
        if (!fluidStack.isEmpty()) {
            final float scale = (te.fluidTank1.getFluidAmount()) * 1F / te.fluidTank1.getCapacity();

            poseStack.pushPose();
            poseStack.translate(0.17, 0, 0.17);
            poseStack.translate(0.0, 1.2, 0.0);
            bufferSource.fluids.add(
                    RenderFluidBlock.extractFluid(
                            fluidStack,
                            te.getLevel(),
                            te.getPos(),
                            poseStack,
                            scale * 0.4f,
                            0.83f));
            poseStack.popPose();

            poseStack.pushPose();
            poseStack.translate(0.1 + 0.6, 0, 0.1 + 0.6);
            poseStack.translate(0.0, 0.7, 0.0);
            bufferSource.fluids.add(
                    RenderFluidBlock.extractFluid(
                            fluidStack, te.getLevel(), te.getPos(), poseStack, 0.4f, 0.3f, 1));
            poseStack.popPose();
        }
        ItemStack itemstack = te.outputSlot.get(0);
        if (!itemstack.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.5, 0.65, 0.4);

            poseStack.mulPose(Axis.XP.rotationDegrees(90));
            bufferSource.item(
                    itemstack, GROUND, packedLight, combinedOverlay, poseStack, te.getLevel(), 0);
            poseStack.popPose();
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
            BlockEntityDryer tile,
            State state,
            float partialTicks,
            Vec3 cameraPosition,
            @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(
                tile, state, partialTicks, cameraPosition, breakProgress);
        state.items.clear();
        state.itemModels.clear();
        state.fluids.clear();
        try {
            prepareRenderState(
                    tile,
                    partialTicks,
                    new PoseStack(),
                    state,
                    state.lightCoords,
                    OverlayTexture.NO_OVERLAY);
        } finally {
            state.itemModels.clear();
        }
    }

    @Override
    public void submit(
            State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        for (var item : state.items) {
            pose.pushPose();
            try {
                pose.mulPose(item.transform());
                item.model().submit(pose, collector, item.light(), item.overlay(), 0);
            } finally {
                pose.popPose();
            }
        }
        for (var fluid : state.fluids) if (fluid != null) fluid.submit(pose, collector);
    }

    public static final class State extends BlockEntityRenderState {
        private final List<ItemPlacement> items = new ArrayList<>();
        private final Map<ItemStack, EnumMap<ItemDisplayContext, ItemStackRenderState>> itemModels =
                new IdentityHashMap<>();
        private final List<RenderFluidBlock.FluidRenderState> fluids = new ArrayList<>();

        private ItemStackRenderState resolveItem(
                ItemStack stack, ItemDisplayContext context, Level level, int seed) {
            if (seed != 0) return resolve(stack, context, level, seed);
            return itemModels
                    .computeIfAbsent(stack, ignored -> new EnumMap<>(ItemDisplayContext.class))
                    .computeIfAbsent(context, ignored -> resolve(stack, context, level, seed));
        }

        private static ItemStackRenderState resolve(
                ItemStack stack, ItemDisplayContext context, Level level, int seed) {
            var model = new ItemStackRenderState();
            Minecraft.getInstance()
                    .getItemModelResolver()
                    .updateForTopItem(model, stack, context, level, null, seed);
            return model;
        }

        private void item(
                ItemStack stack,
                ItemDisplayContext context,
                int light,
                int overlay,
                PoseStack pose,
                Level level,
                int seed) {
            if (!stack.isEmpty())
                itemState(resolveItem(stack, context, level, seed), pose, light, overlay);
        }

        private void itemState(ItemStackRenderState model, PoseStack pose, int light, int overlay) {
            if (!model.isEmpty())
                items.add(
                        new ItemPlacement(model, new Matrix4f(pose.last().pose()), light, overlay));
        }
    }

    private record ItemPlacement(
            ItemStackRenderState model, Matrix4f transform, int light, int overlay) {}
}
