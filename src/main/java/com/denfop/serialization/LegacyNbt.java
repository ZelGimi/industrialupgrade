package com.denfop.serialization;

import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;

import java.util.UUID;


public final class LegacyNbt {

    private LegacyNbt() {}

    public static ListTag getList(CompoundTag tag, String key, int elementType) {
        ListTag list = tag.getListOrEmpty(key);
        for (Tag entry : list) {
            if (entry.getId() != elementType) {
                return new ListTag();
            }
        }
        return list;
    }

    public static boolean contains(CompoundTag tag, String key, int type) {
        Tag value = tag.get(key);
        if (type == 99) {
            return value instanceof NumericTag;
        }
        return value != null && value.getId() == type;
    }

    public static UUID getUUID(CompoundTag tag, String key) {
        return tag.read(key, UUIDUtil.CODEC)
                .orElseThrow(() -> new IllegalArgumentException("Missing or invalid UUID at " + key));
    }
}
