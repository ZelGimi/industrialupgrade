package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;

public class PackerUpdateClientAddStack implements IPacket {
    public PackerUpdateClientAddStack() {
    }

    public PackerUpdateClientAddStack(Player player, ItemStack stack) {
        this(player, stack, false);
    }

    public PackerUpdateClientAddStack(
            Player player,
            ItemStack stack,
            boolean replaceCarried
    ) {
        CustomPacketBuffer buffer = new CustomPacketBuffer();
        buffer.writeByte(getId());

        try {
            EncoderHandler.encode(buffer, stack);
            buffer.writeBoolean(replaceCarried);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        IUCore.network.getServer().sendPacket(
                buffer,
                (ServerPlayer) player
        );
    }

    @Override
    public byte getId() {
        return 115;
    }

    @Override
    public void readPacket(
            final CustomPacketBuffer buffer,
            final Player player
    ) {
        try {
            ItemStack stack =
                    (ItemStack) DecoderHandler.decode(buffer);

            boolean replaceCarried = buffer.readBoolean();

            if (replaceCarried) {
                player.containerMenu.setCarried(stack.copy());
                return;
            }

            ItemStack carried = player.containerMenu.getCarried();

            if (carried.isEmpty() || stack.isEmpty()) {
                return;
            }

            ItemStack remaining = carried.copy();
            remaining.shrink(Math.min(stack.getCount(), remaining.getCount()));

            player.containerMenu.setCarried(remaining);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.SERVER;
    }
}
