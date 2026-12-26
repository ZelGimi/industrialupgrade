package com.denfop.render.rocketpad;

import com.denfop.IUItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class RocketHighModels {
    public static final double PAD_HEIGHT = 7.0 / 16.0;
    public static final int VIEW_DISTANCE = 256;
    private static final String[] NAMES = {"imp_rocket", "per_rocket"};
    private static final double[] BOTTOM = {-1.1068, -0.9121, -0.738, -0.8148};

    private RocketHighModels() {}

    public static ItemStack stack(int tier) {
        return switch (tier) {
            case 1 -> new ItemStack(IUItem.rocket.getItem());
            case 2 -> new ItemStack(IUItem.adv_rocket.getItem());
            case 3 -> new ItemStack(IUItem.imp_rocket.getItem());
            case 4 -> new ItemStack(IUItem.per_rocket.getItem());
            default -> ItemStack.EMPTY;
        };
    }

    public static void applyModelTransform(PoseStack pose, int tier) {
        pose.translate(0, -BOTTOM[tier - 1], 0);
        pose.scale(2, 3, 2);
    }

    public static ItemStack forDistance(int tier, ItemStack stack, double distanceSquared) {
        if (tier < 3 || distanceSquared <= 32 * 32) {
            return stack;
        }
        int lod = distanceSquared > 96 * 96 ? 2 : 1;
        ItemStack copy = stack.copy();
        copy.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath(
                "industrialupgrade", "rover/" + NAMES[tier - 3] + "_launch_lod" + lod));
        return copy;
    }
}
