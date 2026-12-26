package com.denfop.componets.client;

import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.componets.AbstractComponent;
import com.denfop.events.client.GlobalRenderManager;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.mixin.access.LevelRendererAccessor;
import com.denfop.render.base.RenderType;
import com.denfop.utils.Localization;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.io.IOException;
import java.util.List;
import java.util.function.Function;

public class ComponentVisibleArea extends AbstractComponent {
    public AABB aabb;
    private boolean visible;

    public ComponentVisibleArea(BlockEntityBase parent) {
        super(parent);
    }

    @Override
    public void addInformation(ItemStack stack, List<String> tooltip) {
        super.addInformation(stack, tooltip);
        tooltip.add(Localization.translate("component.visible_area.info"));
    }

    @Override
    public CompoundTag writeToNbt() {
        CompoundTag tag = super.writeToNbt();
        tag.putBoolean("visible", visible);
        return tag;
    }

    @Override
    public void readFromNbt(CompoundTag nbt) {
        super.readFromNbt(nbt);
        visible = nbt.getBooleanOr("visible", false);
    }

    @Override
    public void onNetworkUpdate(final CustomPacketBuffer is) throws IOException {
        super.onNetworkUpdate(is);
        this.visible = is.readBoolean();
    }

    public void onContainerUpdate(ServerPlayer player) {
        CustomPacketBuffer buffer = new CustomPacketBuffer(player.registryAccess());
        buffer.writeBoolean(this.visible);
        buffer.flip();
        this.setNetworkUpdate(player, buffer);
    }

    @Override
    public CustomPacketBuffer updateComponent() {
        CustomPacketBuffer packetBuffer = super.updateComponent();
        packetBuffer.writeBoolean(this.visible);
        return packetBuffer;
    }

    @Override
    public boolean onSneakingActivated(Player player, InteractionHand hand) {
        this.visible = !visible;
        if (player instanceof ServerPlayer serverPlayer) {
            onContainerUpdate(serverPlayer);
        }
        return true;
    }

    @Override
    public void onLoaded() {
        super.onLoaded();
        if (parent.getWorld().isClientSide()) {
            GlobalRenderManager.addRender(parent.getWorld(), parent.getPos(), createFunction(this));
        }
    }

    private Function<RenderLevelStageEvent, Void> createFunction(
            ComponentVisibleArea componentVisibleArea) {
        return event -> {
            AABB bounds = componentVisibleArea.aabb;
            if (!componentVisibleArea.visible || bounds == null) {
                return null;
            }

            PoseStack poseStack = event.getPoseStack();
            if (poseStack == null) {
                return null;
            }

            MultiBufferSource.BufferSource buffers =
                    ((LevelRendererAccessor) event.getLevelRenderer())
                            .getRenderBuffers()
                            .bufferSource();

            poseStack.pushPose();
            try {
                poseStack.translate(bounds.minX, bounds.minY, bounds.minZ);
                PoseStack.Pose pose = poseStack.last();
                Matrix4f matrix = pose.pose();

                float x1 = 0.0F;
                float y1 = 0.0F;
                float z1 = 0.0F;
                float x2 = (float) (bounds.maxX - bounds.minX);
                float y2 = (float) (bounds.maxY - bounds.minY);
                float z2 = (float) (bounds.maxZ - bounds.minZ);

                VertexConsumer buffer = buffers.getBuffer(RenderType.QUAD_TRANSPARENT_OVER_WATER);
                float red = 0F, green = 124 / 255F, blue = 170 / 255F, alpha = 0.5F;
                buffer.addVertex(matrix, x1, y1, z1).setColor(red, green, blue, alpha);
                buffer.addVertex(matrix, x2, y1, z1).setColor(red, green, blue, alpha);
                buffer.addVertex(matrix, x2, y1, z2).setColor(red, green, blue, alpha);
                buffer.addVertex(matrix, x1, y1, z2).setColor(red, green, blue, alpha);

                buffer.addVertex(matrix, x1, y2, z1).setColor(red, green, blue, alpha);
                buffer.addVertex(matrix, x1, y2, z2).setColor(red, green, blue, alpha);
                buffer.addVertex(matrix, x2, y2, z2).setColor(red, green, blue, alpha);
                buffer.addVertex(matrix, x2, y2, z1).setColor(red, green, blue, alpha);

                buffer.addVertex(matrix, x1, y1, z2).setColor(red, green, blue, alpha);
                buffer.addVertex(matrix, x2, y1, z2).setColor(red, green, blue, alpha);
                buffer.addVertex(matrix, x2, y2, z2).setColor(red, green, blue, alpha);
                buffer.addVertex(matrix, x1, y2, z2).setColor(red, green, blue, alpha);

                buffer.addVertex(matrix, x1, y1, z1).setColor(red, green, blue, alpha);
                buffer.addVertex(matrix, x1, y2, z1).setColor(red, green, blue, alpha);
                buffer.addVertex(matrix, x2, y2, z1).setColor(red, green, blue, alpha);
                buffer.addVertex(matrix, x2, y1, z1).setColor(red, green, blue, alpha);

                buffer.addVertex(matrix, x1, y1, z1).setColor(red, green, blue, alpha);
                buffer.addVertex(matrix, x1, y1, z2).setColor(red, green, blue, alpha);
                buffer.addVertex(matrix, x1, y2, z2).setColor(red, green, blue, alpha);
                buffer.addVertex(matrix, x1, y2, z1).setColor(red, green, blue, alpha);

                buffer.addVertex(matrix, x2, y1, z1).setColor(red, green, blue, alpha);
                buffer.addVertex(matrix, x2, y2, z1).setColor(red, green, blue, alpha);
                buffer.addVertex(matrix, x2, y2, z2).setColor(red, green, blue, alpha);
                buffer.addVertex(matrix, x2, y1, z2).setColor(red, green, blue, alpha);

                VertexConsumer outline = buffers.getBuffer(RenderTypes.lines());
                blue = 1F;
                alpha = 1F;
                outline.addVertex(matrix, x1, y1, z1)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 1.0F, 0.0F, 0.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x2, y1, z1)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 1.0F, 0.0F, 0.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x1, y1, z1)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 0.0F, 1.0F, 0.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x1, y2, z1)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 0.0F, 1.0F, 0.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x1, y1, z1)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 0.0F, 0.0F, 1.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x1, y1, z2)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 0.0F, 0.0F, 1.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x2, y1, z1)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 0.0F, 1.0F, 0.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x2, y2, z1)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 0.0F, 1.0F, 0.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x2, y2, z1)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, -1.0F, 0.0F, 0.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x1, y2, z1)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, -1.0F, 0.0F, 0.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x1, y2, z1)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 0.0F, 0.0F, 1.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x1, y2, z2)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 0.0F, 0.0F, 1.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x1, y2, z2)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 0.0F, -1.0F, 0.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x1, y1, z2)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 0.0F, -1.0F, 0.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x1, y1, z2)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 1.0F, 0.0F, 0.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x2, y1, z2)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 1.0F, 0.0F, 0.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x2, y1, z2)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 0.0F, 0.0F, -1.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x2, y1, z1)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 0.0F, 0.0F, -1.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x1, y2, z2)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 1.0F, 0.0F, 0.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x2, y2, z2)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 1.0F, 0.0F, 0.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x2, y1, z2)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 0.0F, 1.0F, 0.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x2, y2, z2)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 0.0F, 1.0F, 0.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x2, y2, z1)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 0.0F, 0.0F, 1.0F)
                        .setLineWidth(2.0F);
                outline.addVertex(matrix, x2, y2, z2)
                        .setColor(red, green, blue, alpha)
                        .setNormal(pose, 0.0F, 0.0F, 1.0F)
                        .setLineWidth(2.0F);
            } finally {
                poseStack.popPose();
            }
            return null;
        };
    }

    @Override
    public void onUnloaded() {
        super.onUnloaded();
        if (parent.getWorld().isClientSide()) {
            GlobalRenderManager.removeRender(parent.getWorld(), parent.getPos());
        }
    }
}
