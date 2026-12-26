package com.denfop.api.solar;


import net.minecraft.resources.Identifier;

public interface ISolarItem {

    EnumSolarType getType();

    double getGenerationValue(int damage);

    Identifier getResourceLocation(int meta);

}
