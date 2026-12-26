package com.denfop.render.compressor;

import com.denfop.IUItem;
import com.denfop.blockentity.mechanism.BlockEntityCompressor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.denfop.render.animation.PrimalMachineAnimation;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.ClientHooks;

import static net.minecraft.world.item.ItemDisplayContext.FIXED;
import static net.minecraft.world.item.ItemDisplayContext.GROUND;

public class TileEntityRenderCompressor implements BlockEntityRenderer<BlockEntityCompressor> {
    private final BlockEntityRendererProvider.Context contex;
    private ItemStack stack;

    public TileEntityRenderCompressor(BlockEntityRendererProvider.Context p_173636_) {
        this.contex = p_173636_;
    }

    @Override
    public void render(BlockEntityCompressor te, float partialTicks, PoseStack poseStack,
            MultiBufferSource bufferSource, int packedLight, int combinedOverlay) {
        PrimalMachineAnimation.renderParts(te, partialTicks, poseStack, bufferSource, packedLight, combinedOverlay);
        if (te.durability == 0) {
            if (this.stack == null)
                this.stack = new ItemStack(IUItem.crafting_elements.getStack(76));
            poseStack.pushPose();
            renderItem(stack, te.getLevel(), poseStack, bufferSource, packedLight, combinedOverlay, partialTicks);
            poseStack.popPose();
        }

        ItemStack idle = te.outputSlot.get(0).isEmpty() ? te.inputSlotA.get(0) : te.outputSlot.get(0);
        ItemStack workpiece = PrimalMachineAnimation.manualItem(te, partialTicks, idle);
        if (workpiece.isEmpty())
            return;
        float pressure = PrimalMachineAnimation.manualPressure(te, partialTicks);
        boolean block = workpiece.getItem() instanceof BlockItem;
        float height = (float) com.denfop.render.animation.ManualWorkCycle.compressorHeight(block, pressure);
        float width = (float) com.denfop.render.animation.ManualWorkCycle.compressorWidth(block, pressure);
        float yaw = switch (te.getFacing()) {
            case EAST -> -90;
            case SOUTH -> 180;
            case WEST -> 90;
            default -> 0;
        };
        poseStack.pushPose();
        try {
            poseStack.translate(.5, 6.5 / 16.0 + height / 2, .5);
            poseStack.mulPose(Axis.YP.rotationDegrees(yaw));

            poseStack.scale(width, block ? height : height * 16, width);
            if (!block)
                poseStack.mulPose(Axis.XP.rotationDegrees(90));
            contex.getItemRenderer().renderStatic(workpiece, net.minecraft.world.item.ItemDisplayContext.NONE,
                    packedLight, combinedOverlay, poseStack, bufferSource, te.getLevel(), 0);
        } finally {
            poseStack.popPose();
        }
    }

    private int transformModelCount(PoseStack poseStack, float partialTicks, Level level) {
        int modelCount = 1;
        float offsetY = 1.0F;

        poseStack.translate(0.5, 0.25F * offsetY + 0.25, 0.5);

        poseStack.scale(0.4F, 0.4F, 0.4F);

        float rotation = (float)((level.getGameTime() % 180 + partialTicks) * 2.0);

        poseStack.mulPose(Axis.YP.rotationDegrees(rotation));

        return modelCount;
    }

    public void renderItem(ItemStack itemStack, Level level, PoseStack poseStack, MultiBufferSource buffer,
            int light, int overlay, float partialTicks) {
        if (itemStack.isEmpty()) {
            return;
        }

        BakedModel bakedModel = this.contex.getItemRenderer().getModel(itemStack, level, null, 0);
        RandomSource random = level.random;
        if (bakedModel != null) {
            boolean isGui3d = bakedModel.isGui3d();

            poseStack.pushPose();
            poseStack.translate(0, 2, 0);

            int count = transformModelCount(poseStack, partialTicks, level);

            for (int i = 0; i < 1; ++i) {
                poseStack.pushPose();

                if (isGui3d) {
                    if (i > 0) {
                        float xOffset = (random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                        float yOffset = (random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                        float zOffset = (random.nextFloat() * 2.0F - 1.0F) * 0.15F;
                        poseStack.translate(xOffset, yOffset, zOffset);
                    }
                } else {
                    if (i > 0) {
                        float xOffset = (random.nextFloat() * 2.0F - 1.0F) * 0.075F;
                        float yOffset = (random.nextFloat() * 2.0F - 1.0F) * 0.075F;
                        poseStack.translate(xOffset, yOffset, 0.0F);
                    }
                }

                BakedModel transformedModel = ClientHooks.handleCameraTransforms(new PoseStack(),
                        bakedModel,
                        GROUND,
                        false
                );
                contex.getItemRenderer().render(itemStack, FIXED, false, poseStack, buffer, light, overlay,
                        transformedModel);
                poseStack.popPose();
            }

            poseStack.popPose();
        }
    }

    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox(BlockEntityCompressor tile) {
        return new net.minecraft.world.phys.AABB(tile.getBlockPos()).inflate(1.0, 2.0, 1.0);
    }
}
