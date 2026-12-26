package com.denfop.api.primitive;

import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.mechanism.BlockEntityMiniSmeltery;
import com.denfop.blockentity.mechanism.BlockEntityPrimalElectronicsAssembler;
import com.denfop.blockentity.mechanism.BlockEntityPrimalFluidHeater;
import com.denfop.blockentity.mechanism.BlockEntityPrimalFluidIntegrator;
import com.denfop.blockentity.mechanism.BlockEntityPrimalGasChamber;
import com.denfop.blockentity.mechanism.BlockEntityPrimalProgrammingTable;
import com.denfop.blockentity.mechanism.BlockEntityPrimalSolderingMechanism;
import com.denfop.blockentity.mechanism.BlockEntityRefractoryFurnace;


public record PrimitiveOverlayProgress(int current, int maximum, String unit) {
    public PrimitiveOverlayProgress {
        maximum = Math.max(1, maximum);
        current = Math.max(0, Math.min(current, maximum));
    }

    private static PrimitiveOverlayProgress fromFraction(double fraction, int maximum) {
        int max = Math.max(1, maximum);
        double safe = Double.isFinite(fraction) ? Math.max(0.0, Math.min(1.0, fraction)) : 0.0;
        return new PrimitiveOverlayProgress((int) Math.round(safe * max), max, "t");
    }

    public static PrimitiveOverlayProgress get(BlockEntityBase tile) {
        if (tile instanceof BlockEntityMiniSmeltery machine)
            return new PrimitiveOverlayProgress(machine.getPrimitiveProgress(), 100, "");
        if (tile instanceof BlockEntityRefractoryFurnace machine)
            return new PrimitiveOverlayProgress(machine.progress, 150, "");
        if (tile instanceof BlockEntityPrimalFluidHeater machine)
            return fromFraction(machine.getProgress(), machine.operationLength);
        if (tile instanceof BlockEntityPrimalFluidIntegrator machine)
            return fromFraction(machine.getProgress(), machine.operationLength);
        if (tile instanceof BlockEntityPrimalGasChamber machine)
            return fromFraction(machine.getProgress(), machine.operationLength);
        return null;
    }

    public static boolean isPointProgress(BlockEntityBase tile) {
        return tile instanceof BlockEntityPrimalElectronicsAssembler
                || tile instanceof BlockEntityPrimalProgrammingTable
                || tile instanceof BlockEntityPrimalSolderingMechanism;
    }
}
