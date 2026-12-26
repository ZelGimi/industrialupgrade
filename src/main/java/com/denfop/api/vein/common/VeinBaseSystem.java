package com.denfop.api.vein.common;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.List;

public interface VeinBaseSystem {

    List<VeinBase> getVeinsList();

    void addVein(LevelChunk chunk, BlockPos pos);

    void addVein(CompoundTag tag);

    VeinBase getVein(ChunkPos pos);

    void unload();


    default void setChangeListener(Runnable listener) {
    }

    List<ChunkPos> getChunkPos();

    VeinBase getEMPTY();


    default List<VeinBase> getSurveyMembers(Level level, ChunkPos origin) {
        VeinBase vein = getVein(origin);
        return vein == getEMPTY() ? List.of() : List.of(vein);
    }

    default List<VeinBase> getFieldMembers(Level level, ChunkPos origin) {
        VeinBase vein = getVein(origin);
        return vein == getEMPTY() ? List.of() : List.of(vein);
    }

    default List<VeinBase> getVeinsInField(Level level, ChunkPos origin, Type type) {
        VeinBase vein = getVein(origin);
        return vein != getEMPTY() && vein.getType() == type && vein.getCol() > 0
                ? List.of(vein)
                : List.of();
    }

    default void markFieldFound(Level level, VeinBase vein) {
        if (vein != null && vein != getEMPTY()) {
            vein.setFind(true);
        }
    }
}
