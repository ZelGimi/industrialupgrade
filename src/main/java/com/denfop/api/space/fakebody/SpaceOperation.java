package com.denfop.api.space.fakebody;

import com.denfop.api.space.IBody;
import net.minecraft.nbt.CompoundTag;

public class SpaceOperation {


    private EnumOperation operation;
    private boolean auto;

    public SpaceOperation(EnumOperation operation) {
        this.operation = operation;
        this.auto = false;
    }

    public SpaceOperation(EnumOperation operation, boolean auto) {
        this.operation = operation;
        this.auto = auto;
    }

    public SpaceOperation(CompoundTag tag) {
        this.operation = EnumOperation.getID(tag.getByteOr("id", (byte) 0));
        this.auto = tag.getBooleanOr("auto", false);
    }

    public boolean getAuto() {
        return this.auto;
    }

    public void setAuto(boolean set) {
        this.auto = set;
    }

    public CompoundTag writeTag(CompoundTag nbt) {
        nbt.putByte("id", (byte) this.operation.ordinal());
        nbt.putBoolean("auto", this.auto);
        return nbt;
    }

    public EnumOperation getOperation() {
        return this.operation;
    }

    public void setOperation(EnumOperation operation) {
        this.operation = operation;
    }


}
