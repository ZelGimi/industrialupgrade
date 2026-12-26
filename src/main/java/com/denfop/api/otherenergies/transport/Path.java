package com.denfop.api.otherenergies.transport;


import net.minecraft.core.Direction;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;

public class Path {


    final ITransportSink target;

    final Direction targetDirection;
    Direction firstSide;

    ITransportConductor first = null;

    ITransportConductor end = null;

    Path(ITransportSink sink, Direction facing) {
        this.target = sink;
        this.targetDirection = facing;
        this.firstSide = null;
    }

    public ResourceHandler<ItemResource> getHandler() {
        return target.getHandler(targetDirection).items();
    }


    public ResourceHandler<FluidResource> getFluidHandler() {
        return target.getHandler(targetDirection).fluids();
    }

}
