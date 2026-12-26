package com.denfop.render.animation;

import com.denfop.blockentity.base.BlockEntityAntiMagnet;
import com.denfop.blockentity.mechanism.BlockEntityPurifierSoil;
import com.denfop.blockentity.mechanism.generator.things.fluid.BlockEntityAirCollector;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class EnvironmentalVisualRegistration {
    private EnvironmentalVisualRegistration() {
    }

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
