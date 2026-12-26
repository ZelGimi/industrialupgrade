package com.denfop.api.space.fakebody;

import com.denfop.api.space.IBaseResource;
import com.denfop.api.space.IBody;
import com.denfop.api.space.research.api.IResearchTable;
import com.denfop.api.space.research.api.IRocketLaunchPad;
import com.denfop.api.space.rovers.api.IRovers;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public interface IFakeSpaceSystemBase {
    Map<String, SpaceOperation> getSpaceTable(UUID player);

    Map<UUID, IRocketLaunchPad> getRocketPadMap();

    Map<UUID, IResearchTable> getResearchTableMap();

    Map<UUID, List<IFakeBody>> getBodyMap();

    List<FakeAsteroid> getFakeAsteroidList();

    Map<String, Double> getDataFromUUID(UUID uuid);

    Set<UUID> getResearchPlayers();

    void reload();
    List<FakePlanet> getFakePlanetList();

    void working();

    int[] getLimitTemperatureFromRovers(IRovers rover);

    List<FakeSatellite> getFakeSatelliteList();

    void addFakeSatellite(FakeSatellite satellite);

    void addFakePlanet(FakePlanet planet);

    void addFakeAsteroid(FakeAsteroid asteroid);

    IRovers getRoversFromPlanet(FakePlanet planet);

    IRovers getRoversFromSatellite(FakeSatellite planet);

    IRovers getRoversFromAsteroid(FakeAsteroid asteroid);

    List<IBaseResource> getBaseResource(FakePlanet planet, int percent);

    List<IBaseResource> getBaseResource(FakeSatellite planet, int percent);

    List<IBaseResource> getBaseResource(FakeAsteroid planet, int percent);

    void unload();

    void addDataBody(UUID name, Map<String, Double> map);

    void copyData(Map<String, Double> data, UUID uniqueID);
}
