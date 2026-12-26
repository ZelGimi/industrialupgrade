package com.denfop.entity;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.List;

record BeeSavedPositions(BlockPos hive, BlockPos currentCrop, List<BlockPos> cropTargets) {
    private static final String HIVE = "IUCustomHivePos";
    private static final String LEGACY_HIVE = "HivePos";
    private static final String CURRENT_CROP = "IUCurrentCropTarget";
    private static final String CROP_TARGETS = "IUCropTargets";
    private static final Codec<BlockPos> STORED_POSITION =
            Codec.withAlternative(BlockPos.CODEC, BlockPos.CODEC.fieldOf("position").codec());

    static BeeSavedPositions read(ValueInput input) {
        BlockPos hive = input.read(HIVE, STORED_POSITION)
                .or(() -> input.read(LEGACY_HIVE, STORED_POSITION))
                .orElse(null);
        BlockPos currentCrop = input.read(CURRENT_CROP, STORED_POSITION).orElse(null);
        List<BlockPos> cropTargets = new ArrayList<>();
        input.listOrEmpty(CROP_TARGETS, STORED_POSITION).forEach(cropTargets::add);
        return new BeeSavedPositions(hive, currentCrop, cropTargets);
    }

    void write(ValueOutput output) {
        output.storeNullable(HIVE, BlockPos.CODEC, hive);
        output.storeNullable(CURRENT_CROP, BlockPos.CODEC, currentCrop);
        ValueOutput.TypedOutputList<BlockPos> positions = output.list(CROP_TARGETS, BlockPos.CODEC);
        cropTargets.forEach(positions::add);
    }
}
