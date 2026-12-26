package com.denfop.api.space;

import com.denfop.serialization.StackNbt;

import com.denfop.api.space.rovers.enums.EnumTypeRovers;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

public class BaseResource implements IBaseResource {

    private final FluidStack fluidStack;
    private final EnumTypeRovers typeRovers;
    private ItemStack stack;
    private int max;
    private int min;
    private IBody body;
    private int percentplanet;

    public BaseResource(ItemStack stack, int minchance, int maxchance, int percentplanet, IBody body, EnumTypeRovers typeRovers) {
        this.stack = stack;
        this.fluidStack = null;
        this.max = maxchance;
        this.typeRovers = typeRovers;
        this.min = minchance;
        this.body = body;
        this.percentplanet = percentplanet;
        SpaceNet.instance.addResource(this);
    }

    public BaseResource(FluidStack fluidStack, int minchance, int maxchance, int percentplanet, IBody body, EnumTypeRovers typeRovers) {
        this.stack = null;
        this.fluidStack = fluidStack;
        this.max = maxchance;
        this.min = minchance;
        this.body = body;
        this.typeRovers = typeRovers;
        this.percentplanet = percentplanet;
        SpaceNet.instance.addResource(this);
    }

    public BaseResource(CompoundTag tagCompound, HolderLookup.Provider p_323640_) {
        percentplanet = tagCompound.getByteOr("percentplanet", (byte) 0);
        min = tagCompound.getByteOr("min", (byte) 0);
        max = tagCompound.getByteOr("max", (byte) 0);
        if (tagCompound.getBooleanOr("hasItem", false)) {
            stack = StackNbt.readItem(p_323640_, tagCompound.getCompoundOrEmpty("stack"));
        } else {
            stack = null;
        }
        if (tagCompound.getBooleanOr("hasFluid", false)) {
            fluidStack = StackNbt.readFluid(p_323640_, tagCompound.getCompoundOrEmpty("fluidStack"));
        } else {
            fluidStack = null;
        }
        typeRovers = EnumTypeRovers.values()[tagCompound.getByteOr("rovers", (byte) 0)];
    }


    @Override
    public ItemStack getItemStack() {
        return this.stack;
    }

    @Override
    public FluidStack getFluidStack() {
        return fluidStack;
    }

    @Override
    public int getPercentResearchBody() {
        return percentplanet;
    }

    @Override
    public int getChance() {
        return this.min;
    }

    @Override
    public int getMaxChance() {
        return this.max;
    }

    @Override
    public IBody getBody() {
        return this.body;
    }

    @Override
    public int getPercentPanel() {
        return this.percentplanet;
    }

    @Override
    public CompoundTag writeNBTTag(final CompoundTag tagCompound, HolderLookup.Provider p_323640_) {
        tagCompound.putByte("percentplanet", (byte) percentplanet);
        tagCompound.putByte("min", (byte) min);
        tagCompound.putByte("max", (byte) max);
        tagCompound.putByte("rovers", (byte) typeRovers.ordinal());
        tagCompound.putBoolean("hasItem", stack != null);
        if (stack != null) {
            tagCompound.put("stack", StackNbt.writeItem(stack, p_323640_));
        }
        tagCompound.putBoolean("hasFluid", fluidStack != null);
        if (fluidStack != null) {
            tagCompound.put("fluidStack", StackNbt.writeFluid(fluidStack, p_323640_));
        }
        return tagCompound;
    }

    @Override
    public EnumTypeRovers getTypeRovers() {
        return typeRovers;
    }

}
