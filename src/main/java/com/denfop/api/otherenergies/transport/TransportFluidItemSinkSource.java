package com.denfop.api.otherenergies.transport;

import com.denfop.api.otherenergies.common.InfoTile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.*;

public class TransportFluidItemSinkSource implements ITransportSource, ITransportSink {

    private static final Direction[] DIRECTIONS = Direction.values();

    private final BlockPos pos;
    private final Level level;
    private final boolean isClientSide;

    private final Map<Direction, ITransportTile> energyConductorMap = new EnumMap<>(Direction.class);
    private final List<InfoTile<ITransportTile>> validReceivers = new ArrayList<>();
    private final List<Integer> energyTickList = new ArrayList<>();
    private boolean hasHashCode = false;
    private int hashCodeSource;
    private long id;
    private int hashCode;

    public TransportFluidItemSinkSource(BlockEntity parent, BlockPos pos) {
        this.pos = pos.immutable();
        this.level = Objects.requireNonNull(parent.getLevel());
        this.isClientSide = level.isClientSide();
    }

    @Override
    public long getIdNetwork() {
        return id;
    }

    @Override
    public void setId(final long id) {
        this.id = id;
    }

    @Override
    public void RemoveTile(ITransportTile tile, final Direction facing1) {
        if (isClientSide) {
            return;
        }

        this.energyConductorMap.remove(facing1);

        final Iterator<InfoTile<ITransportTile>> iter = validReceivers.iterator();
        while (iter.hasNext()) {
            final InfoTile<ITransportTile> tileInfoTile = iter.next();
            if (tileInfoTile.tileEntity.getPos().equals(tile.getPos())) {
                iter.remove();
                break;
            }
        }
    }

    @Override
    public int hashCode() {
        if (!hasHashCode) {
            hasHashCode = true;
            this.hashCode = System.identityHashCode(this);
        }
        return hashCode;
    }

    @Override
    public int getHashCodeSource() {
        return hashCodeSource;
    }

    @Override
    public void setHashCodeSource(final int hashCode) {
        this.hashCodeSource = hashCode;
    }

    @Override
    public Map<Direction, ITransportTile> getTiles() {
        return energyConductorMap;
    }

    @Override
    public List<InfoTile<ITransportTile>> getValidReceivers() {
        return validReceivers;
    }

    @Override
    public void AddTile(ITransportTile tile, final Direction facing1) {
        if (isClientSide) {
            return;
        }

        if (this.energyConductorMap.putIfAbsent(facing1, tile) == null) {
            validReceivers.add(new InfoTile<>(tile, facing1.getOpposite()));
        }
    }

    @Override
    public boolean emitsTo(ITransportAcceptor receiver, Direction side) {
        return receiver instanceof ITransportConductor conductor && supports(conductor, side);
    }

    private boolean supports(ITransportConductor conductor, Direction side) {
        var handler = getHandler(side);
        return conductor.isItem() ? handler.hasItems() : handler.hasFluids();
    }

    @Override
    public TransportItem<?> getOffered(int type, Direction side) {
        var handlers = getHandler(side);
        if (type == 0) {
            var offer = new TransportItem<ItemStack>();
            List<ItemStack> stacks = new ArrayList<>();
            List<Integer> slots = new ArrayList<>();
            var handler = handlers.items();
            if (handler != null) {
                for (int i = 0; i < handler.size(); i++) {
                    var resource = handler.getResource(i);
                    if (!resource.isEmpty()) {
                        try (Transaction probe = Transaction.openRoot()) {
                            int extracted = handler.extract(i, resource, handler.getAmountAsInt(i), probe);
                            if (extracted > 0) {
                                stacks.add(resource.toStack(extracted));
                                slots.add(i);
                            }
                        }
                    }
                }
            }
            offer.setList(stacks);
            offer.setList1(slots);
            return offer;
        }

        var offer = new TransportItem<FluidStack>();
        List<FluidStack> fluids = new ArrayList<>();
        var handler = handlers.fluids();
        if (handler != null) {
            for (int i = 0; i < handler.size(); i++) {
                var resource = handler.getResource(i);
                if (!resource.isEmpty()) {
                    try (Transaction probe = Transaction.openRoot()) {
                        int extracted = handler.extract(i, resource, handler.getAmountAsInt(i), probe);
                        if (extracted > 0) {
                            fluids.add(resource.toStack(extracted));
                        }
                    }
                }
            }
        }
        offer.setList(fluids);
        return offer;
    }

    @Override
    public void draw(Object resource, int slotOrAmount, Direction side) {
        var handler = getHandler(side);
        try (Transaction transaction = Transaction.openRoot()) {
            if (resource instanceof ItemStack item && !item.isEmpty() && handler.items() != null) {
                handler.items().extract(slotOrAmount, ItemResource.of(item), item.getCount(), transaction);
            } else if (resource instanceof FluidStack fluid && !fluid.isEmpty() && handler.fluids() != null) {
                handler.fluids().extract(FluidResource.of(fluid), slotOrAmount, transaction);
            }
            transaction.commit();
        }
    }

    @Override
    public ItemFluidHandler getHandler(Direction side) {
        if (!level.isLoaded(pos)) {
            return ItemFluidHandler.NONE;
        }
        return new ItemFluidHandler(level.getCapability(Capabilities.Item.BLOCK, pos, side),
                level.getCapability(Capabilities.Fluid.BLOCK, pos, side));
    }

    @Override
    public BlockPos getPos() {
        return pos;
    }

    @Override
    public boolean acceptsFrom(ITransportEmitter emitter, Direction side) {
        return emitter instanceof ITransportConductor conductor && supports(conductor, side);
    }

    @Override
    public List<Integer> getDemanded(Direction side) {
        var handler = getHandler(side).items();
        if (handler == null) {
            return List.of();
        }
        List<Integer> slots = new ArrayList<>(handler.size());
        for (int i = 0; i < handler.size(); i++) {
            var resource = handler.getResource(i);
            if (resource.isEmpty() || handler.getAmountAsLong(i) < handler.getCapacityAsLong(i, resource)) {
                slots.add(i);
            }
        }
        return slots;
    }

    @Override
    public boolean isItem() {
        for (Direction side : DIRECTIONS) {
            if (getHandler(side).hasItems()) return true;
        }
        return false;
    }

    @Override
    public boolean isFluid() {
        for (Direction side : DIRECTIONS) {
            if (getHandler(side).hasFluids()) return true;
        }
        return false;
    }

    @Override
    public boolean isSource() {
        return isItem() || isFluid();
    }

    @Override
    public boolean isSink() {
        return isSource();
    }

    @Override
    public List<Integer> getEnergyTickList() {
        return energyTickList;
    }

    @Override
    public boolean isItemSink() {
        return isItem();
    }

    @Override
    public boolean isFluidSink() {
        return isFluid();
    }
}
