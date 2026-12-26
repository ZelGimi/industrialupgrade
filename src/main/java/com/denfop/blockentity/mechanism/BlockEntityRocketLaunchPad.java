package com.denfop.blockentity.mechanism;

import net.minecraft.core.UUIDUtil;
import com.denfop.serialization.LegacyNbt;
import com.denfop.IUCore;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.api.recipe.InventoryOutput;
import com.denfop.api.space.research.api.IRocketLaunchPad;
import com.denfop.api.space.research.event.RocketPadLoadEvent;
import com.denfop.api.space.research.event.RocketPadUnLoadEvent;
import com.denfop.api.space.rovers.api.IRoversItem;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.FluidName;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.componets.Energy;
import com.denfop.componets.Fluids;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMenuRocketLaunchPad;
import com.denfop.inventory.Inventory;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.PacketUpdateFieldTile;
import com.denfop.screen.ScreenRocketLaunchPad;
import com.denfop.utils.ElectricItem;
import com.denfop.utils.FluidHandlerFix;
import com.denfop.utils.ModUtils;
import com.denfop.world.WorldBaseGen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;


public class BlockEntityRocketLaunchPad extends BlockEntityInventory implements IRocketLaunchPad {

    private static final List<AABB> aabbs = Collections.singletonList(new AABB(-1, 0.0D, -1, 2, 2.0D,
            2
    ));
    public final InventoryOutput outputSlot;
    public final Inventory roverSlot;
    public final Energy energy;
    public final Fluids fluids;
    public final Fluids.InternalFluidTank tank;
    public final Fluids.InternalFluidTank[] tanks;
    private static final java.util.concurrent.atomic.AtomicLong LAUNCH_IDS = new java.util.concurrent.atomic.AtomicLong();
    private record LaunchVisual(int tier, long start, long id) {}
    private final List<LaunchVisual> activeLaunches = new ArrayList<>();
    boolean added = false;
    private UUID player = new UUID(WorldBaseGen.random.nextLong(), WorldBaseGen.random.nextLong());


    public BlockEntityRocketLaunchPad(BlockPos pos, BlockState state) {
        super(BlockBaseMachine3Entity.rocket_launch_pad, pos, state);
        this.outputSlot = new InventoryOutput(this, 27);
        this.roverSlot = new Inventory(this, Inventory.TypeItemSlot.INPUT, 1) {
            @Override
            public boolean canPlaceItem(final int index, final ItemStack stack) {
                return stack.getItem() instanceof IRoversItem;
            }
        };
        this.fluids = this.addComponent(new Fluids(this));
        this.tank = this.fluids.addTankInsert(
                "tank",
                40000,
                Fluids.fluidPredicate(FluidName.fluidhydrazine.getInstance().get(),
                        FluidName.fluiddimethylhydrazine.getInstance().get(), FluidName.fluiddecane.getInstance().get(),
                        FluidName.fluidxenon.getInstance().get()
                )
        );
        this.tanks = new Fluids.InternalFluidTank[9];
        for (int i = 0; i < 9; i++) {
            tanks[i] = this.fluids.addTankExtract("tank" + i, 10000);
        }
        this.energy = this.addComponent(Energy.asBasicSink(this, 5000000, 14));
    }

    public MultiBlockEntity getTeBlock() {
        return BlockBaseMachine3Entity.rocket_launch_pad;
    }

    public BlockTileEntity getBlock() {
        return IUItem.basemachine2.getBlock(getTeBlock());
    }


    public List<AABB> getAabbs(boolean forCollision) {
        return aabbs;
    }

    @Override
    public void updateEntityServer() {
        super.updateEntityServer();
        activeLaunches.removeIf(visual -> level.getGameTime() - visual.start() >= 360);
        if (this.getWorld().getGameTime() % 80 == 0) {
            NeoForge.EVENT_BUS.post(new RocketPadLoadEvent(this.getWorld(), this));
            new PacketUpdateFieldTile(this, "uuid", player);
        }
        if (!this.roverSlot.isEmpty()) {
            charge(roverSlot.get(0));
            refuel(ItemAccess.forHandlerIndexStrict(roverSlot.getTransferSlot(0), 0));
        }
    }

    @Override
    public void onPlaced(final ItemStack stack, final LivingEntity placer, final Direction facing) {
        super.onPlaced(stack, placer, facing);
        if (placer instanceof Player) {
            this.player = ((Player) placer).getGameProfile().id();
        }
    }

    @Override
    public void readFromNBT(final CompoundTag nbtTagCompound) {
        super.readFromNBT(nbtTagCompound);
        this.player = LegacyNbt.getUUID(nbtTagCompound, "player");
    }

    @Override
    public CompoundTag writeToNBT(final CompoundTag nbt) {
        CompoundTag nbtTagCompound = super.writeToNBT(nbt);
        nbtTagCompound.store("player", UUIDUtil.CODEC, player);
        return nbtTagCompound;
    }

    @Override
    public void onLoaded() {
        super.onLoaded();
        if (level.isClientSide()) {
            for (LaunchVisual visual : activeLaunches) {
                IUCore.proxy.startRocketFlight(level, getBlockPos(), visual.tier(), visual.start(), visual.id());
            }
            activeLaunches.clear();
        }

        if (!this.getWorld().isClientSide() && !added) {
            NeoForge.EVENT_BUS.post(new RocketPadLoadEvent(this.getWorld(), this));
            added = true;
        }
    }

    @Override
    public void onUnloaded() {
        super.onUnloaded();
        if (added) {
            NeoForge.EVENT_BUS.post(new RocketPadUnLoadEvent(this.getWorld(), this));
            added = false;
        }
    }

    @Override
    public void refuel(ItemStack itemStack, IRoversItem rover) {
        if (!itemStack.isEmpty() && itemStack.getItem() == rover) {
            refuel(ItemAccess.forStack(itemStack));
        }
    }

    private void refuel(ItemAccess access) {
        var fuel = tank.getMenuTransferHandler();
        var receiver = access.oneByOne().getCapability(Capabilities.Fluid.ITEM);
        if (receiver == null) {
            return;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            if (ResourceHandlerUtil.move(fuel, receiver, resource -> true, tank.getFluidAmount(), transaction) > 0) {
                transaction.commit();
            }
        }
    }

    public void charge(ItemStack itemStack) {
        if (this.energy.getEnergy() > 0) {
            this.energy.useEnergy(ElectricItem.manager.charge(itemStack, this.energy.getEnergy(), 14, true, false));
        }
    }

    @Override
    public ItemStack getRoverStack() {
        return roverSlot.get(0);
    }

    @Override
    public Inventory getRoverSlot() {
        return roverSlot;
    }

    @Override
    public UUID getPlayer() {
        return player;
    }

    @Override
    public Level getWorldPad() {
        return level;
    }

    @Override
    public CustomPacketBuffer writePacket() {
        CustomPacketBuffer packetBuffer = super.writePacket();
        packetBuffer.writeBoolean(roverSlot.isEmpty());
        if (!roverSlot.isEmpty()) {
            try {
                EncoderHandler.encode(packetBuffer, roverSlot.get(0));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        if (level != null)
            activeLaunches.removeIf(v -> level.getGameTime() - v.start() >= 360);
        packetBuffer.writeVarInt(activeLaunches.size());
        for (LaunchVisual visual : activeLaunches) {
            packetBuffer.writeVarInt(visual.tier());
            packetBuffer.writeLong(visual.start());
            packetBuffer.writeLong(visual.id());
        }
        return packetBuffer;
    }

    @Override
    public void readPacket(final CustomPacketBuffer customPacketBuffer) {
        super.readPacket(customPacketBuffer);
        boolean isEmpty = customPacketBuffer.readBoolean();
        if (isEmpty) {
            this.roverSlot.set(0, ItemStack.EMPTY);
        } else {
            try {
                this.roverSlot.set(0,(ItemStack) DecoderHandler.decode(customPacketBuffer));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        int count = customPacketBuffer.readVarInt();
        if (count < 0 || count > 16)
            throw new IllegalArgumentException("Invalid rocket visual count");
        activeLaunches.clear();
        for (int i = 0; i < count; i++) {
            int tier = customPacketBuffer.readVarInt();
            long start = customPacketBuffer.readLong(), id = customPacketBuffer.readLong();
            if (tier >= 1 && tier <= 4) {
                if (level != null && level.isClientSide())
                    startLaunchVisual(tier, start, id);
                else if (level == null)
                    activeLaunches.add(new LaunchVisual(tier, start, id));
            }
        }
    }

    @Override
    public void updateField(final String name, final CustomPacketBuffer is) {
        super.updateField(name, is);
        if (name.equals("rocket_launch_v2")) {
            int tier = is.readVarInt();
            long start = is.readLong();
            long id = is.readLong();
            if (level != null && level.isClientSide())
                startLaunchVisual(tier, start, id);
            else if (level == null && tier >= 1 && tier <= 4 && activeLaunches.size() < 16)
                activeLaunches.add(new LaunchVisual(tier, start, id));
        }
        if (name.equals("uuid")) {
            try {
                this.player = (UUID) DecoderHandler.decode(is);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    private void startLaunchVisual(int tier, long start, long id) {
        IUCore.proxy.startRocketFlight(level, getBlockPos(), tier, start, id);
    }

    @Override
    public void addDataRocket(final ItemStack stack) {
        if (level == null || level.isClientSide() || !(stack.getItem() instanceof IRoversItem rover))
            return;
        long now = level.getGameTime();
        int tier = rover.getLevel().ordinal() + 1;
        if (tier < 1 || tier > 4)
            return;
        activeLaunches.removeIf(v -> now - v.start() >= 360);
        if (activeLaunches.size() >= 16)
            activeLaunches.remove(0);
        LaunchVisual visual = new LaunchVisual(tier, now, LAUNCH_IDS.incrementAndGet());
        activeLaunches.add(visual);
        CustomPacketBuffer packetBuffer = new CustomPacketBuffer(level.registryAccess());
        packetBuffer.writeString("rocket_launch_v2");
        packetBuffer.writeVarInt(tier);
        packetBuffer.writeLong(now);
        packetBuffer.writeLong(visual.id());
        IUCore.network.getServer().addTileFieldToUpdate(this, packetBuffer);
    }

    @Override
    public InventoryOutput getSlotOutput() {
        return outputSlot;
    }

    @Override
    public void addFluidStack(final FluidStack fluidStack) {
        if (fluidStack.isEmpty()) {
            return;
        }
        FluidResource resource = FluidResource.of(fluidStack);
        try (Transaction transaction = Transaction.openRoot()) {
            for (var outputTank : this.tanks) {
                if (outputTank.getMenuTransferHandler().insert(resource, fluidStack.getAmount(), transaction) > 0) {
                    transaction.commit();
                    return;
                }
            }
        }
    }

    @Override
    public CustomPacketBuffer writeUpdatePacket() {
        CustomPacketBuffer packetBuffer = super.writeUpdatePacket();
        try {
            EncoderHandler.encode(packetBuffer, this.roverSlot.get(0));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return packetBuffer;
    }

    @Override
    public void readUpdatePacket(CustomPacketBuffer packetBuffer) {
        super.readUpdatePacket(packetBuffer);
        try {
            this.roverSlot.set(0, (ItemStack) DecoderHandler.decode(packetBuffer));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public boolean needUpdate() {
        return true;
    }

    @Override
    public ContainerMenuRocketLaunchPad getGuiContainer(final Player var1) {
        return new ContainerMenuRocketLaunchPad(this, var1);
    }

    @Override
    public CustomWorldContainer.MenuScreen getGui(Player var1, ContainerMenuBase<? extends CustomWorldContainer> menu) {

        return new ScreenRocketLaunchPad((ContainerMenuRocketLaunchPad) menu);
    }

    @Override
    public boolean onActivated(Player player, InteractionHand hand, Direction side, Vec3 vec3) {
        if (!this.getWorld().isClientSide() && FluidHandlerFix.hasFluidHandler(player.getItemInHand(hand))) {

            return ModUtils.interactWithFluidHandler(player, hand,
                    fluids.getCapability(Capabilities.Fluid.BLOCK, side)
            );
        } else {
            return super.onActivated(player, hand, side, vec3);
        }
    }

    @Override
    public IRoversItem getRover() {
        if (roverSlot.get(0).isEmpty()) {
            return null;
        }
        return (IRoversItem) roverSlot.get(0).getItem();
    }

    @Override
    public void consumeRover() {
        roverSlot.set(0, ItemStack.EMPTY);
        if (level != null && !level.isClientSide()) {
            setChanged();
            IUCore.network.getServer().addTileToUpdate(this);
        }
    }

}
