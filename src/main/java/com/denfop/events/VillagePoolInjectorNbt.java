package com.denfop.events;


import net.minecraft.resources.ResourceKey;
import com.denfop.Constants;
import com.denfop.mixin.access.StructureTemplatePoolAccessor;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.ProcessorLists;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

import java.util.ArrayList;

@EventBusSubscriber(modid = Constants.MOD_ID)
public final class VillagePoolInjectorNbt {

    private VillagePoolInjectorNbt() {
    }

    @SubscribeEvent
    public static void onTagsUpdated(final TagsUpdatedEvent event) {
        if (event.getUpdateCause() != TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) {
            return;
        }

        final HolderLookup.Provider registryAccess = event.getLookupProvider();

        addToPool(
                Identifier.tryBuild("minecraft", "village/plains/houses"),
                Identifier.tryBuild(Constants.MOD_ID, "village/plains/houses/engineer_house"),
                registryAccess,
                3
        );
        addToPool(
                Identifier.tryBuild("minecraft", "village/plains/houses"),
                Identifier.tryBuild(Constants.MOD_ID, "village/plains/houses/mechanic_house"),
                registryAccess,
                3
        );
        addToPool(
                Identifier.tryBuild("minecraft", "village/plains/houses"),
                Identifier.tryBuild(Constants.MOD_ID, "village/plains/houses/metallurg_house"),
                registryAccess,
                3
        );
        addToPool(
                Identifier.tryBuild("minecraft", "village/plains/houses"),
                Identifier.tryBuild(Constants.MOD_ID, "village/plains/houses/chemist_house"),
                registryAccess,
                3
        );
        addToPool(
                Identifier.tryBuild("minecraft", "village/plains/houses"),
                Identifier.tryBuild(Constants.MOD_ID, "village/plains/houses/botanist_house"),
                registryAccess,
                3
        );
        addToPool(
                Identifier.tryBuild("minecraft", "village/plains/houses"),
                Identifier.tryBuild(Constants.MOD_ID, "village/plains/houses/nuclear_house"),
                registryAccess,
                2
        );
        addToPool(
                Identifier.tryBuild("minecraft", "village/plains/houses"),
                Identifier.tryBuild(Constants.MOD_ID, "village/plains/houses/storage_house"),
                registryAccess,
                2
        );
    }


    private static void addToPool(Identifier poolId, Identifier toAdd, HolderLookup.Provider regAccess, int weight) {
        Holder<StructureProcessorList> processor = regAccess.lookupOrThrow(Registries.PROCESSOR_LIST)
                .getOrThrow(ProcessorLists.MOSSIFY_10_PERCENT);
        StructureTemplatePool pool = regAccess.lookupOrThrow(Registries.TEMPLATE_POOL)
                .getOrThrow(ResourceKey.create(Registries.TEMPLATE_POOL, poolId)).value();
        StructureTemplatePoolAccessor poolAccess = (StructureTemplatePoolAccessor) pool;
        if (!(poolAccess.getRawTemplates() instanceof ArrayList)) {
            poolAccess.setRawTemplates(new ArrayList<>(poolAccess.getRawTemplates()));
        }
        SinglePoolElement addedElement = SinglePoolElement.legacy(toAdd.toString(), processor).apply(StructureTemplatePool.Projection.RIGID);
        poolAccess.getRawTemplates().add(Pair.of(addedElement, 6));
        poolAccess.getTemplates().add(addedElement);
    }
}