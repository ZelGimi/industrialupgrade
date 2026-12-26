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

public class PacketClearUpdatePatternMonitor implements IPacket {

    private CustomPacketBuffer buffer;

    public PacketClearUpdatePatternMonitor() {

    }


    public PacketClearUpdatePatternMonitor(BlockEntityPatternMonitor base) {
        CustomPacketBuffer customPacketBuffer = new CustomPacketBuffer(base.registryAccess());
        customPacketBuffer.writeByte(getId());

        try {
            EncoderHandler.encode(customPacketBuffer, base.getLevel());
            EncoderHandler.encode(customPacketBuffer, base.getPos());
            buffer = customPacketBuffer;
        } catch (IOException ignored) {
        }
        IUCore.network.getClient().sendPacket(this,customPacketBuffer);
    }

    @Override
    public byte getId() {
        return -49;
    }

    @Override
    public void readPacket(final CustomPacketBuffer customPacketBuffer, final Player entityPlayer) {
        try {
            Level level = (Level) DecoderHandler.decode(customPacketBuffer);
            BlockPos pos = (BlockPos) DecoderHandler.decode(customPacketBuffer);
            if (level.getBlockEntity(pos) instanceof BlockEntityPatternMonitor controller && controller.network != null) {
                for (int i = 0; i < controller.inputItems.size();i++){
                    controller.inputItems.set(i,ItemStack.EMPTY);
                }
                for (int i = 0; i < controller.outputItems.size();i++){
                    controller.outputItems.set(i,ItemStack.EMPTY);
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

