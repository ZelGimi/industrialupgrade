package com.denfop.datagen.recipe;

import com.denfop.Constants;
import com.denfop.api.space.IAsteroid;
import com.denfop.api.space.IBaseResource;
import com.denfop.api.space.IBody;
import com.denfop.api.space.IPlanet;
import com.denfop.api.space.ISatellite;
import com.denfop.api.space.SpaceNet;
import com.google.gson.GsonBuilder;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.DataProvider;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class SpaceBodyResourceProvider implements DataProvider {
    private final DataGenerator generator;

    private final Map<String, Set<String>> usedFileNames =
            new HashMap<>();

    public SpaceBodyResourceProvider(DataGenerator generator) {
        this.generator = generator;
    }

    @Override
    public void run(CachedOutput cache) {
        if (SpaceNet.instance == null) {
            SpaceNet.instance = new com.denfop.api.space.BaseSpaceSystem();

            if (com.denfop.api.space.SpaceInit.sun == null) {
                com.denfop.api.space.SpaceInit.reset();
                com.denfop.api.space.SpaceInit.init();
            }
        }

        generatePlanetResources(cache);
        generateSatelliteResources(cache);
        generateAsteroidResources(cache);
    }

    private void generatePlanetResources(
            CachedOutput cache
    ) {
        for (IPlanet planet : SpaceNet.instance.getPlanetList()) {
            generateBodyResources(
                    cache,
                    planet,
                    "planets"
            );
        }
    }

    private void generateSatelliteResources(
            CachedOutput cache
    ) {
        for (ISatellite satellite : SpaceNet.instance.getSatelliteList()) {
            generateBodyResources(
                    cache,
                    satellite,
                    "satellites"
            );
        }
    }

    private void generateAsteroidResources(
            CachedOutput cache
    ) {
        for (IAsteroid asteroid : SpaceNet.instance.getAsteroidList()) {
            generateBodyResources(
                    cache,
                    asteroid,
                    "asteroids"
            );
        }
    }

    private static String createUniqueFileName(
            String baseName,
            Set<String> usedFileNames
    ) {
        if (baseName == null || baseName.isBlank()) {
            baseName = "empty";
        }

        baseName = baseName
                .toLowerCase()
                .replaceAll("[^a-z0-9_\\-]+", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_", "")
                .replaceAll("_$", "");

        if (baseName.isEmpty()) {
            baseName = "empty";
        }

        if (usedFileNames.add(baseName)) {
            return baseName;
        }

        int index = 1;

        while (true) {
            String candidate = baseName + "_" + index;

            if (usedFileNames.add(candidate)) {
                return candidate;
            }

            index++;
        }
    }

    private void generateBodyResources(
            CachedOutput cache,
            IBody body,
            String folder
    ) {
        Set<String> usedNames = usedFileNames.computeIfAbsent(
                body.getName(),
                key -> new HashSet<>()
        );

        for (IBaseResource resource : body.getResources()) {
            String resourceName = getResourceName(resource);

            String fileName = createUniqueFileName(
                    resourceName,
                    usedNames
            );

            ResourceLocation id = new ResourceLocation(
                    Constants.MOD_ID,
                    "space_body_resource/"
                            + folder
                            + "/"
                            + body.getName().toLowerCase()
                            + "/"
                            + fileName
            );

            SpaceBodyResourceData data =
                    new SpaceBodyResourceData(
                            body,
                            resource
                    );

            Path path = generator.getOutputFolder()
                    .resolve("data")
                    .resolve(id.getNamespace())
                    .resolve("recipes")
                    .resolve(id.getPath() + ".json");

            try {
                DataProvider.saveStable(
                        cache,
                        new GsonBuilder()
                                .setPrettyPrinting()
                                .create()
                                .toJsonTree(data.toJson()),
                        path
                );
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    private String getResourceName(
            IBaseResource resource
    ) {
        if (resource.getItemStack() != null
                && !resource.getItemStack().isEmpty()) {
            return resource.getItemStack()
                    .getItem()
                    .getDescriptionId()
                    .replace("item.", "")
                    .replace(".", "_");
        }

        if (resource.getFluidStack() != null
                && !resource.getFluidStack().isEmpty()) {
            return resource.getFluidStack()
                    .getFluid()
                    .getFluidType()
                    .getDescriptionId()
                    .replace("fluid_type.", "")
                    .replace(".", "_");
        }

        return "unknown";
    }

    @Override
    public String getName() {
        return "Industrial Upgrade Space Body Resources";
    }
}
