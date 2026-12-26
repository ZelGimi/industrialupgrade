package com.denfop.blockentity.mechanism;

import com.denfop.config.ModConfig;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.collision.MultiCellCollisionManager;
import com.denfop.blockentity.collision.BlockEntityCollisionProxy;
import com.denfop.events.TickHandlerIU;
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
import com.denfop.blocks.mechanism.BlockPetrolQuarryEntity;
import com.denfop.blocks.state.DefaultDrop;
import com.denfop.componets.Fluids;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMenuOilPump;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.inventory.Inventory;
import com.denfop.inventory.InventoryFluid;
import com.denfop.inventory.InventoryFluidByList;
import com.denfop.inventory.InventoryUpgrade;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.PacketUpdateFieldTile;
import com.denfop.screen.ScreenIndustrialUpgrade;
import com.denfop.screen.ScreenOilPump;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.apache.commons.lang3.mutable.MutableObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class BlockEntityOilPump extends BlockEntityElectricLiquidTankInventory implements IUpgradableBlock,
        IManufacturerBlock {
    private static final List<AABB> AABBS_Z = Collections.singletonList(new AABB(0, 0, -1, 1, 2, 2));
    private static final List<AABB> AABBS_X = Collections.singletonList(new AABB(-1, 0, 0, 2, 2, 1));
    public final int defaultTier;
    public final InventoryUpgrade upgradeSlot;
    public final InventoryFluid containerslot;
    public int levelMech;
    private int animationSyncedLevel = -1;
    public boolean find;
    public int count;
    public int maxcount;
    public VeinBase vein;
    public int type;

    public BlockEntityOilPump(BlockPos pos, BlockState state) {
        super(ModConfig.mechanismDouble("pumpjack_energy_storage", 50000.0D), 14,
                ModConfig.mechanismInt("pumpjack_tank_capacity", 20),
                Fluids.fluidPredicate(FluidName.fluidpetroleum.getInstance().get(),
                FluidName.fluidsour_light_oil.getInstance().get(),
                FluidName.fluidsour_heavy_oil.getInstance().get(),
                FluidName.fluidsour_medium_oil.getInstance().get(),
                FluidName.fluidsweet_medium_oil.getInstance().get(),
                FluidName.fluidsweet_heavy_oil.getInstance().get()),
                BlockPetrolQuarryEntity.petrol_quarry, pos, state);

        if (state != null && this.block.facingProperty != null && state.hasProperty(this.block.facingProperty)) {
            Direction initialFacing = (Direction) state.getValue(this.block.facingProperty);
            if (initialFacing.getAxis().isHorizontal()) {
                this.facing = (byte) initialFacing.ordinal();
            }
        }
        this.containerslot = new InventoryFluidByList(this,
                Inventory.TypeItemSlot.INPUT, 1, InventoryFluid.TypeFluidSlot.OUTPUT,
                FluidName.fluidpetroleum.getInstance().get(),
                FluidName.fluidsour_light_oil.getInstance().get(),
                FluidName.fluidsour_heavy_oil.getInstance().get(),
                FluidName.fluidsour_medium_oil.getInstance().get(),
                FluidName.fluidsweet_medium_oil.getInstance().get(),
                FluidName.fluidsweet_heavy_oil.getInstance().get());
        this.upgradeSlot = new InventoryUpgrade(this, 4);
        this.defaultTier = 14;
        this.levelMech = 0;
        this.fluidTank.setTypeItemSlot(Inventory.TypeItemSlot.INPUT);
        this.fluidTank.setTypeItemSlot(Inventory.TypeItemSlot.OUTPUT);
    }

    private static int applyModifier(int extra) {
        double ret = Math.round(14.0D + extra);
        return ret > 2.147483647E9D ? Integer.MAX_VALUE : (int) ret;
    }

    public MultiBlockEntity getTeBlock() {
        return BlockPetrolQuarryEntity.petrol_quarry;
    }

    public BlockTileEntity getBlock() {
        return IUItem.oilgetter.getBlock();
    }

    @Override
    public int getLevelMechanism() {
        return this.levelMech;
    }

    @Override
    public void setLevelMech(int levelMech) {
        this.levelMech = Math.max(0, Math.min(10, levelMech));
        this.setChanged();
    }

    @Override
    public void removeLevel(int level) {
        this.levelMech = Math.max(0, this.levelMech - level);
        this.setChanged();
    }

    @Override
    public void addInformation(ItemStack stack, List<String> tooltip) {
        tooltip.add(Localization.translate("iu.oil_quarry.info"));
        if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
            tooltip.add(Localization.translate("press.lshift"));
        }
        if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
            tooltip.add(Localization.translate("iu.machines_work_energy") + 1
                    + Localization.translate("iu.machines_work_energy_type_eu"));
        }
        if (stack.get(DataComponentsInit.DATA) != null && stack.get(DataComponentsInit.DATA).contains("fluid")) {
            FluidStack fluidStack = FluidStack.parseOptional(level.registryAccess(),
                    (CompoundTag) stack.get(DataComponentsInit.DATA).get("fluid"));
            tooltip.add(Localization.translate("iu.fluid.info")
                    + fluidStack.getHoverName().getString());
            tooltip.add(Localization.translate("iu.fluid.info1") + fluidStack.getAmount() / 1000 + " B");
        }
        super.addInformation(stack, tooltip);
    }

    @Override
    public CompoundTag writeToNBT(CompoundTag tag) {
        super.writeToNBT(tag);
        tag.putInt("level", this.levelMech);
        tag.putBoolean("find", this.find);
        return tag;
    }

    @Override
    public void readFromNBT(CompoundTag tag) {
        super.readFromNBT(tag);
        this.levelMech = Math.max(0, Math.min(10,
                tag.contains("level") ? tag.getInt("level") : tag.getInt("levelMech")));
        this.find = tag.getBoolean("find");
    }

    @Override
    public CustomPacketBuffer writePacket() {
        CustomPacketBuffer packet = super.writePacket();
        try {
            EncoderHandler.encode(packet, levelMech);
        }
        catch (IOException e) {
            throw new RuntimeException(e);
        }
        return packet;
    }

    @Override
    public void readPacket(CustomPacketBuffer buffer) {
        super.readPacket(buffer);
        this.isChangeShape = true;
        try {
            levelMech = (int) DecoderHandler.decode(buffer);
        }
        catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void readContainerPacket(CustomPacketBuffer buffer) {
        super.readContainerPacket(buffer);
        try {
            count = (int) DecoderHandler.decode(buffer);
            find = (boolean) DecoderHandler.decode(buffer);
            maxcount = (int) DecoderHandler.decode(buffer);
            levelMech = (int) DecoderHandler.decode(buffer);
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
            EncoderHandler.encode(packet, levelMech);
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
        if (levelMech < 10) {
            ItemStack stack = player.getItemInHand(hand);
            if (!stack.getItem().equals(IUItem.upgrade_speed_creation.getItem())) {
                return super.onActivated(player, hand, side, hit);
            }
            stack.shrink(1);
            this.levelMech++;
            this.setChanged();
            return true;
        }
        return super.onActivated(player, hand, side, hit);
    }

    public List<ItemStack> getWrenchDrops(Player player, int fortune) {
        List<ItemStack> drops = super.getWrenchDrops(player, fortune);
        if (this.levelMech != 0) {
            drops.add(new ItemStack(IUItem.upgrade_speed_creation.getItem(), this.levelMech));
            this.levelMech = 0;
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
                && (wrench || this.teBlock.getDefaultDrop() == DefaultDrop.Self)) {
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
        this.vein = VeinSystem.system.getVein(new ChunkPos(this.pos));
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
        if (name.equals("animationLevel")) {
            try {
                levelMech = (int) DecoderHandler.decode(buffer);
            }
            catch (IOException e) {
                throw new RuntimeException(e);
            }
            return;
        }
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
        this.vein = VeinSystem.system.getVein(new ChunkPos(this.pos));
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

    @Override
    public List<AABB> getAabbs(boolean forCollision) {
        return getFacing().getAxis() == Direction.Axis.X ? AABBS_X : AABBS_Z;
    }

    @Override
    public boolean canSetFacingWrench(Direction facing, Player player) {
        if (facing != null && facing.getAxis().isHorizontal()
                && facing.getAxis() != getFacing().getAxis() && this.level != null) {
            AABB box = (facing.getAxis() == Direction.Axis.X ? AABBS_X : AABBS_Z).get(0);
            BlockPos origin = getBlockPos();
            for (int x = (int) box.minX; x < (int) box.maxX; x++) {
                for (int y = (int) box.minY; y < (int) box.maxY; y++) {
                    for (int z = (int) box.minZ; z < (int) box.maxZ; z++) {
                        BlockPos pos = origin.offset(x, y, z);
                        if (pos.equals(origin))
                            continue;
                        if (!this.level.hasChunkAt(pos) || this.level.isOutsideBuildHeight(pos))
                            return false;
                        BlockState state = this.level.getBlockState(pos);
                        if (state.is(IUItem.COLLISION_PROXY.get())) {
                            if (!(this.level.getBlockEntity(pos) instanceof BlockEntityCollisionProxy proxy)
                                    || !origin.equals(proxy.getMasterPos()))
                                return false;
                        } else if (!state.isAir() && !state.canBeReplaced()) {
                            return false;
                        }
                    }
                }
            }
        }
        return super.canSetFacingWrench(facing, player);
    }

    @Override
    public void setFacing(Direction facing) {
        Direction previous = getFacing();
        super.setFacing(facing);
        if (previous == getFacing())
            return;
        this.isChangeShape = true;
        if (this.level != null && !this.level.isClientSide) {
            this.setChanged();
            BlockPos masterPos = getBlockPos();
            TickHandlerIU.requestSingleWorldTick(this.level, world -> {
                if (world.hasChunkAt(masterPos) && world.getBlockEntity(masterPos) == this) {
                    MultiCellCollisionManager.refresh(world, masterPos);
                }
            });
        }
    }

    public void updateEntityServer() {
        super.updateEntityServer();
        if (animationSyncedLevel != levelMech) {
            animationSyncedLevel = levelMech;
            new PacketUpdateFieldTile(this, "animationLevel", levelMech);
        }
        if (this.vein == null || this.vein.getType() != Type.OIL) {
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
        if (this.energy.getEnergy() >= 1 && this.find
                && this.fluidTank.getFluidAmount() < this.fluidTank.getCapacity()) {
            produced = get_oil(members);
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

    private boolean get_oil(List<VeinBase> members) {
        List<VeinBase> candidates = new ArrayList<>();
        for (VeinBase member : members) {
            if (member.getType() == Type.OIL && member.getCol() > 0) {
                candidates.add(member);
            }
        }
        ChunkPos origin = new ChunkPos(this.pos);
        candidates.sort(Comparator
                .comparingInt((VeinBase member) -> member.getSize().getId())
                .thenComparingLong(member -> distanceSquared(member.getChunk(), origin)));

        for (VeinBase source : candidates) {
            int tankSpace = this.fluidTank.getCapacity() - this.fluidTank.getFluidAmount();
            int configuredRate = Math.max(1, this.levelMech * 15 + 5);
            int rate = Math.min(configuredRate, source.getSize().getMaxExtractionPerTick());
            int amount = Math.min(Math.min(rate, source.getCol()), tankSpace);
            if (amount <= 0) {
                continue;
            }

            int variety = source.getMeta() / 3;
            int oilType = source.getMeta() % 3;
            net.minecraft.world.level.material.Fluid fluid;
            if (variety == 0) {
                fluid = switch (oilType) {
                    case 1 -> FluidName.fluidsweet_medium_oil.getInstance().get();
                    case 2 -> FluidName.fluidsweet_heavy_oil.getInstance().get();
                    default -> FluidName.fluidpetroleum.getInstance().get();
                };
            } else {
                fluid = switch (oilType) {
                    case 0 -> FluidName.fluidsour_light_oil.getInstance().get();
                    case 1 -> FluidName.fluidsour_medium_oil.getInstance().get();
                    default -> FluidName.fluidsour_heavy_oil.getInstance().get();
                };
            }

            int accepted = this.fluidTank.fill(new FluidStack(fluid, amount), IFluidHandler.FluidAction.EXECUTE);
            if (accepted <= 0) {
                continue;
            }

            source.removeCol(accepted);
            this.energy.useEnergy(1);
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
            if (member.getType() == Type.OIL) {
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
    public ContainerMenuOilPump getGuiContainer(Player player) {
        return new ContainerMenuOilPump(player, this);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ScreenIndustrialUpgrade<ContainerMenuBase<? extends CustomWorldContainer>> getGui(
            Player player, ContainerMenuBase<? extends CustomWorldContainer> menu) {
        return new ScreenOilPump((ContainerMenuOilPump) menu);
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
