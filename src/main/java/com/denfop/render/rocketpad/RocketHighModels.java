package com.denfop.render.rocketpad;
import com.denfop.IUItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ModelEvent;
import com.mojang.math.Axis;
import net.minecraft.world.item.ItemDisplayContext;
import java.util.*;

public final class RocketHighModels {
    private static final String[] NAMES = {"rocket", "adv_rocket", "imp_rocket", "per_rocket"};
    private static final double[] BOTTOM = {-1.1068, -0.9121, -0.738, -0.8148};
    private static volatile Map<ModelResourceLocation, BakedModel> lods = Map.of();
    private static final ModelResourceLocation[][] KEYS = new ModelResourceLocation[4][3];
    static {
        for (int t = 2; t < 4; t++)
            for (int l = 1; l <= 2; l++) {
                String path = "item/rover/" + NAMES[t] + "_launch_lod" + l;
                ResourceLocation id = ResourceLocation.fromNamespaceAndPath("industrialupgrade", path);
                KEYS[t][l] = ModelResourceLocation.standalone(id);
            }
    }

    private RocketHighModels() {}

    public static void register(ModelEvent.RegisterAdditional event) {
        for (int t = 2; t < 4; t++)
            for (int l = 1; l <= 2; l++)
                event.register(KEYS[t][l]);
    }

    public static void baked(ModelEvent.BakingCompleted event) {
        Map<ModelResourceLocation, BakedModel> next = new HashMap<>();
        for (int t = 2; t < 4; t++)
            for (int l = 1; l <= 2; l++) {
                BakedModel model = event.getModels().get(KEYS[t][l]);
                if (model != null && model != event.getModelManager().getMissingModel())
                    next.put(KEYS[t][l], model);
            }
        lods = Map.copyOf(next);
    }

    public static ItemStack stack(int tier) {
        return switch (tier) {
            case 1 -> new ItemStack(IUItem.rocket.getItem());
            case 2 -> new ItemStack(IUItem.adv_rocket.getItem());
            case 3 -> new ItemStack(IUItem.imp_rocket.getItem());
            case 4 -> new ItemStack(IUItem.per_rocket.getItem());
            default -> ItemStack.EMPTY;
        };
    }

    public static double bottom(int tier) {
        return BOTTOM[tier - 1];
    }

    public static void draw(int tier, ItemStack item, Level level, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay, double distance) {
        var renderer = Minecraft.getInstance().getItemRenderer();
        int lod = distance > 96 * 96 ? 2 : distance > 32 * 32 ? 1 : 0;
        BakedModel model = tier >= 3 && lod > 0 ? lods.get(KEYS[tier - 1][lod]) : null;
        pose.pushPose();
        try {
            pose.translate(0, -bottom(tier), 0);
            pose.scale(2, 3, 2);
            if (model == null)
                renderer.renderStatic(item, ItemDisplayContext.GROUND, light, overlay, pose, buffers, level,
                        0);
            else
                renderer.render(item, ItemDisplayContext.GROUND, false, pose, buffers, light, overlay, model);
        } finally {
            pose.popPose();
        }
    }
}
