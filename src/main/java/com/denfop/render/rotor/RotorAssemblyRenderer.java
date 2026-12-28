package com.denfop.render.rotor;

import com.denfop.render.base.AnimationRenderer;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.mechanism.BlockEntityRotorAssembler;
import com.denfop.blockentity.mechanism.BlockEntityWaterRotorAssembler;
import com.denfop.blockentity.mechanism.RotorAssemblyState;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.items.ItemWindRotor;
import com.denfop.items.ItemWaterRotor;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;
import net.neoforged.neoforge.client.model.standalone.UnbakedStandaloneModel;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.denfop.blockentity.mechanism.RotorAssemblyState.*;

public final class RotorAssemblyRenderer extends AnimationRenderer implements BlockEntityRenderer<BlockEntityBase, RotorAssemblyRenderer.State> {
    private static final List<String> PARTS = List.of("wind/left", "wind/right", "water/left", "water/right");
    private static final StandaloneModelKey<Map<String, List<BlockStateModelPart>>> MODEL_KEY =
            new StandaloneModelKey<>(() -> "industrialupgrade:rotor_assembly");
    private static final int[] NO_TINTS = new int[0];
    private static volatile Map<String, List<BlockStateModelPart>> models = Map.of();

    public static final class State extends BlockEntityRenderState {
        boolean water;
        float progress;
        float yaw;
        @Nullable Identifier texture;
    }

    private final ModelPart hub = part(CubeListBuilder.create()
            .texOffs(0,0).addBox(-1.15F,-.65F,-1.15F,2.3F,1.3F,2.3F)
            .texOffs(0,12).addBox(-.65F,-1.1F,-.65F,1.3F,2.2F,1.3F));
    private final ModelPart windBlade = part(CubeListBuilder.create()
            .texOffs(0,0).addBox(0F,-.25F,-.42F,1.15F,.5F,.84F)
            .texOffs(0,8).addBox(.85F,-.19F,-.9F,3.65F,.38F,1.8F)
            .texOffs(0,20).addBox(4.1F,-.14F,-.67F,.55F,.28F,1.34F));
    private final ModelPart waterBlade = part(CubeListBuilder.create()
            .texOffs(0,0).addBox(0F,-.35F,-.55F,1.15F,.7F,1.1F)
            .texOffs(0,8).addBox(.85F,-.33F,-1.05F,1.5F,.66F,2.1F)
            .texOffs(0,18).addBox(2.25F,-.29F,-.8F,1.25F,.58F,1.6F)
            .texOffs(0,28).addBox(3.4F,-.22F,-.5F,1.0F,.44F,1.0F));
    private final Map<Integer, Identifier> textures = new HashMap<>();

    public RotorAssemblyRenderer(BlockEntityRendererProvider.Context context) {}

    private static ModelPart part(CubeListBuilder cubes) {
        return new MeshDefinition().getRoot().addOrReplaceChild("part", cubes, PartPose.ZERO).bake(32,256);
    }

    private static Identifier modelId(String part) {
        return Identifier.fromNamespaceAndPath("industrialupgrade", "block/animation/rotor/" + part);
    }

    public static void registerModels(ModelEvent.RegisterStandalone event) {
        event.register(MODEL_KEY, new UnbakedStandaloneModel<>() {
            @Override
            public void resolveDependencies(Resolver resolver) {
                for (String part : PARTS) resolver.markDependency(modelId(part));
            }

            @Override
            public Map<String, List<BlockStateModelPart>> bake(ModelBaker baker, ModelDebugName debugName) {
                Map<String, List<BlockStateModelPart>> baked = new HashMap<>();
                for (String part : PARTS) {
                    var model = baker.getModel(modelId(part));
                    var textures = model.getTopTextureSlots();
                    var quads = model.bakeTopGeometry(textures, baker, Variant.SimpleModelState.DEFAULT.asModelState());
                    baked.put(part, List.of(new SimpleModelWrapper(quads, model.getTopAmbientOcclusion(),
                            model.resolveParticleMaterial(textures, baker))));
                }
                return Map.copyOf(baked);
            }
        });
    }

    public static void installModels(ModelEvent.ModifyBakingResult event) {
        models = event.getBakingResult().standaloneModels().get(MODEL_KEY);
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(BlockBaseMachine3Entity.rotor_assembler.getBlockType(), RotorAssemblyRenderer::new);
        event.registerBlockEntityRenderer(BlockBaseMachine3Entity.water_rotor_assembler.getBlockType(), RotorAssemblyRenderer::new);
    }

    private Identifier texture(int id) {
        return textures.computeIfAbsent(id, key -> {
            Item item = Item.byId(key);
            if (item instanceof ItemWindRotor rotor) return rotor.getRotorRenderTexture(new ItemStack(item));
            if (item instanceof ItemWaterRotor rotor) return rotor.getRotorRenderTexture(new ItemStack(item));
            return null;
        });
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BlockEntityBase tile, State state, float partial, Vec3 camera,
                                   @Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(tile, state, partial, camera, breakProgress);
        state.texture = null;
        state.progress = 0;
        if (tile.getLevel() == null) return;
        state.water = tile instanceof BlockEntityWaterRotorAssembler;
        RotorAssemblyState assembly = state.water ? ((BlockEntityWaterRotorAssembler) tile).rotorAssembly
                : ((BlockEntityRotorAssembler) tile).rotorAssembly;
        state.progress = assembly.renderProgress(tile.getLevel().getGameTime(), partial);
        state.texture = assembly.itemId() == 0 ? null : texture(assembly.itemId());
        state.yaw = yaw(tile.getFacing());
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        boolean water = state.water;
        float p = state.progress;
        int light = state.lightCoords;
        pose.pushPose();
        pose.translate(.5,0,.5);
        pose.mulPose(Axis.YP.rotationDegrees(state.yaw));
        pose.translate(-.5,0,-.5);

        float jaw = 0F;
        if (state.texture != null) for (int i=0;i<4;i++) {
            float phase = bladePhase(p,i);
            jaw = Math.max(jaw, RotorAssemblyState.smooth((phase-.48F)/.24F) * (1F-RotorAssemblyState.smooth((phase-.80F)/.18F)));
        }
        drawJaw(water, "left", jaw*1.55F/16F, jaw, pose, collector, light);
        drawJaw(water, "right", -jaw*1.55F/16F, jaw, pose, collector, light);

        Identifier texture = state.texture;
        if (texture != null) {
            var type = RenderTypes.entityCutout(texture);
            float load = RotorAssemblyState.smooth(p/.13F);
            float test = RotorAssemblyState.smooth((p-.84F)/.16F);
            float rotation = 0F;

            for (int i=1;i<4;i++) rotation += 90F*RotorAssemblyState.smooth(bladePhase(p,i)/.23F);
            rotation += 180F*test;
            pose.pushPose();
            pose.translate(.5, (5.8F + 3F*(1F-load) + 1.6F*test)/16F, .5);
            pose.mulPose(Axis.YP.rotationDegrees(rotation));
            collector.submitModelPart(hub, pose, type, light, 0, null);
            for (int i=0;i<4;i++) {
                float phase = bladePhase(p,i);
                if (phase < .25F) continue;
                float approach = RotorAssemblyState.smooth((phase-.25F)/.45F);
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(-90F*i));
                pose.translate((1.12F+1.12F*(1F-approach))/16F, .9F*(1F-approach)/16F, 0);
                pose.mulPose(Axis.XP.rotationDegrees((water ? 19F : 27F) + 20F*(1F-approach)));
                collector.submitModelPart(water ? waterBlade : windBlade, pose, type, light, 0, null);
                pose.popPose();
            }
            pose.popPose();
        }
        pose.popPose();
    }

    private static void drawJaw(boolean water, String side, float x, float jaw,
                                PoseStack pose, SubmitNodeCollector collector, int light) {
        var parts = models.get((water ? "water/" : "wind/") + side);
        if (parts == null) return;
        pose.pushPose();
        pose.translate(x, -jaw * .30F / 16F, 0);
        collector.submitBlockModel(pose, RenderTypes.cutoutMovingBlock(), parts, NO_TINTS, light, 0, 0);
        pose.popPose();
    }
}
