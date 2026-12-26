package com.denfop.client.fluid;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.FluidStack;

public record FluidAppearance(FluidState state, FluidModel model) {

    public static FluidAppearance of(Fluid fluid) {
        FluidState state = fluid.defaultFluidState();
        FluidModel model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(state);
        return new FluidAppearance(state, model);
    }

    public Identifier stillTexture() {
        return this.model.stillMaterial().sprite().contents().name();
    }

    public Identifier flowingTexture() {
        return this.model.flowingMaterial().sprite().contents().name();
    }

    public int tint() {
        var source = this.model.fluidTintSource();
        return source == null ? -1 : source.color(this.state);
    }

    public int tint(FluidStack stack) {
        var source = this.model.fluidTintSource();
        return source == null ? -1 : source.colorAsStack(stack);
    }

    public int tint(FluidState state, BlockAndTintGetter level, BlockPos pos) {
        var source = this.model.fluidTintSource();
        return source == null ? -1 : source.colorInWorld(state, level.getBlockState(pos), level, pos);
    }
}
