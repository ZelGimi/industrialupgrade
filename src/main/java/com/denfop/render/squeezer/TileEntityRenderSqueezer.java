package com.denfop.render.squeezer;

import com.denfop.api.transfer.MachineFluidTank;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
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

import com.denfop.blockentity.mechanism.BlockEntitySqueezer;
import com.denfop.render.animation.PrimalMachineAnimation;
import com.denfop.render.RenderFluidBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import static net.minecraft.world.item.ItemDisplayContext.GROUND;

public class TileEntityRenderSqueezer
        implements BlockEntityRenderer<BlockEntitySqueezer, TileEntityRenderSqueezer.State> {
    private final BlockEntityRendererProvider.Context contex;

    public TileEntityRenderSqueezer(BlockEntityRendererProvider.Context p_173636_) {
        this.contex = p_173636_;
    }

    private void prepareRenderState(
            BlockEntitySqueezer tile,
            float partialTicks,
            PoseStack poseStack,
            State bufferSource,
            int packedLight,
            int combinedOverlay) {
        ItemStack itemStack = tile.inputSlotA.get(0);

        if (!itemStack.isEmpty()) {
            poseStack.pushPose();
            if (tile.facing == 4) {
                poseStack.translate(0.48, 0.875, -0.125);
            }
            if (tile.facing == 5) {
                poseStack.translate(0.52, 0.875, 0.89);
            }
            if (tile.facing == 3) {
                poseStack.translate(0, 0.875, 0.48);
            }
            if (tile.facing == 2) {
                poseStack.translate(1, 0.875, 0.3);
            }
            poseStack.mulPose(Axis.XP.rotationDegrees(90));

            bufferSource.item(
                    itemStack, GROUND, packedLight, combinedOverlay, poseStack, tile.getLevel(), 0);
            poseStack.popPose();
        }
        MachineFluidTank tank = tile.fluidTank1;
        FluidStack fluidStack = tank.getFluid();

        if (!fluidStack.isEmpty()) {
            float scale = 1.45f * (tank.getFluidAmount()) * 1F / tank.getCapacity();
            scale = Math.min(scale, 1.45f);
            poseStack.pushPose();
            if (tile.facing == 4) {
                poseStack.translate(0.07 + 0.12, 0.18, 0.6 + 0.08);
            }
            if (tile.facing == 5) {
                poseStack.translate(0.07 + 0.12, 0.18, -0.4 + 0.12);
            }
            if (tile.facing == 2) {
                poseStack.translate(-0.4 + 0.12, 0.18, 0.07 + 0.12);
            }
            if (tile.facing == 3) {
                poseStack.translate(0.6 + 0.08, 0.18, 0.07 + 0.12);
            }
            bufferSource.fluids.add(
                    RenderFluidBlock.extractFluid(
                            fluidStack, tile.getLevel(), tile.getPos(), poseStack, scale, 0.82f));
            poseStack.popPose();
        }
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public AABB getRenderBoundingBox(BlockEntitySqueezer tile) {
        return PrimalMachineAnimation.bounds(tile);
    }

    @Override
    public void extractRenderState(
            BlockEntitySqueezer tile,
            State state,
            float partialTicks,
            Vec3 cameraPosition,
            @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(
                tile, state, partialTicks, cameraPosition, breakProgress);
        var stroke = tile.samplePrimalStroke(partialTicks);
        state.extractParts(
                tile,
                PrimalMachineAnimation.Machine.SQUEEZER,
                partialTicks,
                stroke == null ? 0 : stroke.phase());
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
        state.submitParts(pose, collector);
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

    public static final class State extends PrimalMachineAnimation.State {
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
