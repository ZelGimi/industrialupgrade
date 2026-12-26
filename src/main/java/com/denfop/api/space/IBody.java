package com.denfop.api.space;


import net.minecraft.resources.Identifier;

import java.util.List;

public interface IBody {

    String getName();

    ISystem getSystem();

    Identifier getLocation();

    double getDistance();

    int getRotationAngle();

    double getRotationTimeX(double time);

    double getOrbitPeriod();

    double getRotationTimeZ(double time);

    double getSize();

    double getRotation(double time);

    int getTemperature();

    List<IBaseResource> getResources();
}
