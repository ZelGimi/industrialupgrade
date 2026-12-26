package com.denfop.blockentity.base;

import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.containermenu.ContainerMenuAutomaticMechanism;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.SlotInfo;
import com.denfop.inventory.Inventory;
import com.denfop.network.IUpdatableTileEvent;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.screen.ScreenAutomaticMechanism;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.RangedResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.*;


public class BlockEntityAutomaticMechanism extends BlockEntityInventory implements IUpdatableTileEvent {

    public final SlotInfo slot;
    public final Inventory slotOI;
    private final ResourceHandler<ItemResource> transferInventory;
    public Map<Direction, Upgrade> typeUpgradeMap = new HashMap<>();
    public Map<Direction, List<ItemStack>> extract = new HashMap<>();
    public Map<Direction, List<ItemStack>> pulling = new HashMap<>();
    private int type = 0;

    public BlockEntityAutomaticMechanism(BlockPos pos, BlockState state) {
        super(BlockBaseMachine3Entity.automatic_mechanism, pos, state);
        this.slot = new SlotInfo(this, 36, false) {
            @Override
            public ItemStack set(final int index, final ItemStack stack) {
                super.set(index, stack);
                ((BlockEntityAutomaticMechanism) this.base).updateList();
                return stack;
            }
        };
        this.slotOI = new Inventory(this, Inventory.TypeItemSlot.INPUT_OUTPUT, 24);
        List<ResourceHandler<ItemResource>> slots = new ArrayList<>(slotOI.size());
        for (int index = 0; index < slotOI.size(); index++) {
            slots.add(slotOI.getTransferSlot(index));
        }
        this.transferInventory = new CombinedResourceHandler<>(slots);
        for (Direction facing1 : Direction.values()) {
            typeUpgradeMap.put(facing1, Upgrade.NONE);
        }
    }

    @Override
    public CustomPacketBuffer writeContainerPacket() {
        CustomPacketBuffer customPacketBuffer = super.writeContainerPacket();
        for (Direction facing1 : Direction.values()) {
            customPacketBuffer.writeInt(this.typeUpgradeMap.get(facing1).ordinal());
        }
        return customPacketBuffer;
    }

    @Override
    public void addInformation(ItemStack stack, List<String> tooltip) {
        super.addInformation(stack, tooltip);
        tooltip.add(Localization.translate("iu.automation_mechanism.info"));
        tooltip.add(Localization.translate("iu.automation_mechanism.info1"));
    }

    @Override
    public void readContainerPacket(final CustomPacketBuffer customPacketBuffer) {
        super.readContainerPacket(customPacketBuffer);

        for (Direction facing1 : Direction.values()) {
            this.typeUpgradeMap.replace(facing1, Upgrade.values()[customPacketBuffer.readInt()]);
        }
    }

    @Override
    public void readFromNBT(final CompoundTag nbtTagCompound) {
        super.readFromNBT(nbtTagCompound);
        this.typeUpgradeMap.clear();
        for (Direction facing1 : Direction.values()) {
            this.typeUpgradeMap.put(facing1, Upgrade.values()[nbtTagCompound.getIntOr(facing1.name().toLowerCase(), 0)]);

        }
    }

    @Override
    public CompoundTag writeToNBT(CompoundTag nbt) {
        nbt = super.writeToNBT(nbt);
        for (Direction facing1 : this.typeUpgradeMap.keySet()) {
            nbt.putInt(facing1.name().toLowerCase(), this.typeUpgradeMap.get(facing1).ordinal());
        }
        return nbt;
    }

    @Override
    public void onLoaded() {
        super.onLoaded();
        if (!this.level.isClientSide()) {
            this.updateList();
        }
    }

    @Override
    public void updateEntityServer() {
        super.updateEntityServer();
        if (level.getGameTime() % 3 != 0) {
            return;
        }
        for (var entry : typeUpgradeMap.entrySet()) {
            Direction side = entry.getKey();
            Upgrade mode = entry.getValue();
            if (mode == Upgrade.NONE) {
                continue;
            }
            BlockPos neighbor = getBlockPos().relative(side);
            if (!level.isLoaded(neighbor)) {
                continue;
            }
            var handler = level.getCapability(Capabilities.Item.BLOCK, neighbor, side.getOpposite());
            if (handler == null || handler == transferInventory) {
                continue;
            }
            if (mode == Upgrade.EXTRACT || mode == Upgrade.EXT_PUL) {
                transferItems(transferInventory, handler, extract.getOrDefault(side, List.of()), Integer.MAX_VALUE, false);
            }
            if (mode == Upgrade.PULLING || mode == Upgrade.EXT_PUL) {
                boolean internal = level.getBlockEntity(neighbor) instanceof BlockEntityInventory;
                transferItems(handler, transferInventory, pulling.getOrDefault(side, List.of()),
                        internal ? Integer.MAX_VALUE : 64, internal);
            }
        }
    }

    private static void transferItems(ResourceHandler<ItemResource> source, ResourceHandler<ItemResource> destination,
                                      List<ItemStack> filter, int perSlotLimit, boolean compareComponents) {
        for (int slot = 0; slot < source.size(); slot++) {
            ItemResource resource = source.getResource(slot);
            if (resource.isEmpty() || !matchesFilter(resource, filter, compareComponents)) {
                continue;
            }
            try (Transaction transaction = Transaction.openRoot()) {
                if (ResourceHandlerUtil.moveStacking(RangedResourceHandler.ofSingleIndex(source, slot), destination,
                        resource::equals, perSlotLimit, transaction) > 0) {
                    transaction.commit();
                }
            }
        }
    }

    private static boolean matchesFilter(ItemResource resource, List<ItemStack> filter, boolean compareComponents) {
        return filter.isEmpty() || filter.stream().anyMatch(stack ->
                compareComponents ? ModUtils.checkItemEquality(stack, resource.toStack()) : resource.is(stack.getItem()));
    }

    @Override
    public ContainerMenuAutomaticMechanism getGuiContainer(final Player var1) {
        return new ContainerMenuAutomaticMechanism(this, var1);
    }

    @Override
    public CustomWorldContainer.MenuScreen getGui(Player var1, ContainerMenuBase<? extends CustomWorldContainer> menu) {
        return new ScreenAutomaticMechanism((ContainerMenuAutomaticMechanism) menu);
    }

    @Override
    public BlockTileEntity getBlock() {
        return IUItem.basemachine2.getBlock(getTeBlock());
    }

    @Override
    public MultiBlockEntity getTeBlock() {
        return BlockBaseMachine3Entity.automatic_mechanism;
    }

    private void updateList() {
        extract.clear();
        pulling.clear();
        for (Direction facing1 : Direction.values()) {
            Upgrade upgrade = this.typeUpgradeMap.get(facing1);
            if (upgrade == Upgrade.NONE) {
                continue;
            }
            List<ItemStack> itemStackList = new LinkedList<>();
            List<ItemStack> itemStackList1 = new LinkedList<>();
            for (int i = facing1.ordinal() * 6; i < facing1.ordinal() * 6 + 6; i++) {
                ItemStack stack = this.slot.get(i);
                if (!stack.isEmpty() && i >= facing1.ordinal() * 6 && i < facing1.ordinal() * 6 + 3) {
                    itemStackList.add(stack);
                } else if (!stack.isEmpty()) {
                    itemStackList1.add(stack);
                }
            }
            switch (upgrade) {
                case EXTRACT:
                    itemStackList.addAll(itemStackList1);
                    this.extract.put(facing1, itemStackList);
                    break;
                case PULLING:
                    itemStackList.addAll(itemStackList1);
                    this.pulling.put(facing1, itemStackList);
                    break;
                case EXT_PUL:

                    this.extract.put(facing1, itemStackList1);
                    this.pulling.put(facing1, itemStackList);
                    break;
            }
        }
    }

    @Override
    public void updateTileServer(final Player var1, final double var2) {
        Upgrade typeUpgrade = this.typeUpgradeMap.get(Direction.values()[(int) var2]);
        Upgrade newTypeUpgrade = Upgrade.values()[(typeUpgrade.ordinal() + 1) % 4];
        this.typeUpgradeMap.replace(Direction.values()[(int) var2], newTypeUpgrade);
        this.updateList();
    }

}

