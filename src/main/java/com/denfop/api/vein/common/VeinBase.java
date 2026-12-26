package com.denfop.api.vein.common;

import com.denfop.network.packet.CustomPacketBuffer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;

import java.util.Objects;

public class VeinBase implements Vein {


    public static final int CURRENT_GENERATION_VERSION = 2;

    private final ChunkPos chunk;
    boolean find;
    private boolean oldMineral;
    private Type type;
    private int meta;
    private int col;
    private int maxcol;
    private VeinSize size;
    private int fieldKey;
    private int generationVersion;
    private transient Runnable changeListener = () -> { };

    void setChangeListener(Runnable listener) {
        this.changeListener = listener == null ? () -> { } : listener;
    }

    private void notifyChanged() {
        changeListener.run();
    }

    public VeinBase(Type type, int meta, ChunkPos chunk) {
        this(type, meta, chunk, VeinSize.MEDIUM, -1);
    }

    public VeinBase(Type type, int meta, ChunkPos chunk, VeinSize size, int fieldKey) {
        this.type = type == null ? Type.EMPTY : type;
        this.meta = Math.max(0, meta);
        this.chunk = chunk;
        this.col = 0;
        this.maxcol = 0;
        this.oldMineral = false;
        this.find = false;
        this.size = size == null ? VeinSize.MEDIUM : size;
        this.fieldKey = fieldKey;
        this.generationVersion = CURRENT_GENERATION_VERSION;
    }

    public VeinBase(CompoundTag tagCompound) {
        int data = tagCompound.getIntOr("data", 0);
        int z = data & 2047;
        data = data >> 11;
        int x = data & 2047;
        data = data >> 11;
        int sign = data & 1;
        if (sign == 0) {
            z *= -1;
        }
        data = data >> 1;
        int sign1 = data & 1;
        if (sign1 == 0) {
            x *= -1;
        }
        data = data >> 1;
        int find = data & 1;
        data = data >> 1;
        int type = data & 3;
        data = data >> 2;
        this.meta = data & 15;
        this.type = Type.getID(type);
        if (tagCompound.contains("chunkX")) {
            x = tagCompound.getIntOr("chunkX", 0);
        }
        if (tagCompound.contains("chunkZ")) {
            z = tagCompound.getIntOr("chunkZ", 0);
        }
        this.chunk = new ChunkPos(x, z);
        this.col = Math.max(0, tagCompound.getIntOr("col", 0));
        this.maxcol = Math.max(0, tagCompound.getIntOr("maxcol", 0));
        this.find = find == 1;
        if (!this.find && this.col != this.maxcol) {
            this.find = true;
        }
        int data1 = tagCompound.getIntOr("data1", 0);
        this.oldMineral = data1 == 0;
        this.size = tagCompound.contains("size")
                ? VeinSize.byId(tagCompound.getIntOr("size", 0))
                : VeinSize.inferLegacy(this.maxcol);
        this.fieldKey = tagCompound.contains("field") ? tagCompound.getIntOr("field", 0) : -1;
        this.generationVersion = tagCompound.contains("veinGenVersion")
                ? Math.max(0, tagCompound.getIntOr("veinGenVersion", 0))
                : 0;
    }

    public VeinBase(CustomPacketBuffer buffer) {
        int data = buffer.readInt();
        int z = data & 2047;
        data = data >> 11;
        int x = data & 2047;
        data = data >> 11;
        int sign = data & 1;
        if (sign == 0) {
            z *= -1;
        }
        data = data >> 1;
        int sign1 = data & 1;
        if (sign1 == 0) {
            x *= -1;
        }
        data = data >> 1;
        int find = data & 1;
        data = data >> 1;
        int type = data & 3;
        data = data >> 2;
        this.meta = data & 15;
        this.type = Type.getID(type);
        this.col = Math.max(0, buffer.readInt());
        this.maxcol = Math.max(0, buffer.readInt());
        this.find = find == 1;
        if (!this.find && this.col != this.maxcol) {
            this.find = true;
        }
        int data2 = buffer.readInt();
        this.oldMineral = data2 == 0;
        this.size = VeinSize.byId(buffer.readInt());
        this.fieldKey = buffer.readInt();
        x = buffer.readInt();
        z = buffer.readInt();
        this.chunk = new ChunkPos(x, z);
        this.generationVersion = CURRENT_GENERATION_VERSION;
    }

    @Override
    public CustomPacketBuffer writePacket(RegistryAccess registryAccess) {
        CustomPacketBuffer buffer = new CustomPacketBuffer(48, registryAccess);

        int packed = this.meta;
        packed = (packed << 2) + this.type.ordinal();
        packed = (packed << 1) + (this.find ? 1 : 0);
        boolean xPositive = chunk.x() >= 0;
        boolean zPositive = chunk.z() >= 0;
        packed = (packed << 1) + (xPositive ? 1 : 0);
        packed = (packed << 1) + (zPositive ? 1 : 0);
        int x = Math.min(Math.abs(chunk.x()), 2047);
        int z = Math.min(Math.abs(chunk.z()), 2047);
        packed = (packed << 11) + x;
        packed = (packed << 11) + z;

        buffer.writeInt(packed);
        buffer.writeInt(col);
        buffer.writeInt(maxcol);
        buffer.writeInt(this.oldMineral ? 0 : 1);
        buffer.writeInt(this.size.getId());
        buffer.writeInt(this.fieldKey);
        buffer.writeInt(chunk.x());
        buffer.writeInt(chunk.z());
        return buffer;
    }

    public void applyGeneratedData(VeinBase generated) {
        if (generated == null || !this.chunk.equals(generated.chunk)) {
            return;
        }
        setType(generated.getType());
        setMeta(generated.getMeta());
        setOldMineral(generated.isOldMineral());
        setSize(generated.getSize());
        setFieldKey(generated.getFieldKey());
        setMaxCol(generated.getMaxCol());
        setCol(generated.getCol());
        setGenerationVersion(CURRENT_GENERATION_VERSION);
    }

    public int getGenerationVersion() {
        return generationVersion;
    }

    public void setGenerationVersion(int generationVersion) {
        int updated = Math.max(0, generationVersion);
        if (this.generationVersion != updated) {
            this.generationVersion = updated;
            notifyChanged();
        }
    }

    @Override
    public int getMeta() {
        return this.meta;
    }

    @Override
    public void setMeta(int meta) {
        int updated = Math.max(0, meta);
        if (this.meta != updated) {
            this.meta = updated;
            notifyChanged();
        }
    }

    @Override
    public Type getType() {
        return this.type;
    }

    @Override
    public void setType(Type type) {
        Type updated = type == null ? Type.EMPTY : type;
        if (this.type != updated) {
            this.type = updated;
            notifyChanged();
        }
    }

    @Override
    public ChunkPos getChunk() {
        return this.chunk;
    }

    @Override
    public int getCol() {
        return this.col;
    }

    @Override
    public void setCol(int col) {
        int updated = Math.max(0, col);
        if (this.col != updated) {
            this.col = updated;
            notifyChanged();
        }
    }

    @Override
    public int getMaxCol() {
        return this.maxcol;
    }

    @Override
    public void setMaxCol(int maxcol) {
        int updated = Math.max(0, maxcol);
        if (this.maxcol != updated) {
            this.maxcol = updated;
            notifyChanged();
        }
    }

    @Override
    public void removeCol(int col) {
        int updated = Math.max(0, this.col - Math.max(0, col));
        if (this.col != updated) {
            this.col = updated;
            notifyChanged();
        }
    }

    public boolean isFind() {
        return find;
    }

    @Override
    public void setFind(boolean find) {
        if (this.find != find) {
            this.find = find;
            notifyChanged();
        }
    }

    @Override
    public boolean isOldMineral() {
        return oldMineral;
    }

    public void setOldMineral(boolean oldMineral) {
        if (this.oldMineral != oldMineral) {
            this.oldMineral = oldMineral;
            notifyChanged();
        }
    }

    @Override
    public VeinSize getSize() {
        return size;
    }

    @Override
    public void setSize(VeinSize size) {
        VeinSize updated = size == null ? VeinSize.MEDIUM : size;
        if (this.size != updated) {
            this.size = updated;
            notifyChanged();
        }
    }

    @Override
    public int getFieldKey() {
        return fieldKey;
    }

    @Override
    public void setFieldKey(int fieldKey) {
        if (this.fieldKey != fieldKey) {
            this.fieldKey = fieldKey;
            notifyChanged();
        }
    }

    @Override
    public boolean canMining() {
        return this.type == Type.EMPTY || (this.col == 0 && this.maxcol != 0);
    }

    @Override
    public CompoundTag writeTag() {
        CompoundTag tag = new CompoundTag();

        int packed = this.meta;
        packed = (packed << 2) + this.type.ordinal();
        packed = (packed << 1) + (this.find ? 1 : 0);
        boolean xPositive = chunk.x() >= 0;
        boolean zPositive = chunk.z() >= 0;
        packed = (packed << 1) + (xPositive ? 1 : 0);
        packed = (packed << 1) + (zPositive ? 1 : 0);
        int x = Math.min(Math.abs(chunk.x()), 2047);
        int z = Math.min(Math.abs(chunk.z()), 2047);
        packed = (packed << 11) + x;
        packed = (packed << 11) + z;

        tag.putInt("data", packed);
        tag.putInt("col", this.col);
        tag.putInt("maxcol", this.maxcol);
        tag.putInt("data1", this.oldMineral ? 0 : 1);
        tag.putInt("size", this.size.getId());
        tag.putInt("field", this.fieldKey);
        tag.putInt("chunkX", chunk.x());
        tag.putInt("chunkZ", chunk.z());
        tag.putInt("veinGenVersion", this.generationVersion);
        return tag;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        VeinBase vein = (VeinBase) o;
        return vein.chunk.equals(this.chunk);
    }

    @Override
    public int hashCode() {
        return Objects.hash(chunk);
    }

    @Override
    public boolean get() {
        return this.find;
    }
}
