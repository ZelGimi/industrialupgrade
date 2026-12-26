package com.denfop.client.vein;

import com.denfop.api.vein.common.VeinSurveyEntry;
import com.denfop.network.packet.PacketVeinSurveySync;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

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

    public static synchronized int[] journalCoverage() {
        java.util.Set<String> fieldIds = new java.util.HashSet<>();
        int resourceChunks = 0;
        for (PacketVeinSurveySync.ScanCell cell : cells) {
            if (cell.scanned() && !cell.fieldId().isBlank()) {
                resourceChunks++;
                fieldIds.add(cell.fieldId());
            }
        }
        java.util.Set<String> savedIds = new java.util.HashSet<>();
        for (VeinSurveyEntry entry : entries)
            savedIds.add(entry.getId());
        int found = fieldIds.size();
        fieldIds.retainAll(savedIds);
        return new int[]{resourceChunks, found, fieldIds.size(), entries.size()};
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
        if (!(minecraft.screen instanceof com.denfop.screen.ScreenQuarryVein screen)
                || !screen.container.base.getBlockPos().equals(rigPos))
            return;
        entries = List.copyOf(newEntries == null ? List.of() : newEntries);
        cells = List.copyOf(newCells == null ? List.of() : newCells);
        progress = newProgress;
        scanCompleted = newScanCompleted;
        screen.onJournalSynced();
    }

    public static synchronized void acceptLiveScan(BlockPos rigPos, List<PacketVeinSurveySync.ScanCell> newCells,
                                                    int newProgress, boolean newScanCompleted) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.screen instanceof com.denfop.screen.ScreenQuarryVein screen)
                || !screen.container.base.getBlockPos().equals(rigPos))
            return;
        cells = List.copyOf(newCells == null ? List.of() : newCells);
        progress = newProgress;
        scanCompleted = newScanCompleted;
        screen.onScanSynced();
    }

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
