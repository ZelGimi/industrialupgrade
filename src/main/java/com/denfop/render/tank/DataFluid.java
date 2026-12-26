package com.denfop.render.tank;


import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.world.level.material.Fluid;

public class DataFluid {

    FluidModel state;
    private Fluid fluid;

    public DataFluid(Fluid fluid) {
        this.fluid = fluid;
    }

    public FluidModel getState() {
        return state;
    }

    public void setState(final FluidModel state) {
        this.state = state;
    }

    public Fluid getFluid() {
        return fluid;
    }

    public void setFluid(final Fluid fluid) {
        this.fluid = fluid;
    }

}
