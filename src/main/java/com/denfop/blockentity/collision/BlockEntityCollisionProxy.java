package com.denfop.blockentity.collision;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import static com.denfop.IUItem.COLLISION_PROXY_STATE;

public class BlockEntityCollisionProxy extends BlockEntity {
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
        if (masterPos == null) {
            if (this.masterPos == null) {
                return;
            }
        } else if (masterPos.equals(this.masterPos)) {
            return;
        }

        this.masterPos = masterPos;
    }

    @Override
    public void load(
            CompoundTag tag
    ) {
        super.load(tag);

        if (tag.contains("masterX")
                && tag.contains("masterY")
                && tag.contains("masterZ")) {
            this.masterPos = new BlockPos(
                    tag.getInt("masterX"),
                    tag.getInt("masterY"),
                    tag.getInt("masterZ")
            );
        } else {
            this.masterPos = null;
        }
    }

    @Override
    protected void saveAdditional(
            CompoundTag tag
    ) {
        super.saveAdditional(tag);

        if (masterPos != null) {
            tag.putInt(
                    "masterX",
                    masterPos.getX()
            );

            tag.putInt(
                    "masterY",
                    masterPos.getY()
            );

            tag.putInt(
                    "masterZ",
                    masterPos.getZ()
            );
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();

        saveAdditional(tag);

        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public @NotNull
    <T> LazyOptional<T> getCapability(
            @NotNull Capability<T> cap
    ) {
        return getCapability(
                cap,
                null
        );
    }

    @Override
    public @NotNull
    <T> LazyOptional<T> getCapability(
            @NotNull Capability<T> cap,
            @Nullable Direction side
    ) {
        Level level = this.level;

        if (level == null || masterPos == null) {
            return LazyOptional.empty();
        }

        BlockEntity master =
                level.getBlockEntity(masterPos);

        if (master == null || master.isRemoved()) {
            return LazyOptional.empty();
        }

        return master.getCapability(
                cap,
                side
        );
    }
}
