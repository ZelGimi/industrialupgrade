package com.denfop.api.space;


import net.minecraft.resources.Identifier;

import java.util.List;

public interface ISatellite extends IBody {

    Identifier getResource();

    List<IBaseResource> getResources();

    EnumLevels getLevels();

    IPlanet getPlanet();

    int getTemperature();

    boolean getPressure();

    double getDistanceFromPlanet();

    EnumType getType();

    boolean hasOxygen();

    boolean canHaveColonies();

}
