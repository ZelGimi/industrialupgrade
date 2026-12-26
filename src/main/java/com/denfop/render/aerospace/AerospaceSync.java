package com.denfop.render.aerospace;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.mechanism.*;
import com.denfop.api.recipe.MachineRecipe;
import com.denfop.render.animation.EnergyMatterVisual;

public final class AerospaceSync {
    public static EnergyMatterVisual visual(BlockEntityBase tile) {
        if (tile instanceof BlockEntityRocketAssembler a)
            return a.aerospaceVisual;
        if (tile instanceof BlockEntitySatelliteAssembler a)
            return a.aerospaceVisual;
        if (tile instanceof BlockEntityProbeAssembler a)
            return a.aerospaceVisual;
        return null;
    }

    public static void publish(BlockEntityBase tile, double p, boolean work, boolean done, MachineRecipe recipe) {
        EnergyMatterVisual v = visual(tile);
        if (v != null)
            v.publish(tile, p, work, done, recipe, 0);
    }
}
