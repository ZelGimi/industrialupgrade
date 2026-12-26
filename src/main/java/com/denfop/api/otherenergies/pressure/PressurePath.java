package com.denfop.api.otherenergies.pressure;

import com.denfop.api.energy.networking.ConductorInfo;
import net.minecraft.core.Direction;

import java.util.LinkedList;
import java.util.List;

public class PressurePath {
    public final List<ConductorInfo> conductors;

    final IPressureSink target;
    final Direction targetDirection;

    PressurePath(IPressureSink sink, Direction facing) {
        this.target = sink;
        this.targetDirection = facing;
        this.conductors = new LinkedList<>();
    }

    public List<ConductorInfo> getConductors() {
        return conductors;
    }


}
