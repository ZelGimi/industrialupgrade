package com.denfop.api.space.dimension;

import com.denfop.api.space.IAsteroid;
import com.denfop.api.space.IBody;
import com.denfop.api.space.IPlanet;
import com.denfop.api.space.ISatellite;
import com.denfop.api.space.SpaceNet;
import net.minecraft.resources.Identifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

public final class SpaceBodyCatalog {

    private static volatile List<SpaceBodyRef> cache;

    private SpaceBodyCatalog() {
    }

    public static List<SpaceBodyRef> allBodies() {
        List<SpaceBodyRef> local = cache;
        if (local != null) {
            return local;
        }
        synchronized (SpaceBodyCatalog.class) {
            if (cache != null) {
                return cache;
            }
            SpaceBootstrap.ensureSpaceCatalogInitialized();
            List<SpaceBodyRef> result = new ArrayList<>();
            for (IBody body : SpaceNet.instance.getBodyList()) {
                if (body instanceof IPlanet planet) {
                    result.add(new SpaceBodyRef(
                            planet.getName(),
                            SpaceBodyRef.Kind.PLANET,
                            planet.getSystem().getName(),
                            planet.getStar().getName(),
                            null,
                            planet.getLocation(),
                            planet.getTemperature(),
                            planet.getPressure(),
                            planet.hasOxygen(),
                            planet.canHaveColonies(),
                            planet.getSize(),
                            planet.getDistance(),
                            planet.getDistanceFromStar(),
                            planet.getRotationAngle(),
                            planet.getOrbitPeriod(),
                            planet.getType(),
                            planet.getRing()
                    ));
                } else if (body instanceof ISatellite satellite) {
                    result.add(new SpaceBodyRef(
                            satellite.getName(),
                            SpaceBodyRef.Kind.SATELLITE,
                            satellite.getSystem().getName(),
                            satellite.getPlanet().getStar().getName(),
                            satellite.getPlanet().getName(),
                            satellite.getLocation(),
                            satellite.getTemperature(),
                            satellite.getPressure(),
                            satellite.hasOxygen(),
                            satellite.canHaveColonies(),
                            satellite.getSize(),
                            satellite.getDistance(),
                            satellite.getPlanet().getDistanceFromStar(),
                            satellite.getRotationAngle(),
                            satellite.getOrbitPeriod(),
                            satellite.getType(),
                            null
                    ));
                } else if (body instanceof IAsteroid asteroid) {
                    final double minDistance = asteroid.getMinDistance();
                    final double maxDistance = asteroid.getMaxDistance();
                    final double orbitDistance = minDistance + (maxDistance - minDistance) * 0.5D;
                    final double distanceFromStar = asteroid.getDistanceFromStar() > 0.0D
                            ? asteroid.getDistanceFromStar()
                            : Math.max(0.2D, orbitDistance);

                    result.add(new SpaceBodyRef(
                            asteroid.getName(),
                            SpaceBodyRef.Kind.ASTEROID,
                            asteroid.getSystem().getName(),
                            asteroid.getStar().getName(),
                            null,
                            asteroid.getLocation(),
                            asteroid.getTemperature(),
                            false,
                            false,
                            asteroid.canHaveColonies(),
                            Math.max(0.08D, asteroid.getSize()),
                            orbitDistance,
                            distanceFromStar,
                            asteroid.getRotationAngle(),
                            Math.max(0.35D, asteroid.getOrbitPeriod()),
                            asteroid.getType(),
                            null
                    ));
                }
            }
            var identifiers = new HashSet<Identifier>();
            for (SpaceBodyRef body : result) {
                Identifier id = SpaceDimensionKeys.bodyId(body.name());
                if (id == null || !identifiers.add(id)) {
                    throw new IllegalStateException("Invalid or duplicate space dimension ID for " + body.name());
                }
            }
            result.sort(Comparator.comparing(SpaceBodyRef::systemName).thenComparingDouble(SpaceBodyRef::distanceFromStar));
            cache = List.copyOf(result);
            return cache;
        }
    }

    public static SpaceBodyRef byName(final String name) {
        return allBodies().stream()
                .filter(body -> body.name().equalsIgnoreCase(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown space body: " + name));
    }

    static void invalidate() {
        cache = null;
    }
}
