package com.denfop.render.rolling;

import com.denfop.blockentity.mechanism.BlockEntityRollingMachine;
import com.mojang.blaze3d.vertex.PoseStack;
import com.denfop.render.animation.PrimalMachineAnimation;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

import static net.minecraft.world.item.ItemDisplayContext.GROUND;

public class RenderItemRolling implements BlockEntityRenderer<BlockEntityRollingMachine> {
    private final ItemRenderer itemRenderer;

    public RenderItemRolling(BlockEntityRendererProvider.Context p_173636_) {
        this.itemRenderer = Minecraft.getInstance().getItemRenderer();
    }

    @Override
    public void render(
            BlockEntityRollingMachine tile,
            float partialTicks,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        PrimalMachineAnimation.renderParts(tile, partialTicks, poseStack, bufferSource, packedLight, packedOverlay);
        ItemStack itemstack = tile.inputSlotA.get(0);
        ItemStack workpiece = PrimalMachineAnimation.manualItem(tile, partialTicks, itemstack);
        if (!workpiece.isEmpty()) {
            float motion = PrimalMachineAnimation.rolling(tile, partialTicks);
            boolean block = workpiece.getItem() instanceof net.minecraft.world.item.BlockItem;
            float width = (3.8f - 2f * motion) / 16f;
            float length = (6f + 3f * motion) / 16f;
            float height = (1.25f - .35f * motion) / 16f;
            float yaw = switch (tile.getFacing()) {
                case EAST -> -90;
                case SOUTH -> 180;
                case WEST -> 90;
                default -> 0;
            };
            poseStack.pushPose();
            try {
                poseStack.translate(.5, 13.4 / 16.0, .5);
                poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
                poseStack.scale(width, block ? height : height * 16, length);
                if (!block)
                    poseStack.mulPose(Axis.XP.rotationDegrees(90));
                itemRenderer.renderStatic(workpiece, net.minecraft.world.item.ItemDisplayContext.NONE, packedLight,
                        packedOverlay, poseStack, bufferSource, tile.getLevel(), 0);
            } finally {
                poseStack.popPose();
            }
        }

        if (!itemstack.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0, 0, 0);

            Minecraft mc = Minecraft.getInstance();
            ItemRenderer itemRenderer = mc.getItemRenderer();

            if (itemstack.getCount() > 1) {
                if (tile.getFacing() == Direction.EAST || tile.getFacing() == Direction.WEST) {
                    poseStack.translate(0.5, 1.02, -0.1);
                    poseStack.mulPose(Axis.XP.rotationDegrees(90));
                } else {
                    poseStack.translate(0.1, 1.02, 0.5);
                    poseStack.mulPose(Axis.XP.rotationDegrees(90));
                    poseStack.mulPose(Axis.ZP.rotationDegrees(90));
                }

                for (int i = 0; i < Math.min(16, itemstack.getCount() - 1); i++) {
                    poseStack.translate(0, 0, -0.0075);
                    itemRenderer.renderStatic(itemstack, GROUND, packedLight, packedOverlay, poseStack, bufferSource,
                            tile.getLevel(), 0);
                }
            }

            poseStack.popPose();
        }

        ItemStack itemstack1 = tile.outputSlot.get(0);
        if (!itemstack1.isEmpty() && itemstack1.getCount() > 0) {
            poseStack.pushPose();
            poseStack.translate(0, 0, 0);

            Minecraft mc = Minecraft.getInstance();
            ItemRenderer itemRenderer = mc.getItemRenderer();

            if (tile.getFacing() != Direction.EAST && tile.getFacing() != Direction.WEST) {
                poseStack.translate(1.07, 1.01, 0.5);
            } else {
                poseStack.translate(0.49, 1.01, 0.81);
            }

            poseStack.mulPose(Axis.XP.rotationDegrees(90));
            if (tile.getFacing() != Direction.EAST && tile.getFacing() != Direction.WEST) {
                poseStack.mulPose(Axis.ZP.rotationDegrees(90));
            }

            for (int i = 0; i < Math.min(16, itemstack1.getCount()); i++) {
                poseStack.translate(0, 0, -0.0075);
                itemRenderer.renderStatic(itemstack1, GROUND, packedLight, packedOverlay, poseStack, bufferSource,
                        tile.getLevel(), 0);
            }

            poseStack.popPose();
        }
    }

    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox(BlockEntityRollingMachine tile) {
        return new net.minecraft.world.phys.AABB(tile.getBlockPos()).inflate(1.0, 2.0, 1.0);
    }
}
