package com.denfop.blockentity.collision;

import com.denfop.blockentity.base.BlockEntityBase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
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
        if (this.level instanceof ServerLevel serverLevel) {
            serverLevel.invalidateCapabilities(this.worldPosition);

            this.level.sendBlockUpdated(
                    this.worldPosition,
                    this.getBlockState(),
                    this.getBlockState(),
                    3
            );
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        var x = input.getInt(MASTER_X);
        var y = input.getInt(MASTER_Y);
        var z = input.getInt(MASTER_Z);
        this.masterPos = x.isPresent() && y.isPresent() && z.isPresent()
                ? new BlockPos(x.get(), y.get(), z.get())
                : null;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (this.masterPos != null) {
            output.putInt(MASTER_X, this.masterPos.getX());
            output.putInt(MASTER_Y, this.masterPos.getY());
            output.putInt(MASTER_Z, this.masterPos.getZ());
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public <T> T getCapability(
            @NotNull  BlockCapability<T, Direction> cap,
            @Nullable Direction side
    ) {
        Level level = this.level;

        if (level == null || masterPos == null || !level.hasChunkAt(masterPos)) {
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
