package com.denfop.blockentity.base;

import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.api.menu.VirtualSlot;
import com.denfop.api.recipe.InventoryOutput;
import com.denfop.api.upgrades.IUpgradableBlock;
import com.denfop.api.upgrades.IUpgradeItem;
import com.denfop.api.upgrades.UpgradableProperty;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.componets.*;
import com.denfop.componets.client.ComponentClientEffectRender;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.inventory.Inventory;
import com.denfop.inventory.InventoryUpgrade;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Tuple;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.RootCommitJournal;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.annotation.Nonnull;
import java.io.IOException;
import java.util.*;

import static com.denfop.register.Register.containerBase;

public class BlockEntityInventory extends BlockEntityBase implements CustomWorldContainer, WorldlyContainer {
    protected final List<Inventory> inventories = new ArrayList<>();

    protected final Map<Integer, Tuple<Integer, Integer>> indexInventoryList = new HashMap<>();
    protected final List<Inventory> inputSlots = new LinkedList<>();
    protected final List<Inventory> outputSlots = new LinkedList<>();
    private final Map<Direction, ResourceHandler<ItemResource>> itemTransferBySide = new EnumMap<>(Direction.class);
    private final Map<Direction, ResourceHandler<ItemResource>> ejectTransferBySide = new EnumMap<>(Direction.class);
    private final RootCommitJournal itemTransferChanged = new RootCommitJournal(super::setChanged);
    private ResourceHandler<ItemResource> unsidedTransfer;
    private final ComponentPrivate componentPrivate;
    protected int size_inventory;
    protected ComponentClientEffectRender componentClientEffectRender;
    protected SoilPollutionComponent pollutionSoil;
    protected AirPollutionComponent pollutionAir;
    private int[] slotsFace;
    private int windowId;

    public BlockEntityInventory(MultiBlockEntity tileBlock, BlockPos pos, BlockState state) {
        super(tileBlock, pos, state);
        componentPrivate = this.addComponent(new ComponentPrivate(this));
    }

    public static int getIndex(int loc) {
        return loc >>> 16;
    }


    public void onNetworkEvent(final int var1) {

    }

    @Override
    public void readContainerPacket(CustomPacketBuffer customPacketBuffer) {
        super.readContainerPacket(customPacketBuffer);
        HolderLookup.Provider serializationLookup = getSerializationLookup(customPacketBuffer.registryAccess());
        try {
            CompoundTag invSlotsTag = (CompoundTag) DecoderHandler.decode(customPacketBuffer);
            for (int i = 0; i < inventories.size(); i++) {
                Inventory inventory = this.inventories.get(i);
                inventory.readFromNbt(invSlotsTag.getCompoundOrEmpty(String.valueOf(i)), serializationLookup);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    protected HolderLookup.Provider getSerializationLookup(HolderLookup.Provider fallback) {
        if (this.level instanceof ServerLevel serverLevel) {
            return serverLevel.getServer().registryAccess();
        }
        if (this.level != null) {
            return this.level.registryAccess();
        }
        return fallback;
    }

    @Override
    public CustomPacketBuffer writeContainerPacket() {
        CustomPacketBuffer customPacketBuffer = super.writeContainerPacket();
        CompoundTag invSlotsTag = new CompoundTag();
        HolderLookup.Provider serializationLookup = getSerializationLookup(customPacketBuffer.registryAccess());
        for (int i = 0; i < inventories.size(); i++) {
            CompoundTag invSlotTag = new CompoundTag();
            Inventory inventory = this.inventories.get(i);
            inventory.writeToNbt(invSlotTag, serializationLookup);
            invSlotsTag.put(String.valueOf(i), invSlotTag);
        }
        try {
            EncoderHandler.encode(customPacketBuffer, invSlotsTag);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return customPacketBuffer;
    }

    @Override
    public boolean onActivated(Player player, InteractionHand hand, Direction side, Vec3 vec3) {
        if (level.isClientSide()) {
            return true;
        }
        for (AbstractComponent component : componentList) {
            if (component.onBlockActivated(player, hand))
                return true;
        }

        ItemStack stack = player.getItemInHand(hand);
        if (!stack.isEmpty()) {
            if (stack.getItem() instanceof IUpgradeItem) {
                if (this instanceof IUpgradableBlock) {
                    IUpgradeItem iUpgradeItem = (IUpgradeItem) stack.getItem();
                    IUpgradableBlock upgradableBlock = (IUpgradableBlock) this;

                    if (iUpgradeItem.isSuitableFor(stack, upgradableBlock.getAllPossibleUpgradableProperties())) {
                        for (final Inventory invslot : this.inventories) {
                            if (invslot instanceof InventoryUpgrade) {
                                InventoryUpgrade upgrade = (InventoryUpgrade) invslot;
                                if (upgrade.add(stack)) {
                                    stack.setCount(0);
                                    if (player instanceof ServerPlayer serverPlayer) {
                                        serverPlayer.containerMenu.broadcastChanges();
                                    }
                                    this.setChanged();
                                    return true;
                                }
                                break;
                            }
                        }
                    }
                }
            }
        }

        openContainer(player);
        return true;
    }
    private boolean hasUpgradeSlots(){
        for (Inventory inventory : this.inventories){
            if (inventory instanceof InventoryUpgrade)
                return true;
        }
        return false;
    }
    private Set<UpgradableProperty> cachedAllPossibleUpgradableProperties;
    public Set<UpgradableProperty> getAllPossibleUpgradableProperties() {
        if (this.cachedAllPossibleUpgradableProperties != null) {
            return this.cachedAllPossibleUpgradableProperties;
        }

        if (!(this instanceof IUpgradableBlock upgradableBlock)) {
            this.cachedAllPossibleUpgradableProperties = Collections.emptySet();
            return this.cachedAllPossibleUpgradableProperties;
        }
        Set<UpgradableProperty> set = EnumSet.noneOf(UpgradableProperty.class);
        Set<UpgradableProperty> baseProperties = upgradableBlock.getUpgradableProperties();
        if (this.hasUpgradeSlots()) {
            if (baseProperties != null && !baseProperties.isEmpty()) {
                set.addAll(baseProperties);
            }

            if (!this.inputSlots.isEmpty()) {
                set.add(UpgradableProperty.ItemInput);
            }

            if (!this.outputSlots.isEmpty()) {
                set.add(UpgradableProperty.ItemExtract);
            }

            if (this.hasComponent(ComponentProcess.class) || this.hasComponent(ProcessMultiComponent.class)) {
                set.add(UpgradableProperty.Processing);
            }

            if (this.hasComponent(Energy.class)) {
                set.add(UpgradableProperty.Transformer);
                set.add(UpgradableProperty.EnergyStorage);
            }

            if (this.hasComponent(Fluids.class)) {
                Fluids fluids = this.getComp(Fluids.class);

                if (fluids.isHasInput()) {
                    set.add(UpgradableProperty.FluidInput);
                }

                if (fluids.isHasExtract()) {
                    set.add(UpgradableProperty.FluidExtract);
                }
            }
        }
        this.cachedAllPossibleUpgradableProperties = Collections.unmodifiableSet(set);
        return this.cachedAllPossibleUpgradableProperties;
    }
    private void openContainer(Player player) {
        if (player.level().isClientSide())
            return;
        if (getGuiContainer(player) != null) {
            CustomPacketBuffer growingBuffer = new CustomPacketBuffer(player.registryAccess());

            try {
                EncoderHandler.encode(growingBuffer, this);
            } catch (IOException var5) {
                throw new RuntimeException(var5);
            }

            growingBuffer.flip();

            player.closeContainer();
            ServerPlayer serverPlayer = (ServerPlayer) player;
            serverPlayer.openMenu(this, buf -> buf.writeBytes(growingBuffer));
        }
    }

    public Tuple<Integer, Integer> locateInfoInvSlot(int extIndex) {
        try {
            return this.indexInventoryList.get(extIndex);
        } catch (Exception e) {
            return null;
        }
    }

    private void putStackAt(Tuple<Integer, Integer> tuple, ItemStack stack) {
        inventories.get(tuple.getA()).set(tuple.getB(), stack);
        super.setChanged();
    }

    protected Inventory getInventorySlot(int extIndex) {
        Tuple<Integer, Integer> tuple = indexInventoryList.get(extIndex);
        return tuple == null ? null : this.inventories.get(tuple.getA());
    }

    @Override
    public void onPlaced(final ItemStack stack, final LivingEntity placer, final Direction facing) {
        super.onPlaced(stack, placer, facing);

    }

    @Override
    public <T> T getCapability(@NotNull BlockCapability<T, Direction> cap, @Nullable Direction side) {
        if (cap == Capabilities.Item.BLOCK) {
            return (T) getItemTransferHandler(side, false);
        }
        return super.getCapability(cap, side);
    }

    public ResourceHandler<ItemResource> getItemTransferHandler(@Nullable Direction side, boolean ejection) {
        if (side == null) {
            if (unsidedTransfer == null) unsidedTransfer = createItemTransferHandler(null, false);
            return unsidedTransfer;
        }
        var handlers = ejection ? ejectTransferBySide : itemTransferBySide;
        return handlers.computeIfAbsent(side, direction -> createItemTransferHandler(direction, ejection));
    }

    private ResourceHandler<ItemResource> createItemTransferHandler(@Nullable Direction side, boolean ejection) {
        List<ResourceHandler<ItemResource>> handlers = new ArrayList<>();
        int[] exposedSlots = getSlotsForFace(side);
        for (int index : exposedSlots) {
            Tuple<Integer, Integer> location = this.indexInventoryList.get(index);
            if (location == null) continue;
            Inventory inventory = inventories.get(location.getA());
            if (inventory instanceof VirtualSlot || (ejection && !(inventory instanceof InventoryOutput))) continue;

            ResourceHandler<ItemResource> slot = inventory.getTransferSlot(location.getB()).view(
                    resource -> !ejection && canPlaceItemThroughFace(index, resource.toStack(), side),
                    resource -> side == null || canTakeItemThroughFace(index, resource.toStack(), side),
                    itemTransferChanged::updateSnapshots);
            handlers.add(slot);
        }

        return new CombinedResourceHandler<>(handlers);
    }

    @Override
    public void addInventorySlot(Inventory inventorySlot) {
        assert this.inventories.stream().noneMatch((slot) -> slot.equals(inventorySlot));
        this.inventories.add(inventorySlot);
    }


    @Override
    public MenuType<?> getMenuType() {
        return containerBase.get();
    }

    @Override
    public int getContainerId() {
        return windowId;
    }


    @Override
    public ContainerMenuBase<?> getGuiContainer(Player var1) {
        return null;
    }


    @Override
    public CustomWorldContainer.MenuScreen getGui(Player var1, ContainerMenuBase<? extends CustomWorldContainer> menu) {
        return null;
    }


    @Override
    public MultiBlockEntity getTeBlock() {
        return null;
    }


    @Override
    public BlockTileEntity getBlock() {
        return null;
    }


    @Override
    public int[] getSlotsForFace(Direction p_19238_) {
        if (this.slotsFace == null) {
            this.slotsFace = new int[this.getContainerSize()];

            for (int i = 0; i < this.getContainerSize(); i++) {
                this.slotsFace[i] = i;
            }

        }
        return this.slotsFace;
    }


    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack stack, @Nullable Direction p_19237_) {
        if (ModUtils.isEmpty(stack)) {
            return false;
        } else {
            Inventory targetSlot = this.getInventorySlot(index);
            if (targetSlot == null) {
                return false;
            } else {
                return targetSlot.canInput() && targetSlot.canPlaceItem(this.locateInfoInvSlot(index).getB(), stack);
            }
        }
    }

    public void removeInventorySlot(Inventory inventorySlot) {
        this.inventories.remove(inventorySlot);
    }

    public List<ItemStack> getSelfDrops(int fortune, boolean wrench) {
        return super.getSelfDrops(fortune, wrench);
    }

    public List<ItemStack> getAuxDrops(int fortune) {
        List<ItemStack> ret = new ArrayList<>(super.getAuxDrops(fortune));
        for (final Inventory slot : this.inventories) {
            if (!(slot instanceof VirtualSlot)) {
                for (final ItemStack stack : slot) {
                    if (!ModUtils.isEmpty(stack)) {
                        ret.add(stack);
                    }
                }
            }
        }
        for (AbstractComponent component : this.getComponentList()) {
            if (!component.getDrops().isEmpty()) {
                ret.addAll(component.getDrops());
            }
        }
        return ret;
    }

    @Override
    public void onUnloaded() {
        super.onUnloaded();
    }


    @Override
    public void readPacket(final CustomPacketBuffer customPacketBuffer) {
        super.readPacket(customPacketBuffer);
        try {
            for (AbstractComponent component : this.componentList)
                component.onNetworkUpdate(customPacketBuffer);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public CustomPacketBuffer writePacket() {
        CustomPacketBuffer packetBuffer = super.writePacket();

        for (AbstractComponent component : this.componentList)
            packetBuffer.writeBytes(component.updateComponent());
        return packetBuffer;
    }

    public void readFromNBT(CompoundTag nbtTagCompound) {
        super.readFromNBT(nbtTagCompound);
        CompoundTag invSlotsTag = nbtTagCompound.getCompoundOrEmpty("InvSlots");
        for (int i = 0; i < inventories.size(); i++) {
            Inventory inventory = inventories.get(i);
            inventory.readFromNbt(invSlotsTag.getCompoundOrEmpty(String.valueOf(i)), provider);
        }
    }

    public CompoundTag writeToNBT(CompoundTag nbt) {
        super.writeToNBT(nbt);
        CompoundTag invSlotsTag = new CompoundTag();
        for (int i = 0; i < inventories.size(); i++) {
            Inventory inventory = inventories.get(i);
            CompoundTag invSlotTag = new CompoundTag();
            inventory.writeToNbt(invSlotTag, provider);
            invSlotsTag.put(String.valueOf(i), invSlotTag);
        }

        nbt.put("InvSlots", invSlotsTag);

        return nbt;
    }

    @Override
    public boolean canTakeItemThroughFace(int index, ItemStack p_19240_, Direction p_19241_) {
        Inventory targetSlot = this.getInventorySlot(index);
        return targetSlot != null && targetSlot.canOutput();
    }


    @Override
    public int getContainerSize() {
        if (size_inventory == 0 && !this.inventories.isEmpty()) {
            Inventory inventory;
            for (Iterator<Inventory> var2 = this.inventories.iterator(); var2.hasNext(); size_inventory += inventory.size()) {
                inventory = var2.next();
            }
        }

        return size_inventory;
    }


    @Override
    public boolean isEmpty() {
        return this.inventories.isEmpty();
    }

    public List<Inventory> getInputSlots() {
        return inputSlots;
    }

    public List<Inventory> getOutputSlots() {
        return outputSlots;
    }


    @Override
    public ItemStack getItem(int index) {
        final Tuple<Integer, Integer> tuple = this.locateInfoInvSlot(index);
        return tuple == null ? ModUtils.emptyStack : inventories.get(tuple.getA()).getItem(tuple.getB());
    }

    @Override
    public int getMaxStackSize() {
        return getInventoryStackLimit();
    }

    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public ItemStack removeItem(int index, int amount) {
        final Tuple<Integer, Integer> tuple = this.locateInfoInvSlot(index);
        if (tuple == null) {
            return ModUtils.emptyStack;
        } else {
            ItemStack stack = inventories.get(tuple.getA()).getItem(tuple.getB());
            if (ModUtils.isEmpty(stack)) {
                return ModUtils.emptyStack;
            } else if (amount >= ModUtils.getSize(stack)) {
                this.putStackAt(tuple, ModUtils.emptyStack);
                return stack;
            } else {
                if (amount != 0) {
                    if (amount < 0) {
                        int space = Math.min(
                                inventories.get(tuple.getA()).getStackSizeLimit(),
                                stack.getMaxStackSize()
                        ) - ModUtils.getSize(stack);
                        amount = Math.max(amount, -space);
                    }

                    this.putStackAt(tuple, ModUtils.decSize(stack, amount));
                }

                ItemStack ret = stack.copy();
                ret = ModUtils.setSize(ret, amount);
                return ret;
            }
        }
    }

    public ComponentPrivate getComponentPrivate() {
        return componentPrivate;
    }

    public List<Inventory> getInvSlots() {
        return inventories;
    }

    @Override
    public void onLoaded() {
        super.onLoaded();
        indexInventoryList.clear();
        itemTransferBySide.clear();
        ejectTransferBySide.clear();
        unsidedTransfer = null;
        slotsFace = null;
        inputSlots.clear();
        outputSlots.clear();
        int amount = 0;
        int index = 0;
        for (Inventory slot : this.inventories) {

            for (int k = 0; k < slot.size(); k++) {
                indexInventoryList.put(amount, new Tuple<>(index, k));
                amount++;
            }
            index++;
            if (slot.getTypeItemSlot() != null) {
                if (slot.getTypeItemSlot().isInput()) {
                    this.inputSlots.add(slot);
                }
                if (slot.getTypeItemSlot().isOutput()) {
                    this.outputSlots.add(slot);
                }
            }

        }
        this.size_inventory = 0;

        Inventory inventory;
        for (Iterator<Inventory> var2 = this.inventories.iterator(); var2.hasNext(); size_inventory += inventory.size()) {
            inventory = var2.next();
            inventory.setChanged();
        }
        if (this.level instanceof ServerLevel serverLevel) {
            serverLevel.invalidateCapabilities(getBlockPos());
        }
    }

    public void updateEntityClient() {
        super.updateEntityClient();
        if (componentClientEffectRender != null) {
            componentClientEffectRender.render();
        }

    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        Tuple<Integer, Integer> tuple = this.locateInfoInvSlot(index);
        if (tuple == null) {
            return ModUtils.emptyStack;
        } else {
            ItemStack ret = inventories.get(tuple.getA()).get(tuple.getB());
            if (!ModUtils.isEmpty(ret)) {
                this.putStackAt(tuple, ModUtils.emptyStack);
            }

            return ret;
        }
    }

    @Override
    public void setChanged() {
        super.setChanged();
        for (final Inventory inventory : this.inventories) {
            inventory.setChanged();
        }
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        } else {
            Inventory inventory = this.getInventorySlot(index);
            return inventory != null && inventory.canInput() && inventory.canPlaceItem(this.locateInfoInvSlot(index).getB(), stack);
        }
    }

    @Override
    public void setItem(int p_18944_, ItemStack stack) {
        Tuple<Integer, Integer> tuple = this.locateInfoInvSlot(p_18944_);
        if (tuple == null) {
            assert false;

        } else {
            if (ModUtils.isEmpty(stack)) {
                stack = ModUtils.emptyStack;
            }

            this.putStackAt(tuple, stack);
        }
    }


    @Override
    public boolean stillValid(Player p_18946_) {
        return !this.isRemoved();
    }

    @Override
    public void clearContent() {
    }

    @Nonnull
    public String getName() {
        return this.getBlock().item.getDescriptionId();
    }

    @Override
    public Component getDisplayName() {
        return Component.literal(Localization.translate(this.getName()));
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int p_39954_, net.minecraft.world.entity.player.Inventory p_39955_, Player p_39956_) {
        this.windowId = p_39954_;
        return getGuiContainer(p_39956_);
    }
}
