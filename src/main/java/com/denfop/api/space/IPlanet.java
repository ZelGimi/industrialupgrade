package com.denfop.api.space;


import net.minecraft.resources.Identifier;

import java.util.List;

public interface IPlanet extends IBody {

    Identifier getResource();


    EnumLevels getLevels();

    List<ISatellite> getSatelliteList();

    IStar getStar();

    int getTemperature();

    boolean getPressure();

    double getDistanceFromStar();

    EnumType getType();

    boolean hasOxygen();

    boolean canHaveColonies();

    EnumRing getRing();

}
