package com.denfop.network.packet;


import com.denfop.IUCore;
import com.denfop.api.storage.autocrafting.SameStack;
import com.denfop.blockentity.storage.BlockEntityPatternMonitor;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.io.IOException;
import java.util.List;

public class PacketUpdatePatternMonitor implements IPacket {

    private CustomPacketBuffer buffer;

    public PacketUpdatePatternMonitor() {

    }


    public PacketUpdatePatternMonitor(BlockEntityPatternMonitor base, ItemStack stack,int index, boolean isInput) {
        CustomPacketBuffer customPacketBuffer = new CustomPacketBuffer(base.registryAccess());
        customPacketBuffer.writeByte(getId());

        try {
            EncoderHandler.encode(customPacketBuffer, base.getLevel());
            EncoderHandler.encode(customPacketBuffer, base.getPos());
            EncoderHandler.encode(customPacketBuffer, stack);
            customPacketBuffer.writeBoolean(isInput);
            customPacketBuffer.writeInt(index);
            this.buffer = customPacketBuffer;
        } catch (IOException ignored) {
        }
        IUCore.network.getClient().sendPacket(this,customPacketBuffer);
    }

    @Override
    public byte getId() {
        return -50;
    }

    @Override
    public void readPacket(final CustomPacketBuffer customPacketBuffer, final Player entityPlayer) {
        try {
            Level level = (Level) DecoderHandler.decode(customPacketBuffer);
            BlockPos pos = (BlockPos) DecoderHandler.decode(customPacketBuffer);
            if (level.getBlockEntity(pos) instanceof BlockEntityPatternMonitor controller && controller.network != null) {
                ItemStack itemStack = (ItemStack) DecoderHandler.decode(customPacketBuffer);
                boolean input = customPacketBuffer.readBoolean();
                int index = customPacketBuffer.readInt();
                if (input) {
                    controller.inputItems.set(index,itemStack);
                } else {
                    controller.outputItems.set(index,itemStack);
                }
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

    }

    @Override
    public CustomPacketBuffer getPacketBuffer() {
        return buffer;
    }

    @Override
    public void setPacketBuffer(CustomPacketBuffer customPacketBuffer) {
        buffer = customPacketBuffer;
    }


    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.CLIENT;
    }
}

