package com.denfop.render.heat;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.RegisterShadersEvent;

import java.io.IOException;

@Mod.EventBusSubscriber(modid = "industrialupgrade", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public abstract class MachineHeatRenderType extends RenderType {
    private static ShaderInstance shader;

    public static final RenderType LAYER = create(
            "industrialupgrade_machine_heat",
            DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
            256, false, true,
            CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> shader))
                    .setTextureState(BLOCK_SHEET)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setCullState(CULL)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(NO_OVERLAY)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    @SubscribeEvent
    public static void registerShader(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                new ResourceLocation("industrialupgrade", "machine_heat_overlay"), DefaultVertexFormat.NEW_ENTITY),
                loaded -> shader = loaded);
    }

    public static boolean isReady() {
        return shader != null;
    }

    private MachineHeatRenderType(String name, VertexFormat format, VertexFormat.Mode mode,
            int size, boolean affectsCrumbling, boolean sortOnUpload,
            Runnable setup, Runnable clear) {
        super(name, format, mode, size, affectsCrumbling, sortOnUpload, setup, clear);
    }
}
