package com.denfop.blockentity.base;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.utils.FluidHandlerFix;
import com.denfop.serialization.StackNbt;

import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.api.recipe.InventoryOutput;
import com.denfop.api.upgrades.IUpgradableBlock;
import com.denfop.api.upgrades.UpgradableProperty;
import com.denfop.blocks.state.DefaultDrop;
import com.denfop.componets.Fluids;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMenuTank;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.inventory.Inventory;
import com.denfop.inventory.InventoryFluid;
import com.denfop.inventory.InventoryFluidByList;
import com.denfop.inventory.InventoryUpgrade;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.PacketUpdateFieldTile;
import com.denfop.screen.ScreenTank;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.io.IOException;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class BlockEntityLiquedTank extends BlockEntityInventory implements IUpgradableBlock {

    public final InventoryUpgrade upgradeSlot;


    public final InventoryFluidByList containerslot;
    public final InventoryFluidByList containerslot1;
    public final Fluids fluids;
    public final InventoryOutput outputSlot;
    public final Fluids.InternalFluidTank fluidTank;

    public int prev = -10;
    BlockEntityLiquedTank blockEntityLiquedTankDown;
    private int old_amount;

    public BlockEntityLiquedTank(int tanksize, MultiBlockEntity block, BlockPos pos, BlockState state) {
        super(block, pos, state);

        this.containerslot = new InventoryFluidByList(this,
                Inventory.TypeItemSlot.INPUT, 1, InventoryFluid.TypeFluidSlot.OUTPUT
        );
        this.containerslot.setUsually(true);
        this.containerslot1 = new InventoryFluidByList(this,
                Inventory.TypeItemSlot.INPUT, 1, InventoryFluid.TypeFluidSlot.INPUT
        );
        this.containerslot1.setUsually(true);

        this.fluids = this.addComponent(new Fluids(this));
        this.fluidTank = this.fluids.addTank("fluidTank", tanksize * 1000);
        this.outputSlot = new InventoryOutput(this, 1);
        this.upgradeSlot = new InventoryUpgrade(this, 4);

    }

    @Override
    public int getLightValue() {
        if (this.fluidTank.getFluid().isEmpty() || this.fluidTank.getFluid().getFluid() == net.minecraft.world.level.material.Fluids.EMPTY) {
            return super.getLightValue();
        } else {
            return this.fluidTank.getFluid().getFluid().getFluidType().getLightLevel();
        }
    }

    @Override
    public void readContainerPacket(final CustomPacketBuffer customPacketBuffer) {
        super.readContainerPacket(customPacketBuffer);
        try {
            MachineFluidTank fluidTank1 = (MachineFluidTank) DecoderHandler.decode(customPacketBuffer);
            fluidTank.setFluid(fluidTank1.getFluid());
            ;
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }

    @Override
    public CustomPacketBuffer writeContainerPacket() {
        final CustomPacketBuffer packet = super.writeContainerPacket();
        try {
            EncoderHandler.encode(packet, fluidTank);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return packet;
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
    public void addInformation(final ItemStack stack, final List<String> tooltip) {
        if (stack.has(DataComponentsInit.DATA) && stack.get(DataComponentsInit.DATA).contains("fluid")) {
            FluidStack fluidStack = StackNbt.readFluid(this.level.registryAccess(), (CompoundTag) stack.get(DataComponentsInit.DATA).get("fluid"));

            tooltip.add(Localization.translate("iu.fluid.info") + Localization.translate(fluidStack.getDescriptionId()));
            tooltip.add(Localization.translate("iu.fluid.info1") + fluidStack.getAmount() / 1000 + " B");


        }
        tooltip.add(Localization.translate("iu.storage_fluid") + this.fluidTank.getCapacity() / 1000 + " B");
        super.addInformation(stack, tooltip);
    }

    @Override
    public void onPlaced(final ItemStack stack, final LivingEntity placer, final Direction facing) {
        super.onPlaced(stack, placer, facing);
        if (stack.has(DataComponentsInit.DATA) && stack.get(DataComponentsInit.DATA).contains("fluid")) {
            FluidStack fluidStack = StackNbt.readFluid(placer.registryAccess(), (CompoundTag) stack.get(DataComponentsInit.DATA).get("fluid"));
            if (!fluidStack.isEmpty()) {
                try (Transaction transaction = Transaction.openRoot()) {
                    this.fluidTank.getMenuTransferHandler().insert(
                            FluidResource.of(fluidStack), fluidStack.getAmount(), transaction);
                    transaction.commit();
                }
            }
            this.old_amount = this.fluidTank.getFluidAmount();
            new PacketUpdateFieldTile(this, "fluidTank", this.fluidTank);
        }
    }

    @Override
    public List<ItemStack> getWrenchDrops(final Player player, final int fortune) {
        List<ItemStack> itemStackList = super.getWrenchDrops(player, fortune);

        if (this.fluidTank.getFluidAmount() > 0) {
            CompoundTag nbt = ModUtils.nbt(itemStackList.get(0));
            nbt.put("fluid", StackNbt.writeFluid(this.fluidTank.getFluid(), player.registryAccess(), new CompoundTag()));
        }

        return itemStackList;
    }

    public ItemStack adjustDrop(ItemStack drop, boolean wrench) {
        drop = super.adjustDrop(drop, wrench);
        if (drop.is(this.getPickBlock(
                null,
                null
        ).getItem()) && (wrench || this.teBlock.getDefaultDrop() == DefaultDrop.Self)) {
            if (this.fluidTank.getFluidAmount() > 0) {
                CompoundTag nbt = ModUtils.nbt(drop);
                nbt.put("fluid", StackNbt.writeFluid(this.fluidTank.getFluid(), this.level.registryAccess(), new CompoundTag()));
            }
        }
        return drop;
    }

    public MachineFluidTank getFluidTank() {
        return fluidTank;
    }

    public double gaugeLiquidScaled(double i) {
        return this.getFluidTank().getFluidAmount() <= 0
                ? 0
                : this.getFluidTank().getFluidAmount() * i / this.getFluidTank().getCapacity();
    }

    public CustomPacketBuffer writePacket() {
        final CustomPacketBuffer packet = super.writePacket();
        try {
            EncoderHandler.encode(packet, fluidTank);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return packet;
    }

    public void readPacket(CustomPacketBuffer customPacketBuffer) {
        super.readPacket(customPacketBuffer);
        try {
            MachineFluidTank synchronizedTank = (MachineFluidTank) DecoderHandler.decode(customPacketBuffer);
            this.fluidTank.setCapacity(synchronizedTank.getCapacity());
            this.fluidTank.setFluid(synchronizedTank.getFluid());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public boolean needsFluid() {
        return this.getFluidTank().getFluidAmount() < this.getFluidTank().getCapacity();
    }

    @Override
    public void onNeighborChange(BlockState neighbor, BlockPos neighborPos) {
        super.onNeighborChange(neighbor, neighborPos);
        if (this.pos.offset(Direction.DOWN.getUnitVec3i()).equals(neighborPos)) {
            if (this.getLevel().getBlockEntity(neighborPos) instanceof BlockEntityLiquedTank liquedTank) {
                blockEntityLiquedTankDown = liquedTank;
            } else {
                blockEntityLiquedTankDown = null;
            }
        }
    }

    public void updateEntityServer() {
        super.updateEntityServer();
        boolean needsInvUpdate = false;
        if (this.level.getGameTime() % 20 == 0) {
            boolean need = false;
            if (this.fluidTank.getFluidAmount() != this.old_amount) {
                this.old_amount = this.fluidTank.getFluidAmount();
                need = true;
            }
            if (need) {
                new PacketUpdateFieldTile(this, "fluidTank", this.fluidTank);
            }
        }
        if (blockEntityLiquedTankDown != null && !blockEntityLiquedTankDown.isRemoved()
                && !this.fluidTank.isEmpty() && this.level.hasChunkAt(blockEntityLiquedTankDown.getBlockPos())) {
            ResourceHandlerUtil.move(this.fluidTank.getMenuTransferHandler(),
                    blockEntityLiquedTankDown.fluidTank.getMenuTransferHandler(), resource -> true,
                    this.fluidTank.getFluidAmount(), null);
        }

        this.containerslot.processFromTank(this.fluidTank, this.outputSlot);
        if (this.fluidTank.getCapacity() - this.fluidTank.getFluidAmount() >= FluidType.BUCKET_VOLUME) {
            needsInvUpdate = this.containerslot1.processIntoTank(this.fluidTank, this.outputSlot);
        }
        if (this.upgradeSlot.tickNoMark() && needsInvUpdate) {
            this.setUpgradestat();
        }

    }

    public void updateField(String name, CustomPacketBuffer is) {

        if (name.equals("fluidTank")) {
            try {
                this.fluidTank.setFluid(((MachineFluidTank) DecoderHandler.decode(is)).getFluid());
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        super.updateField(name, is);
    }


    public ContainerMenuTank getGuiContainer(Player entityPlayer) {
        return new ContainerMenuTank(entityPlayer, this);
    }


    public CustomWorldContainer.MenuScreen getGui(Player entityPlayer, ContainerMenuBase<? extends CustomWorldContainer> isAdmin) {
        return new ScreenTank(new ContainerMenuTank(entityPlayer, this));
    }


    public void onLoaded() {
        super.onLoaded();
        if (!this.level.isClientSide()) {
            setUpgradestat();
            if (this.getLevel().getBlockEntity(this.pos.offset(Direction.DOWN.getUnitVec3i())) instanceof BlockEntityLiquedTank liquedTank) {
                blockEntityLiquedTankDown = liquedTank;
            } else {
                blockEntityLiquedTankDown = null;
            }
        }
    }

    public void setUpgradestat() {
    }


    public void setChanged() {
        super.setChanged();
        if (!this.level.isClientSide()) {
            setUpgradestat();
        }
    }


    public Set<UpgradableProperty> getUpgradableProperties() {
        return EnumSet.of(UpgradableProperty.Transformer,
                UpgradableProperty.ItemExtract, UpgradableProperty.ItemInput, UpgradableProperty.FluidInput,
                UpgradableProperty.FluidExtract
        );
    }

}
