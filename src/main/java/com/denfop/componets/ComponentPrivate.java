package com.denfop.componets;

import net.minecraft.core.UUIDUtil;
import com.denfop.serialization.LegacyNbt;
import com.denfop.IUItem;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.blockentity.base.BlockEntityTesseract;
import com.denfop.blockentity.mechanism.BlockEntitySafe;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.proxy.CommonProxy;
import com.denfop.utils.Localization;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public class ComponentPrivate extends AbstractComponent {

    private final List<String> players = new ArrayList<>();
    private final List<UUID> playersUUID = new ArrayList<>();
    boolean activate = false;

    public ComponentPrivate(final BlockEntityInventory parent) {
        super(parent);
    }

    public Player getPlayerByUUID(Level level, String name) {
        for (int i = 0; i < level.players().size(); ++i) {
            Player player = level.players().get(i);
            if (name.equals(player.getName().getString())) {
                return player;
            }
        }

        return null;
    }

    @Override
    public boolean onBlockActivated(final Player player, final InteractionHand hand) {
        super.onBlockActivated(player, hand);
        final ItemStack stack = player.getItemInHand(hand);
        if (!this.activate && !stack.isEmpty() && this.players.contains(player.getName().getString())) {
            if (stack.getItem() == IUItem.module7.getItemFromMeta(0)) {
                this.activate = true;
                List<String> stringList = stack.getOrDefault(DataComponentsInit.LIST_STRING, Collections.emptyList());
                for (String s : stringList) {

                    this.players.add(s);
                    this.playersUUID.add(getPlayerByUUID(player.level(), s).getUUID());

                }
                stack.shrink(1);
                return true;
            }
        }
        if (this.activate && !this.getParent().getLevel().isClientSide()) {
            if (!(this.players.contains(player.getName().getString()) || player.isCreative())) {
                CommonProxy.sendPlayerMessage(player, Localization.translate("iu.error"));
                return true;
            }
        }
        return false;
    }

    public void setActivate(final boolean activate) {
        this.activate = activate;
    }

    @Override
    public void onPlaced(final ItemStack stack, final LivingEntity placer, final Direction facing) {
        super.onPlaced(stack, placer, facing);
        if (placer instanceof Player) {
            players.add(placer.getName().getString());
            playersUUID.add(placer.getUUID());
        }
    }

    public boolean canEntityDestroy(Entity entity) {
        return !this.activate || (entity instanceof Player && (this.players.contains(entity.getName().getString()) || ((Player) entity).isCreative()));
    }

    @Override
    public boolean wrenchCanRemove(final Player player) {
        return !this.activate || (player != null && (this.players.contains(player.getName().getString()) || player.isCreative()));

    }

    public TypePurifierJob getPurifierJob() {
        return TypePurifierJob.ItemStack;
    }

    @Override
    public boolean canUsePurifier(final Player player) {
        return
                !(this.parent instanceof BlockEntityTesseract || parent instanceof BlockEntitySafe) &&
                        this.activate && (this.players.contains(
                        player.getName().getString()) || player.isCreative());
    }

    public ItemStack getItemStackUpgrade() {
        this.activate = false;
        final String player = this.players.get(0);
        final UUID playerUUID = this.playersUUID.get(0);
        this.players.clear();
        this.playersUUID.clear();
        this.players.add(player);
        this.playersUUID.add(playerUUID);
        return new ItemStack(IUItem.module7.getItemFromMeta(0));
    }

    @Override
    public List<ItemStack> getDrops() {
        final List<ItemStack> ret = super.getDrops();
        if (this.activate) {
            if (!(this.parent instanceof BlockEntityTesseract || parent instanceof BlockEntitySafe)) {
                ret.add(new ItemStack(IUItem.module7.getItemFromMeta(0)));
            }
        }
        return ret;
    }

    @Override
    public CompoundTag writeToNbt() {
        CompoundTag nbt = super.writeToNbt();
        nbt.putInt("size", this.players.size());
        for (int i = 0; i < this.players.size(); i++) {
            nbt.putString("player_" + i, this.players.get(i));
        }
        nbt.putInt("size1", this.playersUUID.size());
        for (int i = 0; i < this.playersUUID.size(); i++) {
            nbt.store("player_uuid_" + i, UUIDUtil.CODEC, this.playersUUID.get(i));
        }
        nbt.putBoolean("activate", activate);
        return nbt;
    }

    @Override
    public void readFromNbt(final CompoundTag nbt) {
        super.readFromNbt(nbt);
        final int size = nbt.getIntOr("size", 0);
        for (int i = 0; i < size; i++) {
            this.players.add(nbt.getStringOr("player_" + i, ""));
        }
        final int size1 = nbt.getIntOr("size1", 0);
        for (int i = 0; i < size1; i++) {
            this.playersUUID.add(LegacyNbt.getUUID(nbt, "player_uuid_" + i));
        }
        this.activate = nbt.getBooleanOr("activate", false);
    }

    @Override
    public void onContainerUpdate(ServerPlayer player) {
        CustomPacketBuffer buffer = new CustomPacketBuffer(player.registryAccess());
        buffer.writeInt(this.players.size());
        buffer.writeBoolean(this.activate);
        this.players.forEach(buffer::writeString);
        buffer.flip();
        this.setNetworkUpdate(player, buffer);
    }

    public CustomPacketBuffer updateComponent() {
        CustomPacketBuffer buffer = new CustomPacketBuffer(this.parent.registryAccess());
        buffer.writeInt(this.players.size());
        buffer.writeBoolean(this.activate);
        this.players.forEach(buffer::writeString);
        return buffer;
    }

    public void onNetworkUpdate(CustomPacketBuffer is) throws IOException {
        this.players.clear();
        try {
            int size = is.readInt();
            this.activate = is.readBoolean();
            for (int i = 0; i < size; i++) {
                this.players.add(is.readString());
            }
        } catch (Exception e) {
        }
        ;
    }

    @Override
    public void updateEntityServer() {
        super.updateEntityServer();
        if (this.playersUUID.isEmpty()) {
            playersUUID.add(UUID.randomUUID());
        }
    }

    @Override
    public boolean isServer() {
        return true;
    }

    public List<UUID> getPlayersUUID() {
        return playersUUID;
    }

    public List<String> getPlayers() {
        return players;
    }

}
