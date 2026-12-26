package com.denfop.render.rotor;

import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.mechanism.BlockEntityRotorAssembler;
import com.denfop.blockentity.mechanism.BlockEntityWaterRotorAssembler;
import com.denfop.blockentity.mechanism.RotorAssemblyState;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.items.ItemWindRotor;
import com.denfop.items.ItemWaterRotor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

import java.util.HashMap;
import java.util.Map;

import static com.denfop.blockentity.mechanism.RotorAssemblyState.*;

@EventBusSubscriber(modid = "industrialupgrade", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class RotorAssemblyRenderer implements BlockEntityRenderer<BlockEntityBase> {
    private static final Map<String, ModelResourceLocation> KEYS = new HashMap<>();
    private static Map<String, BakedModel> models = Map.of();

    static {
        for (String type : new String[]{"wind", "water"}) {
            for (String part : new String[]{"left", "right"}) {
                String key = type + "/" + part;
                KEYS.put(key, ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("industrialupgrade",
                        "block/animation/rotor/" + key)));
            }
        }
    }

    private final ModelPart hub = part(CubeListBuilder.create()
            .texOffs(0, 0).addBox(-1.15F, -.65F, -1.15F, 2.3F, 1.3F, 2.3F)
            .texOffs(0, 12).addBox(-.65F, -1.1F, -.65F, 1.3F, 2.2F, 1.3F));
    private final ModelPart windBlade = part(CubeListBuilder.create()
            .texOffs(0, 0).addBox(0F, -.25F, -.42F, 1.15F, .5F, .84F)
            .texOffs(0, 8).addBox(.85F, -.19F, -.9F, 3.65F, .38F, 1.8F)
            .texOffs(0, 20).addBox(4.1F, -.14F, -.67F, .55F, .28F, 1.34F));
    private final ModelPart waterBlade = part(CubeListBuilder.create()
            .texOffs(0, 0).addBox(0F, -.35F, -.55F, 1.15F, .7F, 1.1F)
            .texOffs(0, 8).addBox(.85F, -.33F, -1.05F, 1.5F, .66F, 2.1F)
            .texOffs(0, 18).addBox(2.25F, -.29F, -.8F, 1.25F, .58F, 1.6F)
            .texOffs(0, 28).addBox(3.4F, -.22F, -.5F, 1.0F, .44F, 1.0F));
    private final Map<Integer, ResourceLocation> textures = new HashMap<>();

    public RotorAssemblyRenderer(BlockEntityRendererProvider.Context context) {}

    private static ModelPart part(CubeListBuilder cubes) {
        return new MeshDefinition().getRoot().addOrReplaceChild("part", cubes, PartPose.ZERO).bake(32, 256);
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterAdditional event) {
        for (var key : KEYS.values())
            event.register(key);
    }

    @SubscribeEvent
    public static void bake(ModelEvent.BakingCompleted event) {
        Map<String, BakedModel> next = new HashMap<>();
        for (var entry : KEYS.entrySet()) {
            BakedModel model = event.getModels().get(entry.getValue());
            if (model != null && model != event.getModelManager().getMissingModel())
                next.put(entry.getKey(), model);
        }
        models = Map.copyOf(next);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(BlockBaseMachine3Entity.rotor_assembler.getBlockType(), RotorAssemblyRenderer::new);
        event.registerBlockEntityRenderer(BlockBaseMachine3Entity.water_rotor_assembler.getBlockType(), RotorAssemblyRenderer::new);
    }

    private ResourceLocation texture(int id) {
        return textures.computeIfAbsent(id, key -> {
            Item item = Item.byId(key);
            if (item instanceof ItemWindRotor rotor)
                return rotor.getRotorRenderTexture(new ItemStack(item));
            if (item instanceof ItemWaterRotor rotor)
                return rotor.getRotorRenderTexture(new ItemStack(item));
            return null;
        });
    }

    @Override
    public void render(BlockEntityBase tile, float partial, PoseStack pose, MultiBufferSource buffers, int light,
            int overlay) {
        if (tile.getLevel() == null)
            return;
        final boolean water = tile instanceof BlockEntityWaterRotorAssembler;
        RotorAssemblyState state = water ? ((BlockEntityWaterRotorAssembler) tile).rotorAssembly
                : ((BlockEntityRotorAssembler) tile).rotorAssembly;
        float p = state.renderProgress(tile.getLevel().getGameTime(), partial);
        boolean present = state.itemId() != 0;
        float yaw = switch (tile.getFacing()) {
            case EAST -> -90F;
            case SOUTH -> 180F;
            case WEST -> 90F;
            default -> 0F;
        };
        pose.pushPose();
        pose.translate(.5, 0, .5);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(-.5, 0, -.5);

        float jaw = 0F;
        if (present)
            for (int i = 0; i < 4; i++) {
                float phase = bladePhase(p, i);
                jaw = Math.max(jaw, smooth((phase - .48F) / .24F) * (1F - smooth((phase - .80F) / .18F)));
            }
        drawJaw(tile, water, "left", jaw * 1.55F / 16F, jaw, pose, buffers, light, overlay);
        drawJaw(tile, water, "right", -jaw * 1.55F / 16F, jaw, pose, buffers, light, overlay);

        ResourceLocation texture = present ? texture(state.itemId()) : null;
        if (texture != null) {
            VertexConsumer vertex = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
            float load = smooth(p / .13F);
            float test = smooth((p - .84F) / .16F);
            float rotation = 0F;

            for (int i = 1; i < 4; i++)
                rotation += 90F * smooth(bladePhase(p, i) / .23F);
            rotation += 180F * test;
            pose.pushPose();
            pose.translate(.5,(5.8F + 3F * (1F - load) + 1.6F * test) / 16F, .5);
            pose.mulPose(Axis.YP.rotationDegrees(rotation));
            hub.render(pose, vertex, light, overlay, -1);
            for (int i = 0; i < 4; i++) {
                float phase = bladePhase(p, i);
                if (phase < .25F)
                    continue;
                float approach = smooth((phase - .25F) / .45F);
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(-90F * i));
                pose.translate((1.12F + 1.12F * (1F - approach)) / 16F, .9F * (1F - approach) / 16F, 0);
                pose.mulPose(Axis.XP.rotationDegrees((water ? 19F : 27F) + 20F * (1F - approach)));
                (water ? waterBlade : windBlade).render(pose, vertex, light, overlay, -1);
                pose.popPose();
            }
            pose.popPose();
        }
        pose.popPose();
    }

    private static void drawJaw(BlockEntityBase tile, boolean water, String side, float x, float jaw,
            PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BakedModel model = models.get((water ? "water/" : "wind/") + side);
        if (model == null)
            return;
        pose.pushPose();
        pose.translate(x, -jaw * .30F / 16F, 0);
        Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(
                pose.last(), buffers.getBuffer(RenderType.cutout()), tile.getBlockState(), model,
                1F, 1F, 1F, light, overlay);
        pose.popPose();
    }
}
