package com.denfop.blockentity.storage;

import com.denfop.IUCore;
import com.denfop.IUItem;
import com.denfop.api.otherenergies.common.EnergyType;
import com.denfop.api.storage.IMonitor;
import com.denfop.api.storage.StorageNetwork;
import com.denfop.api.storage.autocrafting.SameStack;
import com.denfop.api.storage.statistics.StorageMonitorStatistics.Snapshot;
import com.denfop.api.transfer.FluidContainerAccess;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockStorageSystemEntity;
import com.denfop.componets.ComponentStorageEnergy;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.PacketUpdateTile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jspecify.annotations.Nullable;

import java.util.List;

public abstract class BlockEntityDisplayMonitor extends BlockEntityInventory implements IMonitor {
    private static final List<AABB> SHAPE = List.of(new AABB(0, 0, 0, 1, 1, 1));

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
    public BlockTileEntity<?> getBlock() {
        return IUItem.storageSystem.getBlock(getTeBlock());
    }

    public abstract boolean crafting();

    @Override
    public double getRequiredPower() {
        return crafting() ? 2 : 1;
    }

    public @Nullable SameStack selectedResource() {
        return selected != null ? selected : automatic;
    }

    public boolean automaticSelection() {
        return crafting() && selected == null && !locked;
    }

    public void selectAutomatically(@Nullable SameStack candidate) {
        if (!automaticSelection()) return;
        if (automatic == null && candidate == null) return;
        if (automatic != null && candidate != null && sameResource(automatic, candidate)) return;
        automatic = candidate == null ? null : candidate.copy();
        if (automatic != null) automatic.setAmount(1);
        sync();
    }

    private static boolean sameResource(SameStack first, SameStack second) {
        if (first.isFluid() != second.isFluid()) return false;
        return first.isFluid() ? FluidStack.isSameFluidSameComponents(first.getFluidStack(), second.getFluidStack())
                : ItemStack.isSameItemSameComponents(first.getStack(), second.getStack());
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
        if (network == value) return;
        network = value;
        if (level != null && !level.isClientSide()) {
            boolean hadAutomatic = automatic != null;
            automatic = null;
            acceptSnapshot(Snapshot.OFFLINE);
            if (hadAutomatic) sync();
        }
    }

    public void acceptSnapshot(Snapshot value) {
        if (level != null && !level.isClientSide() && !isRemoved() && getActive() != value.powered()) {
            setActive(value.powered());
        }
        if (!snapshot.equals(value)) {
            snapshot = value;
            sync();
        }
    }

    private void sync() {
        if (level != null && !level.isClientSide() && !isRemoved()
                && IUCore.network != null && IUCore.network.getServer() != null) {
            new PacketUpdateTile(this);
        }
    }

    @Override
    public boolean onActivated(Player player, InteractionHand hand, Direction side, Vec3 hit) {
        if (side != getFacing()) return false;
        if (level == null || level.isClientSide()) return true;
        if (locked) {
            showDetails(player);
            return true;
        }
        ItemStack held = player.getItemInHand(hand);
        automatic = null;
        selected = null;
        if (!held.isEmpty()) {
            FluidStack fluid = FluidContainerAccess.previewDrain(held, Integer.MAX_VALUE);
            selected = fluid.isEmpty() ? new SameStack(held.copyWithCount(1)) : new SameStack(fluid.copyWithAmount(1));
        }
        updateSelection();
        return true;
    }

    @Override
    public boolean onSneakingActivated(Player player, InteractionHand hand, Direction side, Vec3 hit) {
        if (side != getFacing()) return false;
        if (level == null || level.isClientSide()) return true;
        if (player.getItemInHand(hand).isEmpty()) {
            if (!locked && automatic != null) {
                selected = automatic;
                automatic = null;
            }
            locked = !locked;
            player.sendOverlayMessage(Component.translatable(locked ? "iu.storage.display.locked" : "iu.storage.display.unlocked"));
        } else if (crafting()) {
            showDetails(player);
            return true;
        } else {
            mode = (mode + 1) % 4;
            player.sendOverlayMessage(Component.translatable("iu.storage.display.mode." + mode));
        }
        setChanged();
        sync();
        return true;
    }

    private void updateSelection() {
        snapshot = Snapshot.OFFLINE;
        setChanged();
        sync();
    }

    private void showDetails(Player player) {
        if (!snapshot.powered()) {
            player.sendOverlayMessage(Component.translatable("iu.storage.display.offline"));
        } else if (crafting()) {
            player.sendOverlayMessage(Component.translatable("iu.storage.display.jobs", snapshot.jobs(),
                    exact(snapshot.remaining()), exact(snapshot.inFlight())));
        } else {
            player.sendOverlayMessage(Component.translatable("iu.storage.display.stock", exact(snapshot.quantity()),
                    exact(snapshot.quantity() - snapshot.reserved()), exact(snapshot.reserved())));
        }
    }

    private String exact(long quantity) {
        SameStack resource = selectedResource();
        return Long.toString(quantity) + (resource != null && resource.isFluid() ? " mB" : "");
    }

    @Override
    public List<AABB> getAabbs(boolean collision) {
        return SHAPE;
    }

    private HolderLookup.Provider registries() {
        return level == null ? provider : level.registryAccess();
    }

    private CompoundTag settings() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Locked", locked);
        tag.putInt("Mode", mode);
        if (selected != null) tag.put("Resource", selected.writeToNBT(registries()));
        return tag;
    }

    private void readSettings(CompoundTag tag) {
        locked = tag.getBooleanOr("Locked", false);
        mode = Math.floorMod(tag.getIntOr("Mode", 0), 4);
        selected = readResource(tag, "Resource");
    }

    private @Nullable SameStack readResource(CompoundTag tag, String key) {
        if (!tag.contains(key)) return null;
        SameStack resource = SameStack.readFromNBT(tag.getCompoundOrEmpty(key), registries());
        return resource.isEmpty() ? null : resource;
    }

    @Override
    public CompoundTag writeToNBT(CompoundTag tag) {
        CompoundTag result = super.writeToNBT(tag);
        result.put("DisplayMonitor", settings());
        return result;
    }

    @Override
    public void readFromNBT(CompoundTag tag) {
        super.readFromNBT(tag);
        readSettings(tag.getCompoundOrEmpty("DisplayMonitor"));
        automatic = null;
        snapshot = Snapshot.OFFLINE;
    }

    @Override
    public CustomPacketBuffer writePacket() {
        CustomPacketBuffer packet = super.writePacket();
        CompoundTag tag = settings();
        if (automatic != null) tag.put("Automatic", automatic.writeToNBT(registries()));
        packet.writeNbt(tag);
        packet.writeLong(snapshot.quantity());
        packet.writeLong(snapshot.reserved());
        packet.writeDouble(snapshot.incoming());
        packet.writeDouble(snapshot.outgoing());
        packet.writeLong(snapshot.planned());
        packet.writeLong(snapshot.remaining());
        packet.writeLong(snapshot.inFlight());
        packet.writeInt(snapshot.jobs());
        packet.writeDouble(snapshot.crafted());
        packet.writeBoolean(snapshot.initialKnown());
        packet.writeBoolean(snapshot.ready());
        packet.writeBoolean(snapshot.powered());
        return packet;
    }

    @Override
    public void readPacket(CustomPacketBuffer packet) {
        super.readPacket(packet);
        CompoundTag tag = packet.readNbt();
        if (tag != null) {
            readSettings(tag);
            automatic = readResource(tag, "Automatic");
        }
        snapshot = new Snapshot(packet.readLong(), packet.readLong(), packet.readDouble(), packet.readDouble(),
                packet.readLong(), packet.readLong(), packet.readLong(), packet.readInt(), packet.readDouble(),
                packet.readBoolean(), packet.readBoolean(), packet.readBoolean());
    }
}
