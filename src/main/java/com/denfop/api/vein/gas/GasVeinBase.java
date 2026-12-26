package com.denfop.api.vein.gas;

import com.denfop.network.packet.CustomPacketBuffer;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;

import java.util.Objects;

public class GasVeinBase implements GasVein {

    private final ChunkPos chunk;
    boolean find;
    private TypeGas type;
    private int col;
    private int maxcol;

    public GasVeinBase(TypeGas type, ChunkPos chunk) {
        this.type = type;
        this.chunk = chunk;
        this.col = 0;
        this.maxcol = 0;
    }

    public GasVeinBase(CompoundTag tagCompound) {

        this.type = TypeGas.values()[tagCompound.getByteOr("type", (byte) 0)];
        this.chunk = new ChunkPos(tagCompound.getShortOr("x", (short) 0), tagCompound.getShortOr("z", (short) 0));
        this.col = tagCompound.getIntOr("col", 0);
        this.maxcol = tagCompound.getIntOr("maxcol", 0);
        this.find = tagCompound.getBooleanOr("find", false);
        if (!this.find) {
            if (this.col != this.maxcol) {
                this.find = true;
            }
        }
    }


    public GasVeinBase(CustomPacketBuffer is) {
        this.find = is.readBoolean();
        this.chunk = new ChunkPos(is.readShort(), is.readShort());
        this.type = TypeGas.values()[is.readByte()];
        this.col = is.readInt();
        this.maxcol = is.readInt();
        if (!this.find) {
            if (this.col != this.maxcol) {
                this.find = true;
            }
        }
    }

    public CustomPacketBuffer writePacket(RegistryAccess provider) {
        CustomPacketBuffer customPacketBuffer = new CustomPacketBuffer(32, provider);
        customPacketBuffer.writeBoolean(find);
        customPacketBuffer.writeShort(chunk.x());
        customPacketBuffer.writeShort(chunk.z());
        customPacketBuffer.writeByte(this.type.ordinal());
        customPacketBuffer.writeInt(col);
        customPacketBuffer.writeInt(maxcol);
        return customPacketBuffer;
    }

    @Override
    public TypeGas getType() {
        return this.type;
    }

    @Override
    public void setType(final TypeGas type) {
        this.type = type;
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
    public void setCol(final int col) {
        this.col = col;
    }

    @Override
    public int getMaxCol() {
        return this.maxcol;
    }

    @Override
    public void setMaxCol(int maxcol) {
        this.maxcol = maxcol;
    }

    @Override
    public void removeCol(int col) {
        assert this.col - col >= 0;
        this.col -= col;

    }

    public boolean isFind() {
        return find;
    }

    @Override
    public void setFind(final boolean find) {
        this.find = find;
    }

    @Override
    public CompoundTag writeTag() {
        CompoundTag tagCompound = new CompoundTag();
        tagCompound.putBoolean("find", find);
        tagCompound.putShort("x", (short) chunk.x());
        tagCompound.putShort("z", (short) chunk.z());
        tagCompound.putByte("type", (byte) type.ordinal());
        tagCompound.putInt("col", this.col);
        tagCompound.putInt("maxcol", this.maxcol);

        return tagCompound;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        GasVeinBase vein = (GasVeinBase) o;
        return vein.chunk.equals(this.chunk);

    }

    @Override
    public int hashCode() {
        return Objects.hash(chunk, find, type, col, maxcol);
    }


}
