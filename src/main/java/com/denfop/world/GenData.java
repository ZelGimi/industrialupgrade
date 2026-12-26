package com.denfop.world;


import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;

public class GenData {

    private final int y;
    private final int x;
    private final int z;

    private final TypeGas typeGas;

    public GenData(int y, int x, int z, TypeGas typeGas) {

        this.y = y;
        this.x = x;
        this.z = z;

        this.typeGas = typeGas;
    }

    public GenData(CompoundTag nbtTagCompound) {
        this(nbtTagCompound, null);
    }

    public GenData(CompoundTag nbt, ChunkPos chunk) {
        int storedX = nbt.getIntOr("x", 0);
        int storedZ = nbt.getIntOr("z", 0);
        this.y = nbt.getShortOr("y", (short) 0);
        this.x = chunk == null ? storedX : restoreLegacyCoordinate(storedX, chunk.x());
        this.z = chunk == null ? storedZ : restoreLegacyCoordinate(storedZ, chunk.z());
        this.typeGas = TypeGas.values()[nbt.getByteOr("type", (byte) 0)];
    }

    private static int restoreLegacyCoordinate(int stored, int chunk) {


        int expected = (chunk << 4) | (stored & 15);
        return stored == (short) expected ? expected : stored;
    }

    public CompoundTag writeNBT() {
        CompoundTag nbtTagCompound = new CompoundTag();
        nbtTagCompound.putShort("y", (short) y);
        nbtTagCompound.putInt("x", x);
        nbtTagCompound.putInt("z", z);
        nbtTagCompound.putByte("type", (byte) typeGas.ordinal());
        return nbtTagCompound;
    }

    public TypeGas getTypeGas() {
        return typeGas;
    }

    public int getY() {
        return y;
    }

    public int getX() {
        return x;
    }

    public int getZ() {
        return z;
    }

}
