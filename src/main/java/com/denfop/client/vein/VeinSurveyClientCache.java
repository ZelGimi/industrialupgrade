package com.denfop.client.vein;

import com.denfop.api.vein.common.VeinSurveyEntry;
import com.denfop.network.packet.PacketVeinSurveySync;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import com.denfop.screen.ScreenQuarryVein;

import java.util.HashSet;
import java.util.List;

public final class VeinSurveyClientCache {
    private static List<VeinSurveyEntry> entries = List.of();
    private static List<PacketVeinSurveySync.ScanCell> cells = List.of();
    private static int progress;
    private static boolean scanCompleted;

    private VeinSurveyClientCache() {
    }

    public static synchronized void clear() {
        entries = List.of();
        clearScan();
        VeinSurveyCompassOverlayRenderer.clear();
    }


    public static synchronized void clearJournal() {
        entries = List.of();
    }

    public static synchronized void clearScan() {
        cells = List.of();
        progress = 0;
        scanCompleted = false;
    }

    public static synchronized void accept(BlockPos rigPos, List<VeinSurveyEntry> newEntries,
                                           List<PacketVeinSurveySync.ScanCell> newCells,
                                           int newProgress, boolean newScanCompleted) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.screen instanceof ScreenQuarryVein screen)
                || !screen.container.base.getBlockPos().equals(rigPos)) return;
        entries = List.copyOf(newEntries == null ? List.of() : newEntries);
        cells = List.copyOf(newCells == null ? List.of() : newCells);
        progress = newProgress;
        scanCompleted = newScanCompleted;
        screen.onJournalSynced();
    }

    public static synchronized void acceptLiveScan(BlockPos rigPos, List<PacketVeinSurveySync.ScanCell> newCells,
                                                    int newProgress, boolean newScanCompleted) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.screen instanceof ScreenQuarryVein screen)
                || !screen.container.base.getBlockPos().equals(rigPos)) return;
        cells = List.copyOf(newCells == null ? List.of() : newCells);
        progress = newProgress;
        scanCompleted = newScanCompleted;
        screen.onScanSynced();
    }

    public static synchronized JournalCoverage journalCoverage() {
        var detected = new HashSet<String>();
        int chunks = 0;
        for (var cell : cells) {
            if (cell.scanned() && !cell.fieldId().isBlank()) {
                chunks++;
                detected.add(cell.fieldId());
            }
        }
        int saved = 0;
        for (var entry : entries) {
            if (detected.contains(entry.getId())) saved++;
        }
        return new JournalCoverage(chunks, detected.size(), saved, entries.size());
    }

    public record JournalCoverage(int resourceChunks, int detectedFields, int savedFields, int totalSaved) {}

    public static synchronized List<VeinSurveyEntry> entries() {
        return entries;
    }

    public static synchronized List<PacketVeinSurveySync.ScanCell> cells() {
        return cells;
    }

    public static synchronized int progress() {
        return progress;
    }

    public static synchronized boolean scanCompleted() {
        return scanCompleted;
    }
}
