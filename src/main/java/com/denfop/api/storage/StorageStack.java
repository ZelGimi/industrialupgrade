package com.denfop.api.storage;

import com.denfop.utils.ModUtils;
import net.minecraft.nbt.CompoundTag;

import java.util.Objects;

public class StorageStack {
    private final CompoundTag tag;
    private int count;
    private int slot;

    public StorageStack(CompoundTag tag, int count, int slot) {
        this.tag = tag == null ? null : tag.copy();
        this.count = count;
        this.slot = slot;
    }

    public StorageStack copy() {
        return new StorageStack(tag != null ? tag.copy() : null, count, slot);
    }

    public int getSlot() {
        return slot;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        return o instanceof StorageStack that && com.denfop.api.storage.autocrafting.SameStack.exactTagsEqual(tag,
                that.tag);
    }

    public CompoundTag getTag() {
        return tag;
    }

    public void addCount(int count) {
        this.count += count;
    }

    public void removeCount(int count) {
        this.count -= count;
    }

    public int getCount() {
        return count;
    }

    @Override
    public int hashCode() {
        return com.denfop.api.storage.autocrafting.SameStack.exactTagHash(tag);
    }
}
