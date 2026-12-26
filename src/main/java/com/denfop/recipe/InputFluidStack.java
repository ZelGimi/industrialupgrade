package com.denfop.recipe;

import com.denfop.componets.Fluids;
import com.denfop.utils.FluidHandlerFix;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

public class InputFluidStack implements IInputItemStack {
    private static volatile FluidHandlerInfo fluidHandlerInfo;

    static {
        fluidHandlerInfo = new FluidHandlerInfo(Collections.emptyList());
    }

    private final Fluid fluid;
    private final int amount;

    public InputFluidStack(Fluid fluid) {
        this(fluid, 1000);
    }

    public InputFluidStack(CompoundTag compoundTag) {
        boolean exist = compoundTag.getBoolean("exist");
        if (exist) {
            ResourceLocation fluidId = new ResourceLocation(compoundTag.getString("Fluid"));
            this.fluid = ForgeRegistries.FLUIDS.getValue(fluidId);
            this.amount = compoundTag.getInt("Amount");
        } else {
            this.fluid = Fluids.EMPTY;
            this.amount = 1;
        }
    }
    boolean isToFluid = false;

    public boolean isToFluid() {
        return isToFluid;
    }

    public IInputItemStack setToFluid(boolean toFluid) {
        isToFluid = toFluid;
        return this;
    }
    public InputFluidStack(FluidStack fluid) {
        this(fluid.getFluid(), fluid.getAmount());
    }

    public InputFluidStack(Fluid fluid, int amount) {
        this.fluid = fluid;
        this.amount = amount;
    }

    public InputFluidStack(FriendlyByteBuf buffer) {
        this(buffer.readFluidStack());
    }

    public static List<ItemStack> getFluidContainer(Fluid fluid) {
        FluidHandlerInfo info = fluidHandlerInfo;

        if (info.items.isEmpty()) {
            synchronized (InputFluidStack.class) {
                info = fluidHandlerInfo;

                if (info.items.isEmpty()) {
                    ArrayList<ItemStack> emptyContainers = new ArrayList<>();

                    for (Item item : BuiltInRegistries.ITEM) {
                        ItemStack source = new ItemStack(item);

                        if (source.isEmpty()) {
                            continue;
                        }

                        try {
                            ItemStack working = source.copy();

                            IFluidHandlerItem handler =
                                    FluidHandlerFix.getFluidHandler(working);

                            if (handler == null) {
                                continue;
                            }

                            handler.drain(
                                    Integer.MAX_VALUE,
                                    IFluidHandler.FluidAction.EXECUTE
                            );

                            ItemStack container = handler.getContainer();

                            if (container == null || container.isEmpty()) {
                                continue;
                            }

                            container = container.copy();

                            if (!FluidUtil.getFluidContained(container).isPresent()) {
                                boolean duplicate = false;

                                for (ItemStack existing : emptyContainers) {
                                    if (ItemStack.isSameItemSameTags(existing, container)) {
                                        duplicate = true;
                                        break;
                                    }
                                }

                                if (!duplicate) {
                                    emptyContainers.add(container);
                                }
                            }
                        } catch (ClassCastException ignored) {
                        }
                    }

                    info = new FluidHandlerInfo(
                            Collections.unmodifiableList(emptyContainers)
                    );

                    fluidHandlerInfo = info;
                }
            }
        }

        if (fluid == null) {
            ArrayList<ItemStack> result = new ArrayList<>();

            for (ItemStack stack : info.items) {
                result.add(stack.copy());
            }

            return result;
        }

        ArrayList<ItemStack> result = new ArrayList<>();

        for (ItemStack emptyContainer : info.items) {
            try {
                ItemStack working = emptyContainer.copy();

                IFluidHandlerItem handler =
                        FluidHandlerFix.getFluidHandler(working);

                if (handler == null) {
                    continue;
                }

                int filledAmount = handler.fill(
                        new FluidStack(fluid, Integer.MAX_VALUE),
                        IFluidHandler.FluidAction.EXECUTE
                );

                if (filledAmount <= 0) {
                    continue;
                }

                ItemStack filledContainer = handler.getContainer();

                if (filledContainer == null || filledContainer.isEmpty()) {
                    continue;
                }

                filledContainer = filledContainer.copy();

                IFluidHandlerItem verifyHandler =
                        FluidHandlerFix.getFluidHandler(filledContainer.copy());

                if (verifyHandler == null) {
                    continue;
                }

                FluidStack storedFluid = verifyHandler.drain(
                        Integer.MAX_VALUE,
                        IFluidHandler.FluidAction.SIMULATE
                );

                if (storedFluid == null
                        || storedFluid.isEmpty()
                        || storedFluid.getFluid() != fluid) {
                    continue;
                }

                boolean duplicate = false;

                for (ItemStack existing : result) {
                    if (ItemStack.isSameItemSameTags(existing, filledContainer)) {
                        duplicate = true;
                        break;
                    }
                }

                if (!duplicate) {
                    result.add(filledContainer);
                }
            } catch (ClassCastException ignored) {
            }
        }

        return result;
    }

    public boolean matches(ItemStack subject) {
        Optional<FluidStack> fs1 = FluidUtil.getFluidContained(subject);
        FluidStack fs = fs1.orElse(null);
        return fs == null && this.fluid == null || fs != null && fs.getFluid() == this.fluid && fs.getAmount() >= this.amount;
    }

    @Override
    public boolean matches(IInputItemStack var1) {
        return equals(var1);
    }

    public int getAmount() {
        return 1;
    }

    public List<ItemStack> getInputs() {
        return getFluidContainer(this.fluid);
    }

    public FluidStack getFluid() {
        return new FluidStack(fluid, amount);
    }

    @Override
    public boolean hasTag() {
        return false;
    }

    @Override
    public TagKey<Item> getTag() {
        return null;
    }

    @Override
    public CompoundTag writeNBT() {
        CompoundTag compoundTag = new CompoundTag();

        compoundTag.putByte("id",(byte) 2);
        compoundTag.putBoolean("exist", fluid != null && !fluid.equals(Fluids.EMPTY) && amount != 0);
        if (fluid != null && !fluid.equals(Fluids.EMPTY)) {
            ResourceLocation fluidId = ForgeRegistries.FLUIDS.getKey(fluid);
            if (fluidId != null) {
                compoundTag.putString("Fluid", fluidId.toString());
                compoundTag.putInt("Amount", amount);
            }
        }

        return compoundTag;
    }

    @Override
    public void growAmount(int count) {
    }

    public boolean equals(Object obj) {
        InputFluidStack other;
        return obj != null && this.getClass() == obj.getClass() && (other = (InputFluidStack) obj).fluid == this.fluid
                && other.amount == this.amount;
    }

    private static class FluidHandlerInfo {
        final List<ItemStack> items;

        FluidHandlerInfo(List<ItemStack> items) {
            this.items = items;
        }
    }
}
