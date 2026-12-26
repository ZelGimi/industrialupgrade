package com.denfop.render.animation;

import com.denfop.blockentity.base.BlockEntityAntiMagnet;
import com.denfop.blockentity.mechanism.BlockEntityPurifierSoil;
import com.denfop.blockentity.mechanism.generator.things.fluid.BlockEntityAirCollector;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = "industrialupgrade", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class EnvironmentalVisualRegistration {
    private EnvironmentalVisualRegistration() {
    }

    @SubscribeEvent
    @SuppressWarnings("unchecked")
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer((BlockEntityType<BlockEntityAirCollector>) (BlockEntityType<?>)
                BlockBaseMachine3Entity.aircollector.getBlockType(), AirSeparationRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<BlockEntityPurifierSoil>) (BlockEntityType<?>)
                BlockBaseMachine3Entity.purifier_soil.getBlockType(), SoilPurifierRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<BlockEntityAntiMagnet>) (BlockEntityType<?>)
                BlockBaseMachine3Entity.antimagnet.getBlockType(), AntiMagnetRenderer::new);
    }
}
