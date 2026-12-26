package com.denfop.api.space.fakebody;

import com.denfop.api.space.IBody;
import com.denfop.api.space.SpaceNet;
import net.minecraft.nbt.CompoundTag;

import java.util.Objects;
import java.util.UUID;

public class Data implements IData {

    private final String body;
    private double percent;

    public Data(String body) {
        this.body = body;
    }

    public Data(CompoundTag nbtTagCompound) {
        this.body = nbtTagCompound.getStringOr("nameBody", "");
        this.percent = nbtTagCompound.getDoubleOr("percent", 0.0D);
    }

    public String getBody() {
        return body;
    }

    public CompoundTag writeNBT() {
        CompoundTag nbtTagCompound = new CompoundTag();
        nbtTagCompound.putDouble("percent", percent);
        nbtTagCompound.putString("nameBody", body);
        return nbtTagCompound;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Data data = (Data) o;
        return  Objects.equals(body, data.body);
    }


    @Override
    public double getPercent() {
        return this.percent;
    }

    @Override
    public void addInformation() {
        this.percent += 1;
        if (percent > 100)
            percent = 100;
    }

    @Override
    public void setInformation(final double information) {
        this.percent = information;
        if (percent > 100)
            percent = 100;
    }

    @Override
    public void addInformation(final double information) {
        this.percent += information;
        if (percent > 100)
            percent = 100;
    }


}
