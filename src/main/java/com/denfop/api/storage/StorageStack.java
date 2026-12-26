package com.denfop.api.storage;

import com.denfop.utils.ModUtils;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.PatchedDataComponentMap;


public class StorageStack {
    private final PatchedDataComponentMap tag;
    private int count;
    private final int slot;

    public StorageStack(DataComponentMap tag, int count, int slot) {
        if (tag == null) {
            this.tag = null;
        } else if (tag instanceof PatchedDataComponentMap patched) {
            this.tag = patched.copy();
        } else {
            this.tag = new PatchedDataComponentMap(DataComponentMap.EMPTY);
            this.tag.setAll(tag);
        }
        this.count = Math.max(0, count);
        this.slot = slot;
    }

    public StorageStack copy() {
        return new StorageStack(tag, count, slot);
    }

    public int getSlot() {
        return slot;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null) return false;
        if (!(o instanceof StorageStack that)) return false;
        return ModUtils.compareNbt(tag, that.tag, true);
    }

    public PatchedDataComponentMap getTag() {
        return tag == null ? null : tag.copy();
    }

    public void addCount(int count) {
        this.count = Math.clamp((long) this.count + count, 0, Integer.MAX_VALUE);
    }

    public void removeCount(int count) {
        this.count = Math.clamp((long) this.count - count, 0, Integer.MAX_VALUE);
    }

    public int getCount() {
        return count;
    }

    @Override
    public int hashCode() {
        return com.denfop.api.storage.autocrafting.SameStack.componentHash(tag);
    }
}
