package com.denfop.api.space;


import net.minecraft.resources.Identifier;

import java.util.List;

public interface IStar extends IBody {


    Identifier getResource();

    List<IPlanet> getPlanetList();

    List<IAsteroid> getAsteroidList();
}
