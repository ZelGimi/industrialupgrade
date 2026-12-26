package com.denfop.network.packet;

import com.denfop.IUCore;
import com.denfop.api.vein.common.VeinSurveyEntry;
import com.denfop.network.DistExecutor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import java.util.ArrayList;
import java.util.List;

public final class PacketVeinSurveySync implements IPacket {
    public static final byte PACKET_ID = (byte) -119;
    private static final int JOURNAL_SNAPSHOT = 0;
    private static final int MASK_SEED = 1;
    private static final int LIVE_SCAN = 2;
    private static final int MAX_ENTRIES = 2048;
    private static final int MAX_CELLS = 25;

    private CustomPacketBuffer buffer;

    public PacketVeinSurveySync() {
    }

    private PacketVeinSurveySync(ServerPlayer player, int responseKind) {
        CustomPacketBuffer out = new CustomPacketBuffer(player.registryAccess());
        out.writeByte(getId());
        out.writeByte(responseKind);
        this.buffer = out;
    }

    public static void sendJournal(ServerPlayer player, BlockPos rigPos, List<VeinSurveyEntry> entries,
            List<ScanCell> cells, int progress, boolean scanCompleted) {
        PacketVeinSurveySync packet = new PacketVeinSurveySync(player, JOURNAL_SNAPSHOT);
        CustomPacketBuffer out = packet.buffer;
        out.writeBlockPos(rigPos);
        int entryCount = Math.min(MAX_ENTRIES, entries == null ? 0 : entries.size());
        out.writeVarInt(entryCount);
        for (int i = 0; i < entryCount; i++) {
            entries.get(i).writeNetwork(out);
        }
        writeCells(out, cells);
        out.writeVarInt(Math.max(0, Math.min(1200, progress)));
        out.writeBoolean(scanCompleted);
        IUCore.network.getServer().sendPacket(packet, out, player);
    }

    public static void sendLiveScan(ServerPlayer player, BlockPos rigPos, List<ScanCell> cells, int progress,
            boolean scanCompleted) {
        PacketVeinSurveySync packet = new PacketVeinSurveySync(player, LIVE_SCAN);
        CustomPacketBuffer out = packet.buffer;
        out.writeBlockPos(rigPos);
        writeCells(out, cells);
        out.writeVarInt(Math.max(0, Math.min(1200, progress)));
        out.writeBoolean(scanCompleted);
        IUCore.network.getServer().sendPacket(packet, out, player);
    }

    private static void writeCells(CustomPacketBuffer out, List<ScanCell> cells) {
        int cellCount = Math.min(MAX_CELLS, cells == null ? 0 : cells.size());
        out.writeVarInt(cellCount);
        for (int i = 0; i < cellCount; i++) {
            ScanCell cell = cells.get(i);
            out.writeInt(cell.chunkX());
            out.writeInt(cell.chunkZ());
            out.writeVarInt(cell.typeId());
            out.writeVarInt(cell.meta());
            out.writeBoolean(cell.oldMineral());
            out.writeVarInt(cell.sizeId());
            out.writeVarInt(Math.max(0, cell.current()));
            out.writeVarInt(Math.max(0, cell.capacity()));
            out.writeVarInt(cell.fieldKey());
            out.writeUtf(cell.fieldId(), 256);
            out.writeBoolean(cell.scanned());
            out.writeVarLong(cell.fieldCurrent());
            out.writeVarLong(cell.fieldCapacity());
            out.writeVarInt(cell.fieldSizeId());
            out.writeVarInt(cell.fieldRate() + 1);
        }
    }

    public static void sendMaskSeed(ServerPlayer player, long seed) {
        PacketVeinSurveySync packet = new PacketVeinSurveySync(player, MASK_SEED);
        packet.buffer.writeLong(seed);
        IUCore.network.getServer().sendPacket(packet, packet.buffer, player);
    }

    private static List<ScanCell> readCells(CustomPacketBuffer in) {
        int cellCount = Math.max(0, Math.min(MAX_CELLS, in.readVarInt()));
        List<ScanCell> cells = new ArrayList<>(cellCount);
        for (int i = 0; i < cellCount; i++) {
            cells.add(new ScanCell(in.readInt(), in.readInt(), in.readVarInt(), in.readVarInt(),
                    in.readBoolean(), in.readVarInt(), in.readVarInt(), in.readVarInt(),
                    in.readVarInt(), in.readUtf(256), in.readBoolean(),
                    in.readVarLong(), in.readVarLong(), in.readVarInt(), in.readVarInt() - 1));
        }
        return cells;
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
    public void readPacket(CustomPacketBuffer in, Player player) {
        int responseKind = in.readUnsignedByte();
        if (responseKind == MASK_SEED) {
            long seed = in.readLong();
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.denfop.client.vein.VeinMaskDebugClientEvents.acceptWorldSeed(seed));
            return;
        }
        if (responseKind != JOURNAL_SNAPSHOT && responseKind != LIVE_SCAN) {
            return;
        }

        BlockPos rigPos = in.readBlockPos();
        ArrayList<VeinSurveyEntry> entries = new ArrayList<>();
        if (responseKind == JOURNAL_SNAPSHOT) {
            int entryCount = Math.max(0, Math.min(MAX_ENTRIES, in.readVarInt()));
            entries.ensureCapacity(entryCount);
            for (int i = 0; i < entryCount; i++) {
                entries.add(VeinSurveyEntry.readNetwork(in));
            }
        }

        List<ScanCell> cells = readCells(in);
        int progress = Math.max(0, Math.min(1200, in.readVarInt()));
        boolean completed = in.readBoolean();
        if (responseKind == LIVE_SCAN) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.denfop.client.vein.VeinSurveyClientCache.acceptLiveScan(rigPos, cells,
                    progress, completed));
        } else {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> com.denfop.client.vein.VeinSurveyClientCache.accept(rigPos, entries, cells,
                    progress, completed));
        }
    }

    @Override
    public EnumTypePacket getPacketType() {
        return EnumTypePacket.SERVER;
    }

    public record ScanCell(int chunkX, int chunkZ, int typeId, int meta, boolean oldMineral,
            int sizeId, int current, int capacity, int fieldKey, String fieldId, boolean scanned,
            long fieldCurrent, long fieldCapacity, int fieldSizeId, int fieldRate) {
        public ScanCell {
            fieldId = fieldId == null ? "" : fieldId;
        }
    }
}
