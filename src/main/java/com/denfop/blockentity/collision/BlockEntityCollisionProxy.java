package com.denfop.blockentity.collision;

import com.denfop.blockentity.base.BlockEntityBase;
import mekanism.common.capabilities.Capabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapability;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static com.denfop.IUItem.COLLISION_PROXY_STATE;

public class BlockEntityCollisionProxy extends BlockEntity {
    private static final String MASTER_X = "masterX";
    private static final String MASTER_Y = "masterY";
    private static final String MASTER_Z = "masterZ";

    @Nullable
    private BlockPos masterPos;

    public BlockEntityCollisionProxy(
            BlockPos pos,
            BlockState state
    ) {
        super(
                COLLISION_PROXY_STATE.get(),
                pos,
                state
        );
    }

    @Nullable
    public BlockPos getMasterPos() {
        return masterPos;
    }

    public void setMasterPos(
            @Nullable BlockPos masterPos
    ) {
        if (masterPos != null
                && masterPos.equals(this.masterPos)) {
            return;
        }

        if (masterPos == null
                && this.masterPos == null) {
            return;
        }

        this.masterPos = masterPos;
        this.setChanged();
        if (this.level != null
                && !this.level.isClientSide) {
            this.level.sendBlockUpdated(
                    this.worldPosition,
                    this.getBlockState(),
                    this.getBlockState(),
                    3
            );
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider p_338445_) {
        super.loadAdditional(tag, p_338445_);

        if (tag.contains(MASTER_X)
                && tag.contains(MASTER_Y)
                && tag.contains(MASTER_Z)) {
            this.masterPos = new BlockPos(
                    tag.getInt(MASTER_X),
                    tag.getInt(MASTER_Y),
                    tag.getInt(MASTER_Z)
            );
        } else {
            this.masterPos = null;
        }
    }

    @Override
    protected void saveAdditional(
            CompoundTag tag, HolderLookup.Provider p_323910_
    ) {
        super.saveAdditional(tag, p_323910_);

        if (this.masterPos != null) {
            tag.putInt(
                    MASTER_X,
                    this.masterPos.getX()
            );

            tag.putInt(
                    MASTER_Y,
                    this.masterPos.getY()
            );

            tag.putInt(
                    MASTER_Z,
                    this.masterPos.getZ()
            );
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider p_323910_) {
        CompoundTag tag = new CompoundTag();
        this.saveAdditional(tag, p_323910_);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public<T> T getCapability(
            @NotNull BlockCapability<T, Direction> cap,
            @Nullable Direction side
    ) {
        Level level = this.level;

        if (level == null || masterPos == null) {
            return null;
        }

        BlockEntity masterBe =
                level.getBlockEntity(masterPos);

        if (!(masterBe instanceof BlockEntityBase master)) {
            return null;
        }

        return master.getCapability(
                cap,
                side
        );
    }
}
