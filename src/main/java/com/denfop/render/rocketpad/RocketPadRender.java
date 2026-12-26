package com.denfop.render.rocketpad;
import com.denfop.api.space.rovers.api.IRoversItem;
import com.denfop.blockentity.mechanism.BlockEntityRocketLaunchPad;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;

public final class RocketPadRender {
    private static final ItemStack[] PREVIEWS = new ItemStack[4];

    private RocketPadRender() {}

    public static void render(BlockEntityRocketLaunchPad te, float partialTicks, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        if (te.getLevel() == null || RocketLaunchHigh.onPad(te.getLevel(), te.getBlockPos()))
            return;
        if (!(te.roverSlot.get(0).getItem() instanceof IRoversItem rover))
            return;
        int tier = rover.getLevel().ordinal() + 1;
        if (tier < 1 || tier > 4)
            return;
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        var pad = te.getBlockPos();
        double distance = camera.distanceToSqr(pad.getX() + .5, pad.getY() + 7.0 / 16.0, pad.getZ() + .5);
        if (distance > 256 * 256)
            return;
        if (PREVIEWS[tier - 1] == null)
            PREVIEWS[tier - 1] = RocketHighModels.stack(tier);
        pose.pushPose();
        try {
            pose.translate(.5, 7.0 / 16.0, .5);
            RocketHighModels.draw(tier, PREVIEWS[tier - 1], te.getLevel(), pose, buffers, light, overlay, distance);
        } finally {
            pose.popPose();
        }
    }
}
