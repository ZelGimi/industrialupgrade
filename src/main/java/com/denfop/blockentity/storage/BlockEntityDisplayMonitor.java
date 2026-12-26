package com.denfop.blockentity.storage;

import com.denfop.IUItem;
import com.denfop.api.otherenergies.common.EnergyType;
import com.denfop.api.storage.*;
import com.denfop.api.storage.autocrafting.SameStack;
import com.denfop.api.storage.statistics.StorageMonitorStatistics.Snapshot;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockStorageSystemEntity;
import com.denfop.componets.ComponentStorageEnergy;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.PacketUpdateTile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import java.util.List;

public abstract class BlockEntityDisplayMonitor extends BlockEntityInventory implements IMonitor {
    private SameStack selected;
    private SameStack automatic;
    private StorageNetwork network;
    private boolean locked;
    private int mode;
    private Snapshot snapshot = Snapshot.OFFLINE;

    protected BlockEntityDisplayMonitor(BlockStorageSystemEntity type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        addComponent(ComponentStorageEnergy.asBasicSink(EnergyType.STORAGE, this, 0));
    }

    @Override
    public BlockTileEntity getBlock() {
        return IUItem.storageSystem.getBlock(getTeBlock());
    }

    @Override
    public abstract BlockStorageSystemEntity getTeBlock();

    public abstract boolean crafting();

    @Override
    public double getRequiredPower() {
        return crafting() ? 2 : 1;
    }

    public SameStack selectedResource() {
        return selected != null ? selected : automatic;
    }

    public boolean automaticSelection() {
        return crafting() && selected == null && !locked;
    }

    public void selectAutomatically(SameStack candidate) {
        if (!automaticSelection() || candidate == null || candidate.isEmpty())
            return;
        if (automatic != null && automatic.isFluid() == candidate.isFluid() &&
                (candidate.isFluid() ? FluidStack.isSameFluidSameComponents(automatic.getFluidStack(), candidate.getFluidStack())
                :
                ItemStack.isSameItemSameComponents(automatic.getStack(), candidate.getStack())))
            return;
        automatic = candidate.copy();
        automatic.setAmount(1);
        snapshot = Snapshot.OFFLINE;
        sync();
    }

    private String exact(long value) {
        SameStack resource = selectedResource();
        return Long.toString(value) + (resource != null && resource.isFluid() ? " mB" : "");
    }

    public boolean locked() {
        return locked;
    }

    public int mode() {
        return mode;
    }

    public Snapshot snapshot() {
        return snapshot;
    }

    @Override
    public void setStorageNetwork(StorageNetwork value) {
        if (network == value)
            return;
        network = value;
        if (level != null && !level.isClientSide) {
            automatic = null;
            snapshot = Snapshot.OFFLINE;
            sync();
        }
    }

    public void acceptSnapshot(Snapshot value) {
        if (!snapshot.equals(value)) {
            snapshot = value;
            sync();
        }
    }

    private void sync() {
        if (level != null && !level.isClientSide && !isRemoved() && com.denfop.IUCore.network != null && com.denfop.IUCore
                .network.getServer() != null)
            new PacketUpdateTile(this);
    }

    @Override
    public boolean onActivated(Player player, InteractionHand hand, Direction side, Vec3 hit) {
        if (side != getFacing())
            return false;
        if (level == null || level.isClientSide)
            return true;
        if (locked) {
            Snapshot data = snapshot;
            if (!data.powered())
                player.displayClientMessage(Component.translatable("iu.storage.display.offline"), true);
            else if (crafting())
                player.displayClientMessage(Component.translatable("iu.storage.display.jobs", data.jobs(),
                        exact(data.remaining()), exact(data.inFlight())), true);
            else
                player.displayClientMessage(Component.translatable("iu.storage.display.stock", exact(data.quantity()),
                        exact(data.quantity() - data.reserved()), exact(data.reserved())), true);
            return true;
        }
        ItemStack held = player.getItemInHand(hand);
        automatic = null;
        if (held.isEmpty())
            selected = null;
        else {
            FluidStack fluid = FluidUtil.getFluidContained(held).orElse(FluidStack.EMPTY);
            if (!fluid.isEmpty()) {
                FluidStack copy = fluid.copy();
                copy.setAmount(1);
                selected = new SameStack(copy);
            }
            else {
                ItemStack copy = held.copy();
                copy.setCount(1);
                selected = new SameStack(copy);
            }
        }
        snapshot = Snapshot.OFFLINE;
        setChanged();
        sync();
        return true;
    }

    @Override
    public boolean onSneakingActivated(Player player, InteractionHand hand, Direction side, Vec3 hit) {
        if (side != getFacing())
            return false;
        if (level == null || level.isClientSide)
            return true;
        if (player.getItemInHand(hand).isEmpty()) {
            if (!locked && selected == null && automatic != null) {
                selected = automatic.copy();
                automatic = null;
            }
            locked = !locked;
            player.displayClientMessage(Component.translatable(locked ? "iu.storage.display.locked" : "iu.storage.display.unlocked"),
                    true);
        } else if (crafting()) {
            player.displayClientMessage(Component.translatable("iu.storage.display.jobs", snapshot.jobs(),
                    exact(snapshot.remaining()), exact(snapshot.inFlight())), true);
            return true;
        } else {
            mode = (mode + 1) % 4;
            player.displayClientMessage(Component.translatable("iu.storage.display.mode." + mode), true);
        }
        setChanged();
        sync();
        return true;
    }

    @Override
    public List<AABB> getAabbs(boolean collision) {
        return List.of(new AABB(0, 0, 0, 1, 1, 1));
    }

    private net.minecraft.core.HolderLookup.Provider registries() {
        return level != null ? level.registryAccess() : provider;
    }

    private CompoundTag settings() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Locked", locked);
        tag.putInt("Mode", mode);
        if (selected != null && !selected.isEmpty())
            tag.put("Resource", selected.writeToNBT(registries()));
        return tag;
    }

    private void readSettings(CompoundTag tag) {
        locked = tag.getBoolean("Locked");
        mode = Math.floorMod(tag.getInt("Mode"), 4);
        automatic = null;
        selected = tag.contains("Resource") ? SameStack.readFromNBT(tag.getCompound("Resource"), registries())
                : null;
        if (selected != null && selected.isEmpty())
            selected = null;
    }

    @Override
    public CompoundTag writeToNBT(CompoundTag tag) {
        super.writeToNBT(tag);
        tag.put("DisplayMonitor", settings());
        return tag;
    }

    @Override
    public void readFromNBT(CompoundTag tag) {
        super.readFromNBT(tag);
        readSettings(tag.getCompound("DisplayMonitor"));
        snapshot = Snapshot.OFFLINE;
    }

    @Override
    public CustomPacketBuffer writePacket() {
        CustomPacketBuffer packet = super.writePacket();
        CompoundTag tag = settings();
        if (automatic != null && !automatic.isEmpty())
            tag.put("Automatic", automatic.writeToNBT(registries()));
        packet.writeNbt(tag);
        Snapshot s = snapshot;
        packet.writeLong(s.quantity());
        packet.writeLong(s.reserved());
        packet.writeDouble(s.incoming());
        packet.writeDouble(s.outgoing());
        packet.writeLong(s.planned());
        packet.writeLong(s.remaining());
        packet.writeLong(s.inFlight());
        packet.writeInt(s.jobs());
        packet.writeDouble(s.crafted());
        packet.writeBoolean(s.initialKnown());
        packet.writeBoolean(s.ready());
        packet.writeBoolean(s.powered());
        return packet;
    }

    @Override
    public void readPacket(CustomPacketBuffer packet) {
        super.readPacket(packet);
        CompoundTag tag = packet.readNbt();
        if (tag != null) {
            readSettings(tag);
            if (tag.contains("Automatic"))
                automatic = SameStack.readFromNBT(tag.getCompound("Automatic"), registries());
        }
        snapshot = new Snapshot(packet.readLong(), packet.readLong(), packet.readDouble(), packet.readDouble(),
                packet.readLong(), packet.readLong(), packet.readLong(), packet.readInt(), packet.readDouble(),
                packet.readBoolean(), packet.readBoolean(), packet.readBoolean());
    }
}
