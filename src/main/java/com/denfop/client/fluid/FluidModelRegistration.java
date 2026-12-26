package com.denfop.client.fluid;

import com.denfop.Constants;
import com.denfop.blocks.FluidName;
import com.denfop.register.FluidHandler;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.minecraft.client.resources.model.sprite.Material;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.jspecify.annotations.Nullable;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class FluidModelRegistration {

    private static final IClientFluidTypeExtensions FLUID_FOG = new IClientFluidTypeExtensions() {
        @Override
        public void modifyFogRender(Camera camera, @Nullable FogEnvironment environment,
                                    float renderDistance, float partialTick, FogData fog) {
            fog.environmentalStart = 1.0F;
            fog.environmentalEnd = 6.0F;
        }
    };

    private FluidModelRegistration() {}

    @SubscribeEvent
    public static void registerModels(RegisterFluidModelsEvent event) {
        for (FluidName name : FluidName.values()) {
            FluidHandler handler = name.getHandler();
            if (handler == null) {
                continue;
            }
            Material still = new Material(name.getTextureLocation(false));
            Material flowing = new Material(name.getTextureLocation(true));
            event.register(new FluidModel.Unbaked(still, flowing, still, null, null), handler.source, handler.flowing);
        }
    }

    @SubscribeEvent
    public static void registerFog(RegisterClientExtensionsEvent event) {
        for (FluidName name : FluidName.values()) {
            FluidHandler handler = name.getHandler();
            if (handler != null) {
                event.registerFluidType(FLUID_FOG, handler.getFluidType());
            }
        }
    }
}
