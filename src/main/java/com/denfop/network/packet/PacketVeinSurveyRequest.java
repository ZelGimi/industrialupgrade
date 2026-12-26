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
import java.util.Map;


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
        if (player == null || !player.level().isClientSide()) {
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
        if (cellIndex < 0 || cellIndex >= 25 || fieldId == null || fieldId.isBlank()) return;
        String selection = cellIndex + "|" + fieldId;
        if (selection.length() <= 256) new PacketVeinSurveyRequest(player, RECORD_SCAN, rigPos, selection);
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
            PacketVeinSurveySync.sendMaskSeed(player, player.level().getSeed());
            return;
        }

        if (!(player.containerMenu instanceof ContainerMenuQuarryVein menu)
                || menu.base == null
                || !menu.base.getBlockPos().equals(requestedRigPos)
                || menu.base.isRemoved()
                || !Level.OVERWORLD.equals(player.level().dimension())
                || !menu.stillValid(player)
                || menu.base.getLevel() != player.level()
                || !player.level().hasChunkAt(requestedRigPos)
                || !player.isWithinBlockInteractionRange(requestedRigPos, 4.0)) {
            return;
        }

        BlockEntityQuarryVein rig = menu.base;
        if (action == REQUEST_LIVE_SCAN) {
            PacketVeinSurveySync.sendLiveScan(player, requestedRigPos, buildScanCells(player.level(), rig),
                    rig.progress, rig.isAreaScanCompleted());
            return;
        }
        WorldSavedDataIU data = WorldSavedDataIU.getActive();

        switch (action) {
            case REQUEST_JOURNAL -> {

            }
            case RECORD_SCAN -> {
                int separator = entryId.indexOf('|');
                if (separator > 0 && separator < entryId.length() - 1) {
                    int index = parseCellIndex(entryId.substring(0, separator));
                    if (index >= 0) {
                        rig.recordSelectedFieldForPlayer(player.getUUID(), index, entryId.substring(separator + 1));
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

        PacketVeinSurveySync.sendJournal(player, requestedRigPos, buildEntries(player, data),
                buildScanCells(player.level(), rig), rig.progress, rig.isAreaScanCompleted());
    }

    static int parseCellIndex(String value) {
        if (value.isEmpty() || value.length() > 2) {
            return -1;
        }
        int index = 0;
        for (int i = 0; i < value.length(); i++) {
            int digit = value.charAt(i) - '0';
            if (digit < 0 || digit > 9) {
                return -1;
            }
            index = index * 10 + digit;
        }
        return index < 25 ? index : -1;
    }

    private static List<VeinSurveyEntry> buildEntries(ServerPlayer player,
                                                       WorldSavedDataIU data) {
        if (data == null) {
            return List.of();
        }
        return data.getSurveyEntries(player.getUUID(), player.level());
    }

    private static List<PacketVeinSurveySync.ScanCell> buildScanCells(Level level, BlockEntityQuarryVein rig) {
        List<PacketVeinSurveySync.ScanCell> result = new ArrayList<>(25);
        ChunkPos center = ChunkPos.containing(rig.getBlockPos());
        Map<ChunkPos, VeinSurveyEntry> snapshots = rig.isAreaScanCompleted()
                ? VeinSurveyEntry.snapshotArea(level, center) : Map.of();
        for (int dz = -2; dz <= 2; dz++) {
            for (int dx = -2; dx <= 2; dx++) {
                ChunkPos chunk = new ChunkPos(center.x() + dx, center.z() + dz);
                VeinBase vein = VeinSystem.system == null ? VeinSystem.EMPTY : VeinSystem.system.getVein(chunk);
                boolean scanned = rig.isAreaScanCompleted() && Level.OVERWORLD.equals(level.dimension())
                        && VeinSystem.system != null && vein != VeinSystem.system.getEMPTY();
                VeinSurveyEntry identity = snapshots.get(chunk);
                String fieldId = identity == null ? "" : identity.getId();
                result.add(new PacketVeinSurveySync.ScanCell(chunk.x(), chunk.z(),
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
