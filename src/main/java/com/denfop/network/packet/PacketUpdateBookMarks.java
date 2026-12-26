package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;

public class PacketUpdateBookMarks implements IPacket {
    public PacketUpdateBookMarks() {
    }

    public PacketUpdateBookMarks(CompoundTag event, Player player) {
        CustomPacketBuffer buffer = new CustomPacketBuffer();
        buffer.writeByte(this.getId());
        buffer.writeString(player.getName().getString());
        try {
            EncoderHandler.encode(buffer, event);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        IUCore.network.getClient().sendPacket(buffer);
    }

    @Override
    public byte getId() {
        return 74;
    }

    @Override
    public void readPacket(final CustomPacketBuffer customPacketBuffer, final Player entityPlayer) {
        if (!entityPlayer.getName().getString().equals(customPacketBuffer.readString())) {
            return;
        }
        ItemStack stack = entityPlayer.getItemInHand(InteractionHand.MAIN_HAND);
        if (entityPlayer.containerMenu instanceof com.denfop.items.book.ContainerMenuBook bookMenu) {
            if (!bookMenu.stillValid(entityPlayer))
                return;
            stack = bookMenu.base.getContainerStack();
            if (!(stack.getItem() instanceof com.denfop.items.book.ItemBook))
                return;
        }
        else
            return;
        try {
            CompoundTag tag = (CompoundTag) DecoderHandler.decode(customPacketBuffer);
            if (tag.contains("bookMark", 9))
                stack.getOrCreateTag().put("bookMark", tag.getList("bookMark", 10).copy());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.CLIENT;
    }
}
