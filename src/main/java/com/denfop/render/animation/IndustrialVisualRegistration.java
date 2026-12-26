package com.denfop.render.animation;

import com.denfop.blockentity.mechanism.BlockEntityPalletGenerator;
import com.denfop.blockentity.mechanism.BlockEntityReactorSafetyDoom;
import com.denfop.blockentity.storage.BlockEntityEntityStorageCells;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.blocks.mechanism.BlockStorageSystemEntity;
import com.denfop.render.storage.StorageDriveRenderer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = "industrialupgrade", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class IndustrialVisualRegistration {
    private IndustrialVisualRegistration() {
    }

    @SubscribeEvent
    @SuppressWarnings("unchecked")
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer((BlockEntityType<BlockEntityPalletGenerator>) (BlockEntityType<?>)
                BlockBaseMachine3Entity.pallet_generator.getBlockType(), RadioisotopeGeneratorRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<BlockEntityReactorSafetyDoom>) (BlockEntityType<?>)
                BlockBaseMachine3Entity.reactor_safety_doom.getBlockType(), ReactorSafetyDomeRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<BlockEntityEntityStorageCells>) (BlockEntityType<?>)
                BlockStorageSystemEntity.storage_cells.getBlockType(), StorageDriveRenderer::new);
    }
}
