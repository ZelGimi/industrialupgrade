package com.denfop.render.animation;

import com.denfop.api.recipe.MachineRecipe;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.network.DecoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.PacketUpdateFieldTile;
import com.denfop.serialization.StackNbt;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.io.UncheckedIOException;


public final class EnergyMatterVisual {

    public static final String FIELD = "iu_energy_matter_visual_v1";
    public final EnergyMatterTimeline timeline = new EnergyMatterTimeline();
    public ItemStack result = ItemStack.EMPTY;
    public ItemStack completedResult = ItemStack.EMPTY;
    public int mask;
    public int completedMask;
    private int lastMask;
    private long sent = Long.MIN_VALUE;
    private boolean lastWorking;
    private boolean lastComplete;
    private ItemStack lastItem = ItemStack.EMPTY;
    private double lastProgress;

    public static int matterMask(double[] amounts) {
        int bits = 0;
        for (int i = 0; i < Math.min(8, amounts.length); i++) {
            if (amounts[i] > 0 && Double.isFinite(amounts[i])) bits |= 1 << i;
        }
        return bits;
    }

    public void publish(
            BlockEntityBase tile,
            double progress,
            boolean working,
            boolean complete,
            MachineRecipe recipe) {
        publish(tile, progress, working, complete, recipe, 0);
    }

    public void publish(
            BlockEntityBase tile,
            double progress,
            boolean working,
            boolean complete,
            MachineRecipe recipe,
            int matterMask) {
        var level = tile.getLevel();
        if (level == null || level.isClientSide()) return;

        ItemStack item = ItemStack.EMPTY;
        if (recipe != null
                && recipe.getRecipe() != null
                && recipe.getRecipe().output != null
                && !recipe.getRecipe().output.items.isEmpty()) {
            item = recipe.getRecipe().output.items.getFirst();
        }
        progress = EnergyMatterTimeline.clamp(progress);
        if (item.isEmpty()) {
            progress = 0;
            working = false;
            complete = false;
            matterMask = 0;
        }

        long tick = level.getGameTime();
        matterMask &= 255;
        boolean itemChanged = !ItemStack.matches(item, lastItem);
        boolean changed = itemChanged || matterMask != lastMask;
        boolean edge =
                working != lastWorking || complete != lastComplete || progress < lastProgress;
        boolean heartbeat =
                sent == Long.MIN_VALUE || tick < sent || tick - sent >= (working ? 4 : 20);
        if (!changed && !edge && (!heartbeat || !working && progress == 0)) return;

        var packet = new CompoundTag();
        packet.putDouble("p", progress);
        packet.putBoolean("work", working);
        packet.putBoolean("done", complete);
        if (matterMask != 0) packet.putInt("mask", matterMask);
        if (!item.isEmpty()) packet.put("result", StackNbt.writeItem(item, level.registryAccess()));
        new PacketUpdateFieldTile(tile, FIELD, packet);

        sent = tick;
        lastWorking = working;
        lastComplete = complete;
        lastProgress = progress;
        lastMask = matterMask;
        if (itemChanged) lastItem = item.copy();
    }

    public void receive(BlockEntityBase tile, CustomPacketBuffer buffer) {
        try {
            var level = tile.getLevel();
            var packet = (CompoundTag) DecoderHandler.decode(buffer);
            if (level == null || !level.isClientSide()) return;

            var next =
                    packet.contains("result")
                            ? StackNbt.readItem(level.registryAccess(), packet.get("result"))
                            : ItemStack.EMPTY;
            int nextMask = packet.getIntOr("mask", 0) & 255;
            boolean changed = !ItemStack.matches(result, next) || nextMask != mask;
            boolean complete = packet.getBooleanOr("done", false);
            result = next;
            mask = nextMask;
            if (complete) {
                completedResult = next;
                completedMask = nextMask;
            }
            timeline.accept(
                    packet.getDoubleOr("p", 0),
                    packet.getBooleanOr("work", false),
                    complete,
                    changed,
                    level.getGameTime());
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }
}
