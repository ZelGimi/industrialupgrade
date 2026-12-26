package com.denfop.blockentity.mechanism;

import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.pollution.PollutionManager;
import com.denfop.api.pollution.component.ChunkLevel;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.blockentity.base.IManufacturerBlock;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.componets.Energy;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.PacketUpdateFieldTile;
import com.denfop.network.DecoderHandler;
import com.denfop.config.ModConfig;
import java.io.IOException;
import com.denfop.utils.Localization;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class BlockEntityPurifierSoil extends BlockEntityInventory implements IManufacturerBlock {
    public final Energy energy;
    public ChunkLevel chunkLevel;
    public ChunkPos chunkPos;
    public int levelBlock;
    private long soilVisualTick = Long.MIN_VALUE;
    private int soilVisualState;

    public long getSoilVisualTick() {
        return soilVisualTick;
    }

    public int getSoilVisualState() {
        return soilVisualState;
    }

    @Override
    public void updateField(String name, CustomPacketBuffer is) {
        if ("iu_soil_visual_v1".equals(name)) {
            try {
                int state = (Integer) DecoderHandler.decode(is);
                if (level != null && level.isClientSide) {
                    soilVisualState = state;
                    soilVisualTick = level.getGameTime();
                }
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            return;
        }
        super.updateField(name, is);
    }

    public BlockEntityPurifierSoil(BlockPos pos, BlockState state) {
        super(BlockBaseMachine3Entity.purifier_soil, pos, state);
        energy = this.addComponent(Energy.asBasicSink(this, 10000));
        this.chunkLevel = null;
    }

    public static int getSoilPurificationPerSecondInt(int level) {
        return 10 + Math.max(0, level) * 50;
    }

    public static double getSoilPurificationPerSecond(int level) {
        return getSoilPurificationPerSecondInt(level);
    }

    public static int getAirSideEffectPerSecondInt(int level) {
        return 25 + Math.max(0, level) * 25;
    }

    public static double getAirSideEffectPerSecond(int level) {
        return getAirSideEffectPerSecondInt(level);
    }

    @Override
    public void addInformation(ItemStack stack, List<String> tooltip) {
        super.addInformation(stack, tooltip);
        tooltip.add(Localization.translate("iu.soil_purifier.info"));
    }

    @Override
    public boolean onActivated(Player player, InteractionHand hand, Direction side, Vec3 vec3) {
        final ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(IUItem.upgrade_speed_creation.getItem())) {
            return super.onActivated(player, hand, side, vec3);
        }

        if (this.level != null && !this.level.isClientSide && this.levelBlock < 10) {
            stack.shrink(1);
            this.setLevelMech(this.levelBlock + 1);
        }
        return true;
    }

    public List<ItemStack> getWrenchDrops(Player player, int fortune) {
        List<ItemStack> ret = super.getWrenchDrops(player, fortune);
        if (this.levelBlock != 0) {
            ret.add(new ItemStack(IUItem.upgrade_speed_creation.getItem(), this.levelBlock));
            this.levelBlock = 0;
        }
        return ret;
    }

    @Override
    public void readFromNBT(final CompoundTag nbttagcompound) {
        super.readFromNBT(nbttagcompound);
        this.levelBlock = Math.max(0, Math.min(10, nbttagcompound.contains("level") ? nbttagcompound.getInt("level")
                : nbttagcompound.getInt("levelMech")));
    }

    @Override
    public CompoundTag writeToNBT(final CompoundTag nbttagcompound) {
        super.writeToNBT(nbttagcompound);
        nbttagcompound.putInt("level", this.levelBlock);
        return nbttagcompound;
    }

    @Override
    public int getLevelMechanism() {
        return this.levelBlock;
    }

    public void setLevelMech(final int levelBlock) {
        this.levelBlock = Math.max(0, Math.min(10, levelBlock));
        this.setChanged();
    }

    @Override
    public void removeLevel(final int level) {
        this.levelBlock = Math.max(0, this.levelBlock - level);
        this.setChanged();
    }

    @Override
    public void onLoaded() {
        super.onLoaded();
        this.chunkPos = new ChunkPos(this.pos);
    }

    @Override
    public CustomPacketBuffer writeContainerPacket() {
        CustomPacketBuffer customPacketBuffer = super.writeContainerPacket();
        customPacketBuffer.writeBoolean(this.chunkLevel != null);
        if (this.chunkLevel != null) {
            customPacketBuffer.writeBytes(this.chunkLevel.writePacket());
        }
        return customPacketBuffer;
    }

    @Override
    public void readContainerPacket(final CustomPacketBuffer customPacketBuffer) {
        super.readContainerPacket(customPacketBuffer);
        boolean exist = customPacketBuffer.readBoolean();
        this.chunkLevel = exist ? new ChunkLevel(customPacketBuffer) : null;
    }

    @Override
    public void updateEntityServer() {
        super.updateEntityServer();
        if (this.level == null || this.level.getGameTime() % 20 != 0) {
            return;
        }

        final PollutionManager manager = PollutionManager.pollutionManager;
        if (manager == null || this.level.dimension() != Level.OVERWORLD) {
            this.chunkLevel = null;
            this.setActive(false);
            return;
        }
        if (this.chunkPos == null) {
            this.chunkPos = new ChunkPos(this.pos);
        }
        this.chunkLevel = manager.getChunkLevelSoil(this.chunkPos);
        if (this.energy.getEnergy() > 100 && manager.purifySoil(
                this.level, this.chunkPos,
                getSoilPurificationPerSecondInt(this.levelBlock),
                getAirSideEffectPerSecondInt(this.levelBlock))) {
            this.energy.useEnergy(100);
            new PacketUpdateFieldTile(this, "iu_soil_visual_v1",
                    this.levelBlock | (ModConfig.COMMON.airPollution.get() ? 16 : 0));
            this.setActive(true);
        } else {
            this.setActive(false);
        }
    }

    public BlockTileEntity getBlock() {
        return IUItem.basemachine2.getBlock(getTeBlock());
    }

    @Override
    public MultiBlockEntity getTeBlock() {
        return BlockBaseMachine3Entity.purifier_soil;
    }
}
