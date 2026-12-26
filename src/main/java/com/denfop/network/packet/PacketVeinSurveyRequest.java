package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.api.vein.common.Type;
import com.denfop.api.vein.common.VeinBase;
import com.denfop.api.vein.common.VeinSurveyEntry;
import com.denfop.api.vein.common.VeinSystem;
import com.denfop.blockentity.base.BlockEntityQuarryVein;
import com.denfop.containermenu.ContainerMenuQuarryVein;
import com.denfop.events.WorldSavedDataIU;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

public final class PacketVeinSurveyRequest implements IPacket {
    public static final byte PACKET_ID = (byte) -120;

    private static final int REQUEST_JOURNAL = 0;
    private static final int RECORD_SCAN = 1;
    private static final int TOGGLE_PIN = 2;
    private static final int REQUEST_MASK_SEED = 3;
    private static final int REQUEST_LIVE_SCAN = 4;

    private CustomPacketBuffer buffer;

    public PacketVeinSurveyRequest() {
    }

    private PacketVeinSurveyRequest(Player player, int action, BlockPos rigPos, String entryId) {
        if (player == null || !player.level().isClientSide) {
            return;
        }
        CustomPacketBuffer out = new CustomPacketBuffer(player.registryAccess());
        out.writeByte(getId());
        out.writeByte(action);
        out.writeBlockPos(rigPos == null ? BlockPos.ZERO : rigPos);
        out.writeUtf(entryId == null ? "" : entryId, 256);
        this.buffer = out;
        IUCore.network.getClient().sendPacket(this, null, out);
    }

    public static void requestJournal(Player player, BlockPos rigPos) {
        new PacketVeinSurveyRequest(player, REQUEST_JOURNAL, rigPos, "");
    }

    public static void recordSelectedField(Player player, BlockPos rigPos, int cellIndex, String fieldId) {
        if (cellIndex < 0 || cellIndex >= 25 || fieldId == null || fieldId.isBlank())
            return;
        String selection = cellIndex + "|" + fieldId;
        if (selection.length() <= 256)
            new PacketVeinSurveyRequest(player, RECORD_SCAN, rigPos, selection);
    }

    public static void togglePin(Player player, BlockPos rigPos, String entryId) {
        if (entryId != null && !entryId.isBlank()) {
            new PacketVeinSurveyRequest(player, TOGGLE_PIN, rigPos, entryId);
        }
    }

    public static void requestMaskSeed(Player player) {
        new PacketVeinSurveyRequest(player, REQUEST_MASK_SEED, BlockPos.ZERO, "");
    }

    public static void requestLiveScan(Player player, BlockPos rigPos) {
        new PacketVeinSurveyRequest(player, REQUEST_LIVE_SCAN, rigPos, "");
    }

    @Override
    public CustomPacketBuffer getPacketBuffer() {
        return buffer;
    }

    @Override
    public void setPacketBuffer(CustomPacketBuffer customPacketBuffer) {
        this.buffer = customPacketBuffer;
    }

    @Override
    public byte getId() {
        return PACKET_ID;
    }

    @Override
    public void readPacket(CustomPacketBuffer in, Player entityPlayer) {
        if (!(entityPlayer instanceof ServerPlayer player)) {
            return;
        }

        int action = in.readUnsignedByte();
        BlockPos requestedRigPos = in.readBlockPos();
        String entryId = in.readUtf(256);

        if (action == REQUEST_MASK_SEED) {
            PacketVeinSurveySync.sendMaskSeed(player, player.serverLevel().getSeed());
            return;
        }

        if (!(player.containerMenu instanceof ContainerMenuQuarryVein menu)
                || menu.base == null
                || !menu.base.getBlockPos().equals(requestedRigPos)
                || !Level.OVERWORLD.equals(player.level().dimension())
                || menu.base.isRemoved() || !menu.stillValid(player)) {
            return;
        }

        BlockEntityQuarryVein rig = menu.base;
        if (action == REQUEST_LIVE_SCAN) {
            PacketVeinSurveySync.sendLiveScan(player, requestedRigPos, buildScanCells(player.serverLevel(),
                    rig),
                    rig.progress, rig.isAreaScanCompleted());
            return;
        }
        WorldSavedDataIU data = WorldSavedDataIU.getActive();
        int countBefore = action == RECORD_SCAN && data != null ? data.getSurveyEntryCount(player.getUUID())
                : -1;

        boolean recorded = false;
        switch (action) {
            case REQUEST_JOURNAL -> {
            }
            case RECORD_SCAN -> {
                int separator = entryId.indexOf('|');
                if (separator > 0 && separator < entryId.length() - 1) {
                    try {
                        int cellIndex = Integer.parseInt(entryId.substring(0, separator));
                        recorded = rig.recordSelectedFieldForPlayer(player.getUUID(), cellIndex, entryId.substring(separator
                                + 1));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            case TOGGLE_PIN -> {
                if (data != null && !entryId.isBlank() && entryId.length() <= 256) {
                    data.toggleSurveyPin(player.getUUID(), entryId);
                }
            }
            default -> {
                return;
            }
        }

        List<VeinSurveyEntry> entries = buildEntries(player, rig, data);
        List<PacketVeinSurveySync.ScanCell> cells = buildScanCells(player.serverLevel(), rig);
        if (action == RECORD_SCAN) {
            IUCore.LOGGER.info("[IU vein journal] rig={} selected={} accepted={} before={} after={} delta={}",
                    requestedRigPos, entryId, recorded, countBefore, entries.size(),
                    countBefore < 0 ? 0 : entries.size() - countBefore);
        }
        PacketVeinSurveySync.sendJournal(player, requestedRigPos, entries, cells,
                rig.progress, rig.isAreaScanCompleted());
    }

    private static List<VeinSurveyEntry> buildEntries(ServerPlayer player, BlockEntityQuarryVein rig,
            WorldSavedDataIU data) {
        if (data == null) {
            return List.of();
        }
        return data.getSurveyEntries(player.getUUID(), player.serverLevel());
    }

    private static List<PacketVeinSurveySync.ScanCell> buildScanCells(Level level, BlockEntityQuarryVein rig) {
        List<PacketVeinSurveySync.ScanCell> result = new ArrayList<>(25);
        ChunkPos center = new ChunkPos(rig.getBlockPos());
        java.util.Map<ChunkPos, VeinSurveyEntry> snapshots = rig.isAreaScanCompleted()
                ? VeinSurveyEntry.snapshotArea(level, center) : java.util.Map.of();
        for (int dz = -2; dz <= 2; dz++) {
            for (int dx = -2; dx <= 2; dx++) {
                ChunkPos chunk = new ChunkPos(center.x + dx, center.z + dz);
                VeinBase vein = VeinSystem.system == null
                        ? VeinSystem.EMPTY : VeinSystem.system.getVein(chunk);
                boolean scanned = rig.isAreaScanCompleted() && Level.OVERWORLD.equals(level.dimension())
                        && VeinSystem.system != null && vein != VeinSystem.system.getEMPTY();
                VeinSurveyEntry identity = scanned ? snapshots.get(chunk) : null;
                String fieldId = identity == null ? "" : identity.getId();
                result.add(new PacketVeinSurveySync.ScanCell(chunk.x, chunk.z,
                        scanned ? vein.getType().ordinal() : com.denfop.api.vein.common.Type.EMPTY.ordinal(),
                        scanned ? vein.getMeta() : 0,
                        scanned && vein.isOldMineral(),
                        scanned ? vein.getSize().getId() : 0,
                        scanned ? vein.getCol() : 0,
                        scanned ? vein.getMaxCol() : 0,
                        scanned ? vein.getFieldKey() : -1,
                        fieldId, scanned,
                        identity == null ? 0L : identity.getRemaining(),
                        identity == null ? 0L : identity.getCapacity(),
                        identity == null ? 0 : identity.getSizeId(),
                        identity == null ? -1 : identity.getExtractionRate()));
            }
        }
        return result;
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.CLIENT;
    }
}
