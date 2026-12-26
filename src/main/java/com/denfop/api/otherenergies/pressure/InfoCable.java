package com.denfop.api.otherenergies.pressure;

import net.minecraft.core.Direction;

public class InfoCable {

    private final IPressureConductor conductor;
    private final Direction facing;
    private final InfoCable cable;

    public InfoCable(IPressureConductor conductor, Direction facing, InfoCable cable) {
        this.conductor = conductor;
        this.facing = facing;
        this.cable = cable;
    }

    public Direction getFacing() {
        return facing;
    }

    public IPressureConductor getConductor() {
        return conductor;
    }

    public InfoCable getPrev() {
        return cable;
    }

}
