package com.denfop.events;

import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.level.storage.SavedDataStorage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Function;

final class LegacySavedData {
    private LegacySavedData() {
    }

    static <T extends SavedData> T open(SavedDataStorage storage, Path dataDirectory,
                                        SavedDataType<T> type, String legacyFilename,
                                        Function<CompoundTag, T> loadLegacy) throws IOException {
        T saved = storage.get(type);
        if (saved != null) {
            return saved;
        }

        Path currentFile = type.id().withSuffix(".dat").resolveAgainst(dataDirectory);
        if (!Files.notExists(currentFile)) {
            throw new IOException("Could not read existing saved data: " + currentFile);
        }

        Path legacyFile = dataDirectory.resolve(legacyFilename);
        if (Files.notExists(legacyFile)) {
            return storage.computeIfAbsent(type);
        }

        int version = SharedConstants.getCurrentVersion().dataVersion().version();
        CompoundTag data = storage.readTagFromDisk(legacyFile, type.dataFixType(), version)
                .getCompound("data")
                .orElseThrow(() -> new IOException("Missing data compound in legacy file: " + legacyFile));
        T migrated = loadLegacy.apply(data);
        storage.set(type, migrated);
        return migrated;
    }
}
