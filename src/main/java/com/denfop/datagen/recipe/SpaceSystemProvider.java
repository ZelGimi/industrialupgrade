package com.denfop.datagen.recipe;

import com.denfop.Constants;
import com.denfop.IUCore;
import com.denfop.api.space.*;
import com.denfop.recipe.universalrecipe.*;
import com.denfop.register.Register;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.minecraft.data.PackOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public class SpaceSystemProvider implements DataProvider {
    private final PackOutput output;
    private final ExistingFileHelper existingFileHelper;

    public SpaceSystemProvider(
            PackOutput output,
            ExistingFileHelper existingFileHelper
    ) {
        this.output = output;
        this.existingFileHelper = existingFileHelper;
    }
    List<CompletableFuture<?>> futures = new ArrayList<>();
    @Override
    public CompletableFuture<?> run(
            net.minecraft.data.CachedOutput cachedOutput
    ) {
        if (SpaceNet.instance == null) {
            SpaceNet.instance = new BaseSpaceSystem();

            if (SpaceInit.sun == null) {
                SpaceInit.reset();
                SpaceInit.init();
            }
        }

        Set<CompletableFuture<?>> futures = new HashSet<>();

        for (ISystem system : SpaceNet.instance.getSystem()) {
            futures.add(generateSystem(cachedOutput, system));

            for (IStar star : system.getStarList()) {
                futures.add(generateStar(cachedOutput, star));

                for (IPlanet planet : star.getPlanetList()) {
                    futures.add(generatePlanet(cachedOutput, planet));

                    for (ISatellite satellite : planet.getSatelliteList()) {
                        futures.add(generateSatellite(cachedOutput, satellite));
                    }
                }

                for (IAsteroid asteroid : star.getAsteroidList()) {
                    futures.add(generateAsteroid(cachedOutput, asteroid));
                }
            }
        }

        return CompletableFuture.allOf(
                futures.toArray(new CompletableFuture[0])
        );
    }

    private CompletableFuture<?> generateSystem(
            net.minecraft.data.CachedOutput cache,
            ISystem system
    ) {
        ResourceLocation id = ResourceLocation.tryBuild(
                IUCore.MODID,
                "space/systems/" + cleanName(system.getName())
        );

        JsonObject json = new JsonObject();
        json.addProperty(
                "type",
                Constants.MOD_ID + ":" + "system_add"
        );
        json.addProperty("name", system.getName());
        json.addProperty("distance", system.getDistanceFromSolar());

        return save(cache, id, json);
    }

    private CompletableFuture<?> generateStar(
            net.minecraft.data.CachedOutput cache,
            IStar star
    ) {
        ResourceLocation id = ResourceLocation.tryBuild(
                IUCore.MODID,
                "space/stars/" + cleanName(star.getName())
        );

        JsonObject json = new JsonObject();
        json.addProperty(
                "type",
                Constants.MOD_ID + ":" + "star_add"
        );
        json.addProperty("name", star.getName());
        json.addProperty(
                "system",
                star.getSystem().getName()
        );

        json.addProperty(
                "texture",
                removePng(star.getLocation().toString())
        );

        json.addProperty(
                "angle",
                star.getRotationAngle()
        );

        json.addProperty(
                "size",
                star.getSize()
        );

        return save(cache, id, json);
    }

    private CompletableFuture<?> generatePlanet(
            net.minecraft.data.CachedOutput cache,
            IPlanet planet
    ) {
        ResourceLocation id = ResourceLocation.tryBuild(
                IUCore.MODID,
                "space/planets/" + cleanName(planet.getName())
        );

        JsonObject json = new JsonObject();
        json.addProperty(
                "type",
                Constants.MOD_ID + ":" + "planet_add"
        );
        json.addProperty(
                "name",
                planet.getName()
        );

        json.addProperty(
                "system",
                planet.getSystem().getName()
        );

        json.addProperty(
                "texture",
                removePng(planet.getLocation().toString())
        );

        json.addProperty(
                "level",
                planet.getLevels().name().toLowerCase()
        );

        json.addProperty(
                "star",
                planet.getStar().getName()
        );

        json.addProperty(
                "temperature",
                planet.getTemperature()
        );

        json.addProperty(
                "pressure",
                planet.getPressure()
        );

        json.addProperty(
                "distance",
                planet.getDistanceFromStar()
        );

        json.addProperty(
                "type_body",
                planet.getType().name().toLowerCase()
        );

        json.addProperty(
                "oxygen",
                planet.hasOxygen()
        );

        json.addProperty(
                "colonies",
                planet.canHaveColonies()
        );

        json.addProperty(
                "angle",
                planet.getRotationAngle()
        );

        json.addProperty(
                "time",
                planet.getOrbitPeriod()
        );

        json.addProperty(
                "size",
                planet.getSize()
        );

        if (planet.getRing() != null) {
            json.addProperty(
                    "ring",
                    planet.getRing().name()
            );
        }

        json.addProperty(
                "rotation",
                getRotation(planet)
        );

        return save(cache, id, json);
    }

    private CompletableFuture<?> generateSatellite(
            net.minecraft.data.CachedOutput cache,
            ISatellite satellite
    ) {
        ResourceLocation id = ResourceLocation.tryBuild(
                IUCore.MODID,
                "space/satellites/" + cleanName(satellite.getName())
        );

        JsonObject json = new JsonObject();
        json.addProperty(
                "type",
                Constants.MOD_ID + ":" + "satellite_add"
        );
        json.addProperty(
                "name",
                satellite.getName()
        );

        json.addProperty(
                "system",
                satellite.getSystem().getName()
        );

        json.addProperty(
                "texture",
                removePng(satellite.getLocation().toString())
        );

        json.addProperty(
                "level",
                satellite.getLevels().name().toLowerCase()
        );

        json.addProperty(
                "planet",
                satellite.getPlanet().getName()
        );

        json.addProperty(
                "temperature",
                satellite.getTemperature()
        );

        json.addProperty(
                "pressure",
                satellite.getPressure()
        );

        json.addProperty(
                "distance",
                satellite.getDistanceFromPlanet()
        );

        json.addProperty(
                "type_body",
                satellite.getType().name().toLowerCase()
        );

        json.addProperty(
                "oxygen",
                satellite.hasOxygen()
        );

        json.addProperty(
                "colonies",
                satellite.canHaveColonies()
        );

        json.addProperty(
                "angle",
                satellite.getRotationAngle()
        );

        json.addProperty(
                "time",
                satellite.getOrbitPeriod()
        );

        json.addProperty(
                "size",
                satellite.getSize()
        );

        json.addProperty(
                "rotation",
                satellite.getRotation(1.0)
        );

        return save(cache, id, json);
    }

    private CompletableFuture<?> generateAsteroid(
            net.minecraft.data.CachedOutput cache,
            IAsteroid asteroid
    ) {
        ResourceLocation id = ResourceLocation.tryBuild(
                IUCore.MODID,
                "space/asteroids/" + cleanName(asteroid.getName())
        );

        JsonObject json = new JsonObject();
        json.addProperty(
                "type",
                Constants.MOD_ID + ":" + "asteroid_add"
        );

        json.addProperty(
                "name",
                asteroid.getName()
        );

        json.addProperty(
                "system",
                asteroid.getSystem().getName()
        );

        json.addProperty(
                "texture",
                removePng(asteroid.getLocation().toString())
        );

        json.addProperty(
                "level",
                asteroid.getLevels().name().toLowerCase()
        );

        json.addProperty(
                "star",
                asteroid.getStar().getName()
        );

        json.addProperty(
                "temperature",
                asteroid.getTemperature()
        );

        json.addProperty(
                "distance",
                asteroid.getDistanceFromStar()
        );

        json.addProperty(
                "type_body",
                asteroid.getType().name().toLowerCase()
        );

        json.addProperty(
                "colonies",
                asteroid.canHaveColonies()
        );

        json.addProperty(
                "angle",
                asteroid.getRotationAngle()
        );

        json.addProperty(
                "time",
                asteroid.getOrbitPeriod()
        );

        json.addProperty(
                "size",
                asteroid.getSize()
        );

        json.addProperty(
                "rotation",
                asteroid.getRotation(1.0)
        );

        json.addProperty(
                "minLocation",
                asteroid.getMinDistance()
        );

        json.addProperty(
                "maxLocation",
                asteroid.getMaxDistance()
        );

        json.addProperty(
                "amount",
                asteroid.getMiniAsteroid().size()
        );

        return save(cache, id, json);
    }

    private CompletableFuture<?> save(
            net.minecraft.data.CachedOutput cache,
            ResourceLocation id,
            JsonObject json
    ) {
        Path path = output.getOutputFolder()
                .resolve("data")
                .resolve(id.getNamespace())
                .resolve("recipe")
                .resolve(id.getPath() + ".json");

        return DataProvider.saveStable(
                cache,
                json,
                path
        );
    }

    private static String cleanName(String name) {
        return name;
    }

    private static String removePng(String texture) {
        return texture;
    }

    private static double getRotation(IPlanet planet) {
        return planet.getRotation(1.0);
    }

    @Override
    public String getName() {
        return "Industrial Upgrade Space System";
    }
}
