package com.denfop.blockentity.mechanism;

import com.denfop.config.ModConfig;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.api.upgrades.IUpgradableBlock;
import com.denfop.api.upgrades.UpgradableProperty;
import com.denfop.api.vein.common.Type;
import com.denfop.api.vein.common.VeinBase;
import com.denfop.api.vein.common.VeinSystem;
import com.denfop.blockentity.base.BlockEntityElectricLiquidTankInventory;
import com.denfop.blockentity.base.IManufacturerBlock;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.FluidName;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.componets.Fluids;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMenuGasPump;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.inventory.Inventory;
import com.denfop.inventory.InventoryFluid;
import com.denfop.inventory.InventoryFluidByList;
import com.denfop.inventory.InventoryUpgrade;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.PacketUpdateFieldTile;
import com.denfop.screen.ScreenGasPump;
import com.denfop.screen.ScreenIndustrialUpgrade;
import com.denfop.sound.EnumSound;
import com.denfop.utils.Keyboard;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.apache.commons.lang3.mutable.MutableObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class BlockEntityGasPump extends BlockEntityElectricLiquidTankInventory implements IUpgradableBlock,
        IManufacturerBlock {
    public final int defaultTier;
    public final InventoryUpgrade upgradeSlot;
    public final InventoryFluid containerslot;
    public int levelBlock;
    public boolean find;
    public int count;
    public int maxcount;
    public VeinBase vein;
    public int type;

    public BlockEntityGasPump(BlockPos pos, BlockState state) {
        super(ModConfig.mechanismDouble("gas_installation_energy_storage", 50000.0D), 14,
                ModConfig.mechanismInt("gas_installation_tank_capacity", 20),
                Fluids.fluidPredicate(FluidName.fluidgas.getInstance().get()),
                BlockBaseMachine3Entity.gas_pump, pos, state);
        this.containerslot = new InventoryFluidByList(this,
                Inventory.TypeItemSlot.INPUT, 1, InventoryFluid.TypeFluidSlot.OUTPUT,
                FluidName.fluidgas.getInstance().get());
        this.upgradeSlot = new InventoryUpgrade(this, 4);
        this.defaultTier = 14;
        this.levelBlock = 0;
        this.fluidTank.setTypeItemSlot(Inventory.TypeItemSlot.INPUT);
        this.fluidTank.setTypeItemSlot(Inventory.TypeItemSlot.OUTPUT);
    }

    private static int applyModifier(int extra) {
        double ret = Math.round(14.0D + extra);
        return ret > 2.147483647E9D ? Integer.MAX_VALUE : (int) ret;
    }

    public MultiBlockEntity getTeBlock() {
        return BlockBaseMachine3Entity.gas_pump;
    }

    public BlockTileEntity getBlock() {
        return IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.gas_pump);
    }

    @Override
    public int getLevelMechanism() {
        return this.levelBlock;
    }

    public void setLevelMech(int levelBlock) {
        this.levelBlock = Math.max(0, Math.min(10, levelBlock));
        this.setChanged();
    }

    @Override
    public void removeLevel(int level) {
        this.levelBlock = Math.max(0, this.levelBlock - level);
        this.setChanged();
    }

    @Override
    public void addInformation(ItemStack stack, List<String> tooltip) {
        if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
            tooltip.add(Localization.translate("press.lshift"));
        }
        if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
            tooltip.add(Localization.translate("iu.machines_work_energy") + 2
                    + Localization.translate("iu.machines_work_energy_type_eu"));
        }
        super.addInformation(stack, tooltip);
    }

    @Override
    public CompoundTag writeToNBT(CompoundTag tag) {
        super.writeToNBT(tag);
        tag.putInt("level", this.levelBlock);
        tag.putBoolean("find", this.find);
        return tag;
    }

    @Override
    public void readFromNBT(CompoundTag tag) {
        super.readFromNBT(tag);
        this.levelBlock = Math.max(0, Math.min(10,
                tag.contains("level") ? tag.getInt("level") : tag.getInt("levelMech")));
        this.find = tag.getBoolean("find");
    }

    @Override
    public void readContainerPacket(CustomPacketBuffer buffer) {
        super.readContainerPacket(buffer);
        try {
            count = (int) DecoderHandler.decode(buffer);
            find = (boolean) DecoderHandler.decode(buffer);
            maxcount = (int) DecoderHandler.decode(buffer);
            levelBlock = (int) DecoderHandler.decode(buffer);
            type = (int) DecoderHandler.decode(buffer);
            vein = (VeinBase) DecoderHandler.decode(buffer);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public CustomPacketBuffer writeContainerPacket() {
        CustomPacketBuffer packet = super.writeContainerPacket();
        try {
            EncoderHandler.encode(packet, count);
            EncoderHandler.encode(packet, find);
            EncoderHandler.encode(packet, maxcount);
            EncoderHandler.encode(packet, levelBlock);
            EncoderHandler.encode(packet, type);
            EncoderHandler.encode(packet, vein);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return packet;
    }

    public VeinBase getVein() {
        return vein;
    }

    @Override
    public boolean onActivated(Player player, InteractionHand hand, Direction side, Vec3 hit) {
        if (levelBlock < 10) {
            ItemStack stack = player.getItemInHand(hand);
            if (!stack.getItem().equals(IUItem.upgrade_speed_creation.getItem())) {
                return super.onActivated(player, hand, side, hit);
            }
            stack.shrink(1);
            this.levelBlock++;
            this.setChanged();
            return true;
        }
        return super.onActivated(player, hand, side, hit);
    }

    public List<ItemStack> getWrenchDrops(Player player, int fortune) {
        List<ItemStack> drops = super.getWrenchDrops(player, fortune);
        if (this.levelBlock != 0) {
            drops.add(new ItemStack(IUItem.upgrade_speed_creation.getItem(), this.levelBlock));
            this.levelBlock = 0;
        }
        return drops;
    }

    private void updateTileEntityField() {
        new PacketUpdateFieldTile(this, "vein", vein);
        new PacketUpdateFieldTile(this, "count", count);
        new PacketUpdateFieldTile(this, "maxcount", maxcount);
        new PacketUpdateFieldTile(this, "find", find);
        new PacketUpdateFieldTile(this, "type", type);
    }

    public ItemStack adjustDrop(ItemStack drop, boolean wrench) {
        drop = super.adjustDrop(drop, wrench);
        if (drop.is(this.getPickBlock(null, null).getItem())
                && (wrench || this.teBlock.getDefaultDrop() == com.denfop.blocks.state.DefaultDrop.Self)) {
            CompoundTag tag = ModUtils.nbt(drop);
            if (this.fluidTank.getFluidAmount() > 0) {
                tag.put("fluid", this.fluidTank.getFluid().save(level.registryAccess(), new CompoundTag()));
            }
        }
        return drop;
    }

    @Override
    public void onPlaced(ItemStack stack, LivingEntity placer, Direction facing) {
        super.onPlaced(stack, placer, facing);
        if (this.level.isClientSide) {
            return;
        }
        this.vein = VeinSystem.system.getVein(this.getWorld().getChunk(this.pos).getPos());
        if (this.vein != VeinSystem.system.getEMPTY()) {
            this.find = this.vein.get();
            this.count = this.vein.getCol();
            this.maxcount = this.vein.getMaxCol();
            this.type = this.vein.getType().ordinal();
        }
        if (stack.has(DataComponentsInit.DATA) && stack.get(DataComponentsInit.DATA).contains("fluid")) {
            FluidStack fluidStack = FluidStack.parseOptional(level.registryAccess(),
                    (CompoundTag) stack.get(DataComponentsInit.DATA).get("fluid"));
            if (fluidStack != null) {
                this.fluidTank.fill(fluidStack, IFluidHandler.FluidAction.EXECUTE);
            }
            new PacketUpdateFieldTile(this, "fluidTank", fluidTank);
        }
        updateTileEntityField();
    }

    public void updateField(String name, CustomPacketBuffer buffer) {
        if (name.equals("fluidTank")) {
            try {
                FluidTank tank = (FluidTank) DecoderHandler.decode(buffer);
                this.fluidTank.readFromNBT(buffer.registryAccess(), tank.writeToNBT(buffer.registryAccess(),
                        new CompoundTag()));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        if (name.equals("vein")) {
            try {
                vein = (VeinBase) DecoderHandler.decode(buffer);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        if (name.equals("count")) {
            try {
                count = (int) DecoderHandler.decode(buffer);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        if (name.equals("maxcount")) {
            try {
                maxcount = (int) DecoderHandler.decode(buffer);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        if (name.equals("find")) {
            try {
                find = (boolean) DecoderHandler.decode(buffer);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        if (name.equals("type")) {
            try {
                type = (int) DecoderHandler.decode(buffer);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        super.updateField(name, buffer);
    }

    @Override
    public void onLoaded() {
        super.onLoaded();
        if (this.level.isClientSide) {
            return;
        }
        this.vein = VeinSystem.system.getVein(this.getWorld().getChunk(this.pos).getPos());
        if (this.vein != VeinSystem.system.getEMPTY()) {
            if (this.find && !this.vein.get()) {
                VeinSystem.system.markFieldFound(this.level, this.vein);
            }
            this.find = this.vein.get();
            refreshFieldStats(VeinSystem.system.getFieldMembers(this.level, this.vein.getChunk()));
            this.type = this.vein.getType().ordinal();
        }
        updateTileEntityField();
    }

    public void updateEntityServer() {
        super.updateEntityServer();
        if (this.vein == null || this.vein.getType() != Type.GAS) {
            return;
        }

        MutableObject<ItemStack> output = new MutableObject<>();
        if (this.containerslot.transferFromTank(this.fluidTank, output, true)
                && (output.getValue() == null || this.outputSlot.canAdd(output.getValue()))) {
            this.containerslot.transferFromTank(this.fluidTank, output, false);
            if (output.getValue() != null) {
                this.outputSlot.add(output.getValue());
            }
        }

        List<VeinBase> members = VeinSystem.system.getFieldMembers(this.level, new ChunkPos(this.pos));
        refreshFieldStats(members);
        boolean produced = false;
        if (this.energy.getEnergy() >= 2 && this.find
                && this.fluidTank.getFluidAmount() < this.fluidTank.getCapacity()) {
            produced = getGas(members);
        }

        if (produced) {
            if (!this.getActive()) {
                this.setActive(true);
                initiate(0);
            }
        } else if (this.getActive()) {
            this.setActive(false);
            initiate(2);
        }
        syncFieldStats();
    }

    private boolean getGas(List<VeinBase> members) {
        List<VeinBase> candidates = new ArrayList<>();
        for (VeinBase member : members) {
            if (member.getType() == Type.GAS && member.getCol() > 0) {
                candidates.add(member);
            }
        }
        ChunkPos origin = new ChunkPos(this.pos);
        candidates.sort(Comparator
                .comparingInt((VeinBase member) -> member.getSize().getId())
                .thenComparingLong(member -> distanceSquared(member.getChunk(), origin)));

        for (VeinBase source : candidates) {
            int tankSpace = this.fluidTank.getCapacity() - this.fluidTank.getFluidAmount();
            int configuredRate = Math.max(1, this.levelBlock * 15 + 5);
            int rate = Math.min(configuredRate, source.getSize().getMaxExtractionPerTick());
            int amount = Math.min(Math.min(rate, source.getCol()), tankSpace);
            if (amount <= 0) {
                continue;
            }

            int accepted = this.fluidTank.fill(
                    new FluidStack(FluidName.fluidgas.getInstance().get(), amount),
                    IFluidHandler.FluidAction.EXECUTE);
            if (accepted <= 0) {
                continue;
            }

            source.removeCol(accepted);
            this.energy.useEnergy(2);
            if (this.upgradeSlot.tickNoMark()) {
                setUpgradestat();
            }
            refreshFieldStats(members);
            return true;
        }
        return false;
    }

    private void refreshFieldStats(List<VeinBase> members) {
        int remaining = 0;
        int maximum = 0;
        for (VeinBase member : members) {
            if (member.getType() == Type.GAS) {
                remaining += Math.max(0, member.getCol());
                maximum += Math.max(0, member.getMaxCol());
            }
        }
        this.count = remaining;
        this.maxcount = maximum;
        this.type = this.vein == null ? Type.EMPTY.ordinal() : this.vein.getType().ordinal();
        this.find = this.vein != null && this.vein.get();
    }

    private void syncFieldStats() {
        if (this.level == null || this.level.isClientSide || this.level.getGameTime() % 4 != 0) {
            return;
        }
        new PacketUpdateFieldTile(this, "count", this.count);
        new PacketUpdateFieldTile(this, "maxcount", this.maxcount);
        new PacketUpdateFieldTile(this, "find", this.find);
        new PacketUpdateFieldTile(this, "type", this.type);
    }

    private static long distanceSquared(ChunkPos a, ChunkPos b) {
        long dx = (long) a.x - b.x;
        long dz = (long) a.z - b.z;
        return dx * dx + dz * dz;
    }

    public void setChanged() {
        super.setChanged();
        if (!level.isClientSide) {
            setUpgradestat();
        }
    }

    public void setUpgradestat() {
        this.energy.setSinkTier(applyModifier(this.upgradeSlot.extraTier));
    }

    public double getEnergy() {
        return this.energy.getEnergy();
    }

    public boolean useEnergy(double amount) {
        if (this.energy.getEnergy() >= amount) {
            this.energy.useEnergy(amount);
            return true;
        }
        return false;
    }

    public String getStartSoundFile() {
        return "Machines/oilgetter.ogg";
    }

    public String getInterruptSoundFile() {
        return "Machines/InterruptOne.ogg";
    }

    @Override
    public ContainerMenuGasPump getGuiContainer(Player player) {
        return new ContainerMenuGasPump(player, this);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ScreenIndustrialUpgrade<ContainerMenuBase<? extends CustomWorldContainer>> getGui(
            Player player, ContainerMenuBase<? extends CustomWorldContainer> menu) {
        return new ScreenGasPump((ContainerMenuGasPump) menu);
    }

    @Override
    public Set<UpgradableProperty> getUpgradableProperties() {
        return EnumSet.of(UpgradableProperty.Transformer, UpgradableProperty.FluidExtract);
    }

    @Override
    public SoundEvent getSound() {
        return EnumSound.oilgetter.getSoundEvent();
    }
}
