package com.denfop.render.aerospace;

import com.denfop.api.recipe.MachineRecipe;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.mechanism.BlockEntityProbeAssembler;
import com.denfop.blockentity.mechanism.BlockEntityRocketAssembler;
import com.denfop.blockentity.mechanism.BlockEntitySatelliteAssembler;
import com.denfop.render.animation.EnergyMatterVisual;

import org.jetbrains.annotations.Nullable;

public final class AerospaceSync {

    private AerospaceSync() {}

    @Nullable
    public static EnergyMatterVisual visual(BlockEntityBase tile) {
        return switch (tile) {
            case BlockEntityRocketAssembler assembler -> assembler.aerospaceVisual;
            case BlockEntitySatelliteAssembler assembler -> assembler.aerospaceVisual;
            case BlockEntityProbeAssembler assembler -> assembler.aerospaceVisual;
            default -> null;
        };
    }

    public static void publish(
            BlockEntityBase tile,
            double progress,
            boolean working,
            boolean complete,
            MachineRecipe recipe) {
        var visual = visual(tile);
        if (visual != null) visual.publish(tile, progress, working, complete, recipe);
    }
}
