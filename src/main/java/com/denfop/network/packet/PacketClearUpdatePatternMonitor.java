package com.denfop.network.packet;

import java.util.ArrayList;
import net.minecraft.resources.ResourceLocation;
import com.denfop.containermenu.ContainerPatternMonitor;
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
        IUCore.network.getClient().sendPacket(this, customPacketBuffer);
    }

    public PacketClearUpdatePatternMonitor(BlockEntityPatternMonitor base, ResourceLocation recipeId, List<ItemStack> grid) {
        if (grid.size() != 9)
            throw new IllegalArgumentException("Expected 3x3 crafting grid");
        CustomPacketBuffer packet = new CustomPacketBuffer(base.registryAccess());
        packet.writeByte(getId());
        try {
            EncoderHandler.encode(packet, base.getLevel());
            EncoderHandler.encode(packet, base.getPos());
            packet.writeResourceLocation(recipeId);
            for (ItemStack stack : grid)
                EncoderHandler.encode(packet, stack);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot encode crafting pattern", e);
        }
        buffer = packet;
        IUCore.network.getClient().sendPacket(this, packet);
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
                if (customPacketBuffer.isReadable()) {
                    if (!(entityPlayer.containerMenu instanceof ContainerPatternMonitor menu) || menu.base != controller)
                        return;
                    ResourceLocation recipeId = customPacketBuffer.readResourceLocation();
                    List<ItemStack> grid = new ArrayList<>(9);
                    for (int i = 0; i < 9; i++)
                        grid.add((ItemStack) DecoderHandler.decode(customPacketBuffer));
                    if (!customPacketBuffer.isReadable())
                        controller.applyJeiCraftingGrid(recipeId, grid);
                    menu.broadcastChanges();
                    return;
                }

                for (int i = 0; i < controller.inputItems.size(); i++) {
                    controller.inputItems.set(i, ItemStack.EMPTY);
                }
                for (int i = 0; i < controller.outputItems.size(); i++) {
                    controller.outputItems.set(i, ItemStack.EMPTY);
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
