package com.denfop.componets;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.serialization.StackNbt;

import com.denfop.serialization.LegacyNbt;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.inventory.Inventory;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import com.google.common.base.Predicate;
import com.google.common.base.Predicates;
import com.google.common.base.Supplier;
import com.google.common.base.Suppliers;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.fluids.FluidStack;

import java.io.IOException;
import java.util.*;

public class Fluids extends AbstractComponent {

    public static final Fluid LAVA = net.minecraft.world.level.material.Fluids.LAVA;
    public static final Fluid WATER = net.minecraft.world.level.material.Fluids.WATER;
    public static final Fluid EMPTY = net.minecraft.world.level.material.Fluids.EMPTY;
    protected final List<Fluids.InternalFluidTank> managedTanks = new ArrayList<>();
    protected final List<Supplier<? extends Collection<Fluids.InternalFluidTank>>> unmanagedTanks = new ArrayList();


    private final List<com.denfop.api.recipe.FluidHandlerRecipe> recipeBookHandlers = new ArrayList<>();

    public void registerRecipeBookHandler(com.denfop.api.recipe.FluidHandlerRecipe handler) {
        if (!recipeBookHandlers.contains(handler)) recipeBookHandlers.add(handler);
    }

    public List<com.denfop.api.recipe.FluidHandlerRecipe> getRecipeBookHandlers() {
        return Collections.unmodifiableList(recipeBookHandlers);
    }

    public Fluids(BlockEntityInventory parent) {
        super(parent);
    }

    public static Predicate<Fluid> fluidPredicate(Fluid... fluids) {
        final Collection<Fluid> acceptedFluids;
        if (fluids.length > 10) {
            acceptedFluids = new HashSet<>(Arrays.asList(fluids));
        } else {
            acceptedFluids = Arrays.asList(fluids);
        }
        return acceptedFluids::contains;
    }

    public static Predicate<Fluid> fluidPredicate(List<Fluid> fluids) {
        final Collection<Fluid> acceptedFluids;
        if (fluids != null) {
            if (fluids.size() > 10) {
                acceptedFluids = new HashSet<>(fluids);
            } else {
                acceptedFluids = fluids;
            }
        } else {
            acceptedFluids = new ArrayList<>();
        }

        return acceptedFluids::contains;
    }


    public Fluids.InternalFluidTank addTankInsert(String name, int capacity) {
        return this.addTankInsert(name, capacity, Predicates.alwaysTrue());
    }


    public Fluids.InternalFluidTank addTankInsert(
            String name,
            int capacity,
            Predicate<Fluid> acceptedFluids
    ) {
        return this.addTank(name, capacity, Inventory.TypeItemSlot.INPUT, acceptedFluids);
    }

    public Fluids.InternalFluidTank addTankExtract(String name, int capacity) {
        return this.addTank(name, capacity, Inventory.TypeItemSlot.OUTPUT, Predicates.alwaysTrue());
    }

    public Fluids.InternalFluidTank addTankExtract(String name, int capacity, Predicate<Fluid> acceptedFluids) {
        return this.addTank(name, capacity, Inventory.TypeItemSlot.OUTPUT, acceptedFluids);
    }

    public Fluids.InternalFluidTank addTank(String name, int capacity) {
        return this.addTank(name, capacity, Inventory.TypeItemSlot.INPUT_OUTPUT);
    }

    public Fluids.InternalFluidTank addTank(String name, int capacity, Inventory.TypeItemSlot typeItemSlot) {
        return this.addTank(name, capacity, typeItemSlot, Predicates.alwaysTrue());
    }

    public Fluids.InternalFluidTank addTank(String name, int capacity, Predicate<Fluid> acceptedFluids) {
        return this.addTank(name, capacity, Inventory.TypeItemSlot.INPUT_OUTPUT, acceptedFluids);
    }

    public Fluids.InternalFluidTank addTank(
            String name, int capacity, Predicate<Fluid> acceptedFluids,
            Inventory.TypeItemSlot slot
    ) {
        return this.addTank(name, capacity, slot, acceptedFluids);
    }

    public Fluids.InternalFluidTank addTank(
            String name,
            int capacity,
            Inventory.TypeItemSlot typeItemSlot,
            Predicate<Fluid> acceptedFluids
    ) {
        return this.addTank(name, capacity,
                typeItemSlot.isInput() ? ModUtils.allFacings : Collections.emptySet(),
                typeItemSlot.isOutput() ? ModUtils.allFacings : Collections.emptySet(), acceptedFluids, typeItemSlot
        );
    }

    public Fluids.InternalFluidTank addTank(
            String name,
            int capacity,
            Collection<Direction> inputSides,
            Collection<Direction> outputSides,
            Predicate<Fluid> acceptedFluids, Inventory.TypeItemSlot typeItemSlot
    ) {
        return this.addTank(new Fluids.InternalFluidTank(name, inputSides, outputSides, acceptedFluids, capacity, typeItemSlot));
    }

    boolean hasExtract = false;
    boolean hasInput = false;
    public Fluids.InternalFluidTank addTank(Fluids.InternalFluidTank tank) {
        if (tank.isOutput())
            hasExtract = true;
        if (tank.isInput())
            hasInput = true;
        this.managedTanks.add(tank);
        return tank;
    }

    public boolean isHasExtract() {
        return hasExtract;
    }

    public boolean isHasInput() {
        return hasInput;
    }

    public void addUnmanagedTanks(Fluids.InternalFluidTank tank) {
        this.unmanagedTanks.add(Suppliers.ofInstance(Collections.singleton(tank)));
    }

    public void addUnmanagedTanks(Collection<Fluids.InternalFluidTank> tanks) {
        this.addUnmanagedTankHook(Suppliers.ofInstance(tanks));
    }

    public void addUnmanagedTankHook(Supplier<? extends Collection<Fluids.InternalFluidTank>> suppl) {
        this.unmanagedTanks.add(suppl);
    }

    public void changeConnectivity(Fluids.InternalFluidTank tank, Inventory.TypeItemSlot typeItemSlot) {
        this.changeConnectivity(
                tank,
                typeItemSlot.isInput() ? ModUtils.allFacings : Collections.emptySet(),
                typeItemSlot.isOutput() ? ModUtils.allFacings : Collections.emptySet()
        );
    }

    public void changeConnectivity(
            Fluids.InternalFluidTank tank,
            Collection<Direction> inputSides,
            Collection<Direction> outputSides
    ) {
        assert this.managedTanks.contains(tank);

        tank.inputSides = new ArrayList<>(inputSides);
        tank.outputSides = new ArrayList<>(outputSides);
    }

    public MachineFluidTank getFluidTank(String name) {
        Iterator<InternalFluidTank> var2 = this.getAllTanks().iterator();

        Fluids.InternalFluidTank tank;
        do {
            if (!var2.hasNext()) {
                throw new IllegalArgumentException("Unable to find tank: " + name);
            }

            tank = var2.next();
        } while (!tank.identifier.equals(name));

        return tank;
    }

    public void onContainerUpdate(ServerPlayer player) {
        CustomPacketBuffer buffer = new CustomPacketBuffer(player.registryAccess());
        for (final InternalFluidTank tank : this.managedTanks) {
            CompoundTag subTag = new CompoundTag();
            subTag = StackNbt.writeTank(tank, player.registryAccess(), subTag);
            try {
                EncoderHandler.encode(buffer, subTag);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        this.setNetworkUpdate(player, buffer);
    }

    @Override
    public CustomPacketBuffer updateComponent() {
        CustomPacketBuffer buffer = new CustomPacketBuffer(parent.registryAccess());
        for (final InternalFluidTank tank : this.managedTanks) {
            CompoundTag subTag = new CompoundTag();
            subTag = StackNbt.writeTank(tank, parent.registryAccess(), subTag);
            try {
                EncoderHandler.encode(buffer, subTag);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        return buffer;
    }

    public void onNetworkUpdate(CustomPacketBuffer is) throws IOException {
        for (final InternalFluidTank tank : this.managedTanks) {
            StackNbt.readTank(tank, is.registryAccess(), (CompoundTag) DecoderHandler.decode(is));
        }

    }

    public void readFromNbt(CompoundTag nbt) {

        for (final InternalFluidTank tank : this.managedTanks) {
            if (LegacyNbt.contains(nbt, tank.identifier, 10)) {
                StackNbt.readTank(tank, parent.provider, nbt.getCompoundOrEmpty(tank.identifier));
            }
        }

    }

    public CompoundTag writeToNbt() {
        CompoundTag nbt = new CompoundTag();

        for (final InternalFluidTank tank : this.managedTanks) {
            CompoundTag subTag = new CompoundTag();
            subTag = StackNbt.writeTank(tank, parent.provider, subTag);
            nbt.put(tank.identifier, subTag);
        }

        return nbt;
    }

    @Override
    public Collection<? extends BlockCapability<?, ?>> getProvidedCapabilities(Direction side) {
        return List.of(Capabilities.Fluid.BLOCK);
    }

    @Override
    public <T> T getCapability(BlockCapability<T, Direction> cap, Direction side) {
        if (cap == Capabilities.Fluid.BLOCK) return (T) getFluidTransferHandler(side);
        return super.getCapability(cap, side);
    }

    public ResourceHandler<FluidResource> getFluidTransferHandler(Direction side) {
        List<ResourceHandler<FluidResource>> handlers = new ArrayList<>();
        for (InternalFluidTank tank : getAllTanks()) {
            handlers.add(tank.getSidedTransferHandler(side));
        }
        return new CombinedResourceHandler<>(handlers);
    }

    public ResourceHandler<FluidResource> getReactorBuffer() {
        return getAllTanks().iterator().next().getMenuTransferHandler();
    }

    public List<InternalFluidTank> getManagedTanks() {
        return managedTanks;
    }


    public Iterable<Fluids.InternalFluidTank> getAllTanks() {
        if (this.unmanagedTanks.isEmpty()) {
            return this.managedTanks;
        } else {
            List<Fluids.InternalFluidTank> tanks = new ArrayList<>();
            tanks.addAll(this.managedTanks);

            for (final Supplier<? extends Collection<InternalFluidTank>> unmanagedTank : this.unmanagedTanks) {
                tanks.addAll(unmanagedTank.get());
            }

            return tanks;
        }
    }



    public class InternalFluidTank extends MachineFluidTank {

        protected final String identifier;
        public int modeFluid;
        List<String> fluidList = new ArrayList<>();
        private Inventory.TypeItemSlot typeItemSlot;
        private Predicate<Fluid> acceptedFluids;
        private List<Direction> inputSides;
        private List<Direction> outputSides;
        private boolean canAccept = true;
        protected InternalFluidTank(
                String identifier,
                Collection<Direction> inputSides,
                Collection<Direction> outputSides,
                Predicate<Fluid> acceptedFluids,
                int capacity, Inventory.TypeItemSlot typeItemSlot
        ) {
            super(capacity);
            this.identifier = identifier;
            this.acceptedFluids = acceptedFluids;
            this.inputSides = new ArrayList<>(inputSides);
            this.outputSides = new ArrayList<>(outputSides);
            this.typeItemSlot = typeItemSlot;
            List<Fluid> fluidList1 = BuiltInRegistries.FLUID.stream().filter(acceptedFluids).toList();
            for (Fluid fluid1 : fluidList1) {
                fluidList.add(Localization.translate(fluid1.getFluidType().getDescriptionId()));
            }

        }


        public CustomPacketBuffer writePacket() {
            CustomPacketBuffer packetBuffer = new CustomPacketBuffer(parent.registryAccess());
            try {
                EncoderHandler.encode(packetBuffer, fluid);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            return packetBuffer;
        }

        public void readPacket(CustomPacketBuffer packetBuffer) {
            try {
                this.fluid = (FluidStack) DecoderHandler.decode(packetBuffer);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        public List<String> getFluidList() {
            return fluidList;
        }

        @Override
        protected void onContentsChanged() {
            this.modeFluid = 1;
            Fluids.this.getParent().setChanged();
        }

        public void setTypeItemSlot(final Inventory.TypeItemSlot typeItemSlot) {
            this.typeItemSlot = typeItemSlot;
            if (inputSides != null && outputSides != null) {
                inputSides.clear();
                outputSides.clear();
                this.inputSides.addAll(typeItemSlot.isInput() ? ModUtils.allFacings : Collections.emptySet());
                this.outputSides.addAll(typeItemSlot.isOutput() ? ModUtils.allFacings : Collections.emptySet());
            }
        }

        public boolean isInput() {
            return this.typeItemSlot.isInput();
        }

        public boolean isOutput() {
            return this.typeItemSlot.isOutput();
        }


        @Override
        public boolean isFluidValid(FluidStack stack) {
            return this.acceptsFluid(stack.getFluid());
        }


        public boolean acceptsFluid(Fluid fluid) {
            return this.acceptedFluids.apply(fluid);
        }

        public Predicate<Fluid> getAcceptedFluids() {
            return acceptedFluids;
        }

        public void setAcceptedFluids(final Predicate<Fluid> acceptedFluids) {
            this.acceptedFluids = acceptedFluids;
            List<Fluid> fluidList1 = BuiltInRegistries.FLUID.stream().filter(acceptedFluids).toList();
            fluidList.clear();
            for (Fluid fluid1 : fluidList1) {
                fluidList.add(Localization.translate(fluid1.getFluidType().getDescriptionId()));
            }

        }

        @Override
        public boolean canFill(Direction side) {
            return canAccept && this.inputSides.contains(side);
        }

        @Override
        public boolean canDrain(Direction side) {
            return this.outputSides.contains(side);
        }

        public void setCanAccept(boolean b) {
            this.canAccept = b;
        }

        public String getIdentifier() {
            return identifier;
        }
    }

}
