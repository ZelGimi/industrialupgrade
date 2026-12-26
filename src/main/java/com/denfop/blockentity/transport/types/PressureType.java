package com.denfop.blockentity.transport.types;

import com.denfop.Constants;
import com.denfop.blocks.ISubEnum;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

public enum PressureType implements ISubEnum, ICableItem {
    pressure(0, 0, 0.25F, 0.02D, 1000),

    ;

    public static final PressureType[] values = values();
    private static final Map<String, PressureType> nameMap = new HashMap<>();

    static {
        for (PressureType type : values) {
            nameMap.put(type.getName(), type);
        }
    }

    public final int maxInsulation;
    public final int minColoredInsulation;
    public final float thickness;
    public final double loss;
    public final double capacity;
    private final ResourceLocation texture;

    PressureType(int maxInsulation, int minColoredInsulation, float thickness, double loss, double capacity) {
        this.maxInsulation = maxInsulation;
        this.minColoredInsulation = minColoredInsulation;
        this.thickness = thickness;
        this.loss = loss;
        this.capacity = capacity;
        this.texture = ResourceLocation.tryBuild(
                Constants.MOD_ID,
                "block/wiring/pressurepipe/pressure_pipes"
        );
    }

    public static PressureType get(String name) {
        return nameMap.get(name);
    }

    public String getName() {
        return this.name() + "_pipes";
    }

    public int getId() {
        return this.ordinal();
    }

    @Override
    public float getThickness() {
        return thickness;
    }

    @Override
    public String getNameCable() {
        return this.name() + "_pipes";
    }

    @Override
    public String getMainPath() {
        return "pressure";
    }

    @Override
    public ResourceLocation getRecourse() {
        return texture;
    }
}
