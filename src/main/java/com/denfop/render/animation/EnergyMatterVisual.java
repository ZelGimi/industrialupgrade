package com.denfop.render.animation;

import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.api.recipe.MachineRecipe;
import com.denfop.network.DecoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.PacketUpdateFieldTile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import java.io.IOException;

public final class EnergyMatterVisual {
    public static final String FIELD = "iu_energy_matter_visual_v1";
    private long sent = Long.MIN_VALUE;
    private boolean lastWorking, lastComplete;
    private int lastMask;
    private ItemStack lastItem = ItemStack.EMPTY;
    private double lastProgress;
    public final EnergyMatterTimeline timeline = new EnergyMatterTimeline();
    public ItemStack result = ItemStack.EMPTY, completedResult = ItemStack.EMPTY;
    public int mask, completedMask;

    public static int mask(double[] amounts) {
        int bits = 0;
        for (int i = 0; i < Math.min(8, amounts.length); i++)
            if (amounts[i] > 0 && Double.isFinite(amounts[i]))
                bits |= 1 << i;
        return bits;
    }

    public void publish(BlockEntityBase tile, double progress, boolean working, boolean complete, MachineRecipe recipe,
            int matterMask) {
        if (tile.getLevel() == null || tile.getLevel().isClientSide)
            return;
        ItemStack item = ItemStack.EMPTY;
        if (recipe != null && recipe.getRecipe() != null && recipe.getRecipe().output != null && !recipe.getRecipe().output
                .items.isEmpty())
            item = recipe.getRecipe().output.items.get(0);
        progress = EnergyMatterTimeline.clamp(progress);
        if (item.isEmpty()) {
            progress = 0;
            working = false;
            complete = false;
            matterMask = 0;
        }
        long tick = tile.getLevel().getGameTime();
        boolean changed = !ItemStack.matches(item, lastItem) || matterMask != lastMask;
        boolean edge = working != lastWorking || (complete && !lastComplete) || (lastComplete && !complete)
                || progress < lastProgress;
        boolean periodic = sent == Long.MIN_VALUE || tick < sent || tick - sent >= (working ? 4 : 20);
        if (!changed && !edge && !periodic)
            return;
        if (!changed && !edge && !working && progress == 0 && lastProgress == 0)
            return;

        CompoundTag packet = new CompoundTag();
        packet.putDouble("p", progress);
        packet.putBoolean("work", working);
        packet.putBoolean("done", complete);
        packet.putInt("mask", matterMask & 255);
        if (!item.isEmpty())
            packet.put("result", item.save(tile.getLevel().registryAccess()));
        new PacketUpdateFieldTile(tile, FIELD, packet);
        sent = tick;
        lastWorking = working;
        lastComplete = complete;
        lastProgress = progress;
        lastMask = matterMask;
        lastItem = item.copy();
    }

    public void receive(BlockEntityBase tile, CustomPacketBuffer buffer) {
        try {
            CompoundTag packet = (CompoundTag) DecoderHandler.decode(buffer);
            if (tile.getLevel() == null || !tile.getLevel().isClientSide)
                return;
            ItemStack next = packet.contains("result") ? ItemStack.parseOptional(tile.getLevel().registryAccess(),
                    packet.getCompound("result")) : ItemStack.EMPTY;
            int nextMask = packet.getInt("mask") & 255;
            boolean changed = !ItemStack.matches(result, next) || mask != nextMask;
            boolean complete = packet.getBoolean("done");
            result = next;
            mask = nextMask;
            if (complete) {
                completedResult = next;
                completedMask = nextMask;
            }
            timeline.accept(packet.getDouble("p"), packet.getBoolean("work"), complete, changed, tile.getLevel().getGameTime());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
