package com.denfop.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BeeSavedPositionsTest {

    @Test
    void readsPositionsWrittenBy1211AndKeepsCropOrder() {
        CompoundTag saved = new CompoundTag();
        saved.putIntArray("IUCustomHivePos", new int[]{-30_000_000, 240, 30_000_000});
        saved.putIntArray("IUCurrentCropTarget", new int[]{120, -63, -85});
        ListTag crops = new ListTag();
        crops.add(new IntArrayTag(new int[]{120, -63, -85}));
        crops.add(new IntArrayTag(new int[]{-7, 318, 25}));
        saved.put("IUCropTargets", crops);
        CompoundTag untouched = saved.copy();

        BeeSavedPositions positions = read(saved);
        assertEquals(new BlockPos(-30_000_000, 240, 30_000_000), positions.hive());
        assertEquals(new BlockPos(120, -63, -85), positions.currentCrop());
        assertEquals(List.of(new BlockPos(120, -63, -85), new BlockPos(-7, 318, 25)), positions.cropTargets());
        assertEquals(untouched, saved);
    }

    @Test
    void acceptsWrappedPositionsAndOlderHiveKey() {
        CompoundTag hive = new CompoundTag();
        hive.putIntArray("position", new int[]{-3, 67, 5});
        CompoundTag saved = new CompoundTag();
        saved.put("HivePos", hive);
        ListTag crops = new ListTag();
        crops.add(hive.copy());
        saved.put("IUCropTargets", crops);

        BlockPos pos = new BlockPos(-3, 67, 5);
        assertEquals(new BeeSavedPositions(pos, null, List.of(pos)), read(saved));
    }

    @Test
    void writesCanonicalArraysAndOmitsMissingLocations() {
        BeeSavedPositions positions = new BeeSavedPositions(
                new BlockPos(-13, 76, 0), null, List.of(new BlockPos(0, -64, 24))
        );
        ProblemReporter.Collector problems = new ProblemReporter.Collector();
        TagValueOutput output = TagValueOutput.createWithoutContext(problems);
        positions.write(output);
        CompoundTag saved = output.buildResult();

        assertTrue(problems.isEmpty(), problems::getReport);
        assertEquals(new IntArrayTag(new int[]{-13, 76, 0}), saved.get("IUCustomHivePos"));
        assertFalse(saved.contains("IUCurrentCropTarget"));
        assertEquals(positions, read(saved));
        assertEquals(new BeeSavedPositions(null, null, List.of()), read(new CompoundTag()));
    }

    private static BeeSavedPositions read(CompoundTag tag) {
        ProblemReporter.Collector problems = new ProblemReporter.Collector();
        BeeSavedPositions positions = BeeSavedPositions.read(TagValueInput.create(problems, RegistryAccess.EMPTY, tag));
        assertTrue(problems.isEmpty(), problems::getReport);
        return positions;
    }
}
