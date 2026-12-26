package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.containermenu.ContainerMenuUpgrade;
import com.denfop.items.ItemUpgradeModule;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public class PacketItemStackEvent implements IPacket {

    private CustomPacketBuffer buffer;

    public PacketItemStackEvent() {

    }

    public PacketItemStackEvent(int event, Player player) {
        this(event, player, -1);
    }

    public PacketItemStackEvent(int event, Player player, int menuId) {
        CustomPacketBuffer buffer = new CustomPacketBuffer(player.registryAccess());
        buffer.writeByte(this.getId());
        buffer.writeString(player.getName().getString());
        buffer.writeInt(event);
        if (menuId >= 0) buffer.writeInt(menuId);
        this.buffer = buffer;
        IUCore.network.getClient().sendPacket(this, buffer);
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
    public byte getId() {
        return 31;
    }

    @Override
    public void readPacket(final CustomPacketBuffer customPacketBuffer, final Player entityPlayer) {
        if (!(entityPlayer instanceof ServerPlayer)
                || !entityPlayer.getName().getString().equals(customPacketBuffer.readString())) {
            return;
        }
        int event = customPacketBuffer.readInt();
        if (customPacketBuffer.readableBytes() == Integer.BYTES) {
            int menuId = customPacketBuffer.readInt();
            if (entityPlayer.containerMenu instanceof ContainerMenuUpgrade menu && menu.containerId == menuId && menu.stillValid(entityPlayer)) {
                menu.base.changeDirection(event);
            }
            return;
        }
        if (customPacketBuffer.readableBytes() != 0) return;
        ItemStack stack = entityPlayer.getItemInHand(InteractionHand.MAIN_HAND);
        if (entityPlayer.containerMenu instanceof com.denfop.items.book.ContainerMenuBook bookMenu) {
            if (!bookMenu.stillValid(entityPlayer)) return;
            stack = bookMenu.base.getContainerStack();
            if (!(stack.getItem() instanceof com.denfop.items.book.ItemBook)) return;
        }
        if (!stack.isEmpty() && !(stack.getItem() instanceof ItemUpgradeModule<?>) && stack.getItem() instanceof IUpdatableItemStackEvent) {
            ((IUpdatableItemStackEvent) stack.getItem()).updateEvent(event, stack);
        }
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.CLIENT;
    }

}
