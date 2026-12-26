package com.denfop.api.space.dimension.client;

import com.denfop.Constants;
import com.denfop.api.space.dimension.SpaceBodyProfiles;
import com.denfop.api.space.dimension.SpaceDimensionProfile;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.RegisterCustomEnvironmentEffectRendererEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class SpaceClientModEvents {

    static final ContextKey<SpaceSkyRenderer.State> SKY_STATE =
            new ContextKey<>(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "space_sky_state"));

    private SpaceClientModEvents() {}

    @SubscribeEvent
    public static void registerSkybox(RegisterCustomEnvironmentEffectRendererEvent event) {
        event.registerSkyboxRenderer(SpaceDimensionProfile.SKYBOX_RENDERER, new SpaceSkyRenderer());
    }

    @SubscribeEvent
    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        SpaceSkyRenderer.registerPipelines(event);
    }

    @SubscribeEvent
    public static void extractSky(ExtractLevelRenderStateEvent event) {
        Identifier dimension = event.getLevel().dimension().identifier();
        SpaceDimensionProfile profile = dimension.getNamespace().equals(Constants.MOD_ID)
                ? SpaceBodyProfiles.byDimensionPath(dimension.getPath()) : null;
        float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        event.getRenderState().setRenderData(SKY_STATE, profile == null ? null : SpaceSkyRenderer.extract(
                profile, event.getLevel().getGameTime() + (double) partial, event.getCamera().position().y,
                event.getRenderTick(), partial));
    }
}
