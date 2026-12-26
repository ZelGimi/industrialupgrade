package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;

public class PackerUpdateClientAddStack implements IPacket {

    private CustomPacketBuffer buffer;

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
        CustomPacketBuffer customPacketBuffer =
                new CustomPacketBuffer(player.registryAccess());

        customPacketBuffer.writeByte(getId());

        try {
            EncoderHandler.encode(customPacketBuffer, stack);
            customPacketBuffer.writeBoolean(replaceCarried);
        } catch (IOException e) {
            throw new RuntimeException(
                    "Failed to encode PackerUpdateClientAddStack",
                    e
            );
        }

        this.buffer = customPacketBuffer;

        IUCore.network.getServer().sendPacket(
                this,
                customPacketBuffer,
                (ServerPlayer) player
        );
    }

    @Override
    public CustomPacketBuffer getPacketBuffer() {
        return buffer;
    }

    @Override
    public void setPacketBuffer(CustomPacketBuffer customPacketBuffer) {
        this.buffer = customPacketBuffer;
    }

    @Override
    public byte getId() {
        return 115;
    }

    @Override
    public void readPacket(
            final CustomPacketBuffer customPacketBuffer,
            final Player entityPlayer
    ) {
        try {
            ItemStack stack =
                    (ItemStack) DecoderHandler.decode(customPacketBuffer);

            boolean replaceCarried = customPacketBuffer.readBoolean();

            if (replaceCarried) {

                entityPlayer.containerMenu.setCarried(stack.copy());
                return;
            }


            ItemStack carried = entityPlayer.containerMenu.getCarried();

            if (carried.isEmpty()) {
                entityPlayer.containerMenu.setCarried(ItemStack.EMPTY);
                return;
            }

            int remainingCount = Math.max(
                    0,
                    carried.getCount() - stack.getCount()
            );

            if (remainingCount <= 0) {
                entityPlayer.containerMenu.setCarried(ItemStack.EMPTY);
            } else {
                ItemStack remaining = carried.copy();
                remaining.setCount(remainingCount);

                entityPlayer.containerMenu.setCarried(remaining);
            }

        } catch (IOException e) {
            throw new RuntimeException(
                    "Failed to decode PackerUpdateClientAddStack",
                    e
            );
        }
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.SERVER;
    }
}