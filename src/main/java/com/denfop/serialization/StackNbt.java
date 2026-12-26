package com.denfop.serialization;

import com.denfop.api.transfer.MachineFluidTank;
import com.mojang.logging.LogUtils;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.neoforge.fluids.FluidStack;
import org.slf4j.Logger;


public final class StackNbt {

    private static final Logger LOGGER = LogUtils.getLogger();

    private StackNbt() {}

    public static ItemStack readItem(HolderLookup.Provider registries, Tag source) {
        return ItemStack.OPTIONAL_CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), source)
                .resultOrPartial(error -> LOGGER.error("Invalid item stack in Industrial Upgrade data: {}", error))
                .orElse(ItemStack.EMPTY);
    }

    public static FluidStack readFluid(HolderLookup.Provider registries, Tag source) {
        return FluidStack.OPTIONAL_CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), source)
                .resultOrPartial(error -> LOGGER.error("Invalid fluid stack in Industrial Upgrade data: {}", error))
                .orElse(FluidStack.EMPTY);
    }

    public static Tag writeItem(ItemStack item, HolderLookup.Provider registries) {
        return ItemStack.OPTIONAL_CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), item).getOrThrow();
    }

    public static Tag writeItem(ItemStack item, HolderLookup.Provider registries, Tag prefix) {
        return item.isEmpty() ? prefix
                : ItemStack.CODEC.encode(item, registries.createSerializationContext(NbtOps.INSTANCE), prefix).getOrThrow();
    }

    public static Tag writeFluid(FluidStack fluid, HolderLookup.Provider registries) {
        return FluidStack.OPTIONAL_CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), fluid).getOrThrow();
    }

    public static Tag writeFluid(FluidStack fluid, HolderLookup.Provider registries, Tag prefix) {
        return fluid.isEmpty() ? prefix
                : FluidStack.CODEC.encode(fluid, registries.createSerializationContext(NbtOps.INSTANCE), prefix).getOrThrow();
    }

    public static void readInventory(CompoundTag source, NonNullList<ItemStack> items,
                                     HolderLookup.Provider registries) {
        try (ProblemReporter.ScopedCollector problems = new ProblemReporter.ScopedCollector(LOGGER)) {
            ContainerHelper.loadAllItems(TagValueInput.create(problems, registries, source), items);
        }
    }

    public static void writeInventory(CompoundTag destination, NonNullList<ItemStack> items,
                                      HolderLookup.Provider registries) {
        ProblemReporter.Collector problems = new ProblemReporter.Collector();
        TagValueOutput output = TagValueOutput.createWithContext(problems, registries);
        ContainerHelper.saveAllItems(output, items);
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException("Invalid inventory: " + problems.getReport());
        }
        destination.put(ContainerHelper.TAG_ITEMS, output.buildResult().getListOrEmpty(ContainerHelper.TAG_ITEMS));
    }

    public static MachineFluidTank readTank(MachineFluidTank tank, HolderLookup.Provider registries, CompoundTag source) {
        tank.setFluid(readFluid(registries, source.getCompoundOrEmpty("Fluid")));
        return tank;
    }

    public static CompoundTag writeTank(MachineFluidTank tank, HolderLookup.Provider registries, CompoundTag destination) {
        FluidStack fluid = tank.getFluid();
        if (!fluid.isEmpty()) {
            destination.put("Fluid", writeFluid(fluid, registries));
        }
        return destination;
    }
}
