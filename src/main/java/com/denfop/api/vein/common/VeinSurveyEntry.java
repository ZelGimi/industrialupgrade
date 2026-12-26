package com.denfop.api.vein.common;

import com.denfop.network.packet.CustomPacketBuffer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class VeinSurveyEntry {
    private final String id;
    private final int fieldKey;
    private final int anchorChunkX;
    private final int anchorChunkZ;
    private int typeId;
    private int meta;
    private boolean oldMineral;
    private int sizeId;
    private int chunkCount;
    private long remaining;
    private long capacity;
    private int extractionRate;
    private boolean pinned;
    private String label;
    private long discoveredAt;

    public VeinSurveyEntry(String id, int fieldKey, int anchorChunkX, int anchorChunkZ,
            int typeId, int meta, boolean oldMineral, int sizeId,
            int chunkCount, long remaining, long capacity, int extractionRate,
            boolean pinned, String label, long discoveredAt) {
        this.anchorChunkX = anchorChunkX;
        this.anchorChunkZ = anchorChunkZ;
        this.fieldKey = fieldKey;
        this.typeId = clamp(typeId, 0, Type.values().length - 1);
        this.meta = Math.max(0, meta);
        this.oldMineral = oldMineral;

        this.id = coordinateId(anchorChunkX, anchorChunkZ) + ":" + fieldKey + ":"
                + this.typeId + ":" + this.meta + ":" + (getType() == Type.VEIN && oldMineral ? 1 : 0);
        this.sizeId = VeinSize.byId(sizeId).getId();
        this.chunkCount = Math.max(0, chunkCount);
        this.capacity = Math.max(0L, capacity);
        this.remaining = Math.max(0L, Math.min(this.capacity, remaining));
        this.extractionRate = Math.max(-1, extractionRate);
        this.pinned = pinned;
        this.label = label == null ? "" : label.substring(0, Math.min(128, label.length()));
        this.discoveredAt = Math.max(0L, discoveredAt);
    }

    public static VeinSurveyEntry fromField(VeinBase root, List<VeinBase> members,
            VeinSurveyEntry previous, long discoveredAt) {
        if (root == null || root.getType() == Type.EMPTY || root.getMaxCol() <= 0)
            return previous;
        List<VeinBase> valid = new ArrayList<>();
        java.util.Set<ChunkPos> unique = new java.util.HashSet<>();
        if (members != null)
            for (VeinBase member : members) {
                if (!sameResourceMember(root, member) || member.getMaxCol() <= 0 || !unique.add(member.getChunk()))
                    continue;
                valid.add(member);
            }
        if (unique.add(root.getChunk()))
            valid.add(root);

        valid.sort(Comparator.comparingInt((VeinBase v) -> v.getChunk().x)
                .thenComparingInt(v -> v.getChunk().z));
        ChunkPos anchor = valid.get(0).getChunk();
        int fieldKey = root.getFieldKey();
        String id = coordinateId(anchor.x, anchor.z);

        long remaining = 0L;
        long capacity = 0L;
        int largestSizeId = VeinSize.SMALL.getId();
        VeinBase nextActive = null;
        for (VeinBase member : valid) {
            remaining += Math.max(0, Math.min(member.getMaxCol(), member.getCol()));
            capacity += Math.max(0, member.getMaxCol());
            largestSizeId = Math.max(largestSizeId, member.getSize().getId());
            if (member.getCol() > 0 && (nextActive == null
                    || member.getSize().getId() < nextActive.getSize().getId()
                    || (member.getSize() == nextActive.getSize()
                    && distanceSquared(member.getChunk(), root.getChunk())
                    < distanceSquared(nextActive.getChunk(), root.getChunk())))) {
                nextActive = member;
            }
        }

        int rate = -1;
        if (root.getType() == Type.OIL || root.getType() == Type.GAS) {
            rate = nextActive == null ? 0 : nextActive.getSize().getMaxExtractionPerTick();
        }

        return new VeinSurveyEntry(id, fieldKey, anchor.x, anchor.z, root.getType().ordinal(),
                root.getMeta(), root.isOldMineral(), largestSizeId, valid.size(), remaining,
                capacity, rate, previous != null && previous.pinned,
                previous == null ? "" : previous.label,
                previous == null ? discoveredAt : previous.discoveredAt);
    }

    public VeinSurveyEntry withSavedAnchor(VeinSurveyEntry saved) {
        if (!matchesResource(saved))
            return saved;
        return new VeinSurveyEntry(saved.id, fieldKey, saved.anchorChunkX, saved.anchorChunkZ,
                typeId, meta, oldMineral, sizeId, chunkCount, remaining, capacity, extractionRate,
                saved.pinned, saved.label, saved.discoveredAt);
    }

    public static java.util.Map<ChunkPos, VeinSurveyEntry> snapshotArea(Level level, ChunkPos center) {
        java.util.Map<ChunkPos, VeinSurveyEntry> result = new java.util.LinkedHashMap<>();
        if (level == null || !Level.OVERWORLD.equals(level.dimension()) || VeinSystem.system == null)
            return result;
        for (int dz = -2; dz <= 2; dz++) {
            for (int dx = -2; dx <= 2; dx++) {
                ChunkPos pos = new ChunkPos(center.x + dx, center.z + dz);
                if (result.containsKey(pos))
                    continue;
                snapshotField(level, VeinSystem.system.getVein(pos), result);
            }
        }
        return result;
    }

    public static void snapshotField(Level level, VeinBase root,
            java.util.Map<ChunkPos, VeinSurveyEntry> result) {
        if (level == null || !Level.OVERWORLD.equals(level.dimension()) || VeinSystem.system == null
                || root == null || root.getType() == Type.EMPTY || root.getMaxCol() <= 0
                || result.containsKey(root.getChunk()))
            return;
        List<VeinBase> members = VeinSystem.system.getSurveyMembers(level, root.getChunk());
        VeinSurveyEntry entry = fromField(root, members, null, level.getGameTime());
        if (entry == null)
            return;
        for (VeinBase member : members) {
            if (sameResourceMember(root, member) && member.getMaxCol() > 0) {
                result.putIfAbsent(member.getChunk(), entry);
            }
        }
        result.putIfAbsent(root.getChunk(), entry);
    }

    public boolean matchesResource(VeinBase root) {
        return root != null && fieldKey == root.getFieldKey() && getType() == root.getType()
                && meta == root.getMeta() && (getType() != Type.VEIN || oldMineral == root.isOldMineral());
    }

    public boolean matchesResource(VeinSurveyEntry other) {
        return other != null && fieldKey == other.fieldKey && typeId == other.typeId
                && meta == other.meta && (getType() != Type.VEIN || oldMineral == other.oldMineral);
    }

    public static boolean sameResourceMember(VeinBase root, VeinBase member) {
        return root != null && member != null && root.getType() == member.getType()
                && root.getMeta() == member.getMeta()
                && (root.getType() != Type.VEIN || root.isOldMineral() == member.isOldMineral())
                && root.getFieldKey() == member.getFieldKey()

                && (root.getFieldKey() >= 0 || root.getChunk().equals(member.getChunk()));
    }

    public void mergeDiscovery(VeinSurveyEntry other) {
        if (other == null)
            return;
        pinned |= other.pinned;
        if (label.isBlank() || (!other.label.isBlank() && other.discoveredAt < discoveredAt)) {
            label = other.label;
        }
        discoveredAt = Math.min(discoveredAt, other.discoveredAt);
    }

    public boolean matchesMember(VeinBase root, List<VeinBase> members) {
        if (root == null || fieldKey != root.getFieldKey() || getType() != root.getType()
                || meta != root.getMeta() || (getType() == Type.VEIN && oldMineral != root.isOldMineral()))
            return false;
        if (root.getChunk().x == anchorChunkX && root.getChunk().z == anchorChunkZ)
            return true;
        if (members != null)
            for (VeinBase member : members) {
                if (sameResourceMember(root, member) && member.getChunk().x == anchorChunkX
                        && member.getChunk().z == anchorChunkZ)
                    return true;
            }
        return false;
    }

    private static long distanceSquared(ChunkPos a, ChunkPos b) {
        long dx = (long) a.x - b.x;
        long dz = (long) a.z - b.z;
        return dx * dx + dz * dz;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putInt("field", fieldKey);
        tag.putInt("anchorX", anchorChunkX);
        tag.putInt("anchorZ", anchorChunkZ);
        tag.putInt("type", typeId);
        tag.putInt("meta", meta);
        tag.putBoolean("oldMineral", oldMineral);
        tag.putInt("size", sizeId);
        tag.putInt("chunks", chunkCount);
        tag.putLong("remaining", remaining);
        tag.putLong("capacity", capacity);
        tag.putInt("rate", extractionRate);
        tag.putBoolean("pinned", pinned);
        tag.putString("label", label);
        tag.putLong("discoveredAt", discoveredAt);
        return tag;
    }

    public static VeinSurveyEntry load(CompoundTag tag) {
        return new VeinSurveyEntry(tag.getString("id"), tag.contains("field") ? tag.getInt("field") : -1,
                tag.getInt("anchorX"), tag.getInt("anchorZ"), tag.getInt("type"),
                tag.getInt("meta"), tag.getBoolean("oldMineral"), tag.getInt("size"),
                tag.getInt("chunks"), tag.getLong("remaining"), tag.getLong("capacity"),
                tag.contains("rate") ? tag.getInt("rate") : -1,
                tag.getBoolean("pinned"), tag.getString("label"), tag.getLong("discoveredAt"));
    }

    public void writeNetwork(FriendlyByteBuf buffer) {
        buffer.writeUtf(id, 256);
        buffer.writeVarInt(fieldKey);
        buffer.writeInt(anchorChunkX);
        buffer.writeInt(anchorChunkZ);
        buffer.writeVarInt(typeId);
        buffer.writeVarInt(meta);
        buffer.writeBoolean(oldMineral);
        buffer.writeVarInt(sizeId);
        buffer.writeVarInt(chunkCount);
        buffer.writeVarLong(remaining);
        buffer.writeVarLong(capacity);
        buffer.writeVarInt(extractionRate + 1);
        buffer.writeBoolean(pinned);
        buffer.writeUtf(label, 128);
        buffer.writeVarLong(discoveredAt);
    }

    public static VeinSurveyEntry readNetwork(FriendlyByteBuf buffer) {
        String id = buffer.readUtf(256);
        int field = buffer.readVarInt();
        int x = buffer.readInt();
        int z = buffer.readInt();
        int type = buffer.readVarInt();
        int meta = buffer.readVarInt();
        boolean old = buffer.readBoolean();
        int size = buffer.readVarInt();
        int chunks = buffer.readVarInt();
        long remaining = buffer.readVarLong();
        long capacity = buffer.readVarLong();
        int rate = buffer.readVarInt() - 1;
        boolean pinned = buffer.readBoolean();
        String label = buffer.readUtf(128);
        long discoveredAt = buffer.readVarLong();
        return new VeinSurveyEntry(id, field, x, z, type, meta, old, size, chunks,
                remaining, capacity, rate, pinned, label, discoveredAt);
    }

    public void setPinned(boolean pinned) {
        this.pinned = pinned;
    }

    public void setLabel(String label) {
        this.label = label == null ? "" : label.substring(0, Math.min(128, label.length()));
    }

    public String getId() {
        return id;
    }

    public int getFieldKey() {
        return fieldKey;
    }

    public int getAnchorChunkX() {
        return anchorChunkX;
    }

    public int getAnchorChunkZ() {
        return anchorChunkZ;
    }

    public int getBlockX() {
        return anchorChunkX * 16 + 8;
    }

    public int getBlockZ() {
        return anchorChunkZ * 16 + 8;
    }

    public int getTypeId() {
        return typeId;
    }

    public Type getType() {
        return Type.getID(typeId);
    }

    public int getMeta() {
        return meta;
    }

    public boolean isOldMineral() {
        return oldMineral;
    }

    public int getSizeId() {
        return sizeId;
    }

    public VeinSize getSize() {
        return VeinSize.byId(sizeId);
    }

    public int getChunkCount() {
        return chunkCount;
    }

    public long getRemaining() {
        return remaining;
    }

    public long getCapacity() {
        return capacity;
    }

    public int getExtractionRate() {
        return extractionRate;
    }

    public boolean isPinned() {
        return pinned;
    }

    public String getLabel() {
        return label;
    }

    public long getDiscoveredAt() {
        return discoveredAt;
    }

    public static String coordinateId(int anchorChunkX, int anchorChunkZ) {
        return "field:" + anchorChunkX + ":" + anchorChunkZ;
    }

    public boolean hasSameCoordinates(VeinSurveyEntry other) {
        return other != null
                && anchorChunkX == other.anchorChunkX
                && anchorChunkZ == other.anchorChunkZ;
    }

    public boolean hasSameStats(VeinSurveyEntry other) {
        return other != null && hasSameCoordinates(other) && fieldKey == other.fieldKey
                && typeId == other.typeId && meta == other.meta
                && oldMineral == other.oldMineral && sizeId == other.sizeId
                && chunkCount == other.chunkCount && remaining == other.remaining
                && capacity == other.capacity && extractionRate == other.extractionRate;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
