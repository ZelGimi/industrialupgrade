package com.denfop.render.animation;

import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.network.DecoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.PacketUpdateFieldTile;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import java.io.IOException;

public final class ElementalVisual {
    public static final String FIELD = "iu_elemental_visual_v1";
    private long sent = Long.MIN_VALUE;
    private boolean lastWorking;
    private boolean lastDone;
    private double lastProgress;
    private ItemStack lastResult = ItemStack.EMPTY;
    private double progress, rate;
    private long received = Long.MIN_VALUE, completedAt = Long.MIN_VALUE;
    private boolean working;
    public ItemStack result = ItemStack.EMPTY, completedResult = ItemStack.EMPTY;

    public void publish(BlockEntityBase tile, boolean work, boolean done, double p, double step, ItemStack output) {
        long now = tile.getLevel().getGameTime();
        p = clamp(p);
        boolean changed = work != lastWorking || (done && !lastDone)
                || (work && p < lastProgress && !lastDone) || !ItemStack.matches(lastResult, output);
        if (!work && !done && !lastWorking)
            return;
        if (!changed && sent != Long.MIN_VALUE && now - sent < 5)
            return;
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("working", work);
        tag.putBoolean("done", done);
        tag.putDouble("p", p);
        tag.putDouble("rate", clamp(step));
        if (!output.isEmpty())
            tag.put("result", output.save(tile.getLevel().registryAccess()));
        new PacketUpdateFieldTile(tile, FIELD, tag);
        sent = now;
        lastWorking = work;
        lastDone = done;
        lastProgress = p;
        lastResult = output.copy();
    }

    public void receive(BlockEntityBase tile, CustomPacketBuffer buffer) {
        try {
            CompoundTag tag = (CompoundTag) DecoderHandler.decode(buffer);
            if (tile.getLevel() == null || !tile.getLevel().isClientSide())
                return;
            received = tile.getLevel().getGameTime();
            working = tag.getBoolean("working");
            progress = clamp(tag.getDouble("p"));
            rate = clamp(tag.getDouble("rate"));
            result = tag.contains("result") ? ItemStack.parseOptional(tile.getLevel().registryAccess(), tag.getCompound("result"))
                    : ItemStack.EMPTY;
            if (tag.getBoolean("done")) {
                completedAt = received;
                completedResult = result;
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public double progress(double now) {
        if (received == Long.MIN_VALUE || !working)
            return 0;
        return clamp(progress + Math.max(0, Math.min(5, now - received)) * rate);
    }

    public double flash(double now) {
        if (completedAt == Long.MIN_VALUE)
            return 0;
        return clamp(1 - (now - completedAt) / 8.0);
    }

    public static double clamp(double v) {
        return Double.isFinite(v) ? Math.max(0, Math.min(1, v)) : 0;
    }
}
