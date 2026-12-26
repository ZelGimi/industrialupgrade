package com.denfop.datagen.recipe;

import com.denfop.Constants;
import com.denfop.api.space.IAsteroid;
import com.denfop.api.space.IBaseResource;
import com.denfop.api.space.IBody;
import com.denfop.api.space.IPlanet;
import com.denfop.api.space.ISatellite;
import com.denfop.api.space.SpaceNet;
import com.denfop.datagen.recipe.SpaceBodyResourceData;
import com.google.gson.GsonBuilder;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class SpaceBodyResourceProvider implements DataProvider {
    private final PackOutput output;

    public SpaceBodyResourceProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> futures = new ArrayList<>();

        generatePlanetResources(cache, futures);
        generateSatelliteResources(cache, futures);
        generateAsteroidResources(cache, futures);

        return CompletableFuture.allOf(
                futures.toArray(new CompletableFuture[0])
        );
    }

    private void generatePlanetResources(
            CachedOutput cache,
            List<CompletableFuture<?>> futures
    ) {
        for (IPlanet planet : SpaceNet.instance.getPlanetList()) {
            generateBodyResources(
                    cache,
                    futures,
                    planet,
                    "planets"
            );
        }
    }

    private void generateSatelliteResources(
            CachedOutput cache,
            List<CompletableFuture<?>> futures
    ) {
        for (ISatellite satellite : SpaceNet.instance.getSatelliteList()) {
            generateBodyResources(
                    cache,
                    futures,
                    satellite,
                    "satellites"
            );
        }
    }

    private void generateAsteroidResources(
            CachedOutput cache,
            List<CompletableFuture<?>> futures
    ) {
        for (IAsteroid asteroid : SpaceNet.instance.getAsteroidList()) {
            generateBodyResources(
                    cache,
                    futures,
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
            String candidate =
                    baseName + "_" + index;

            if (usedFileNames.add(candidate)) {
                return candidate;
            }

            index++;
        }
    }
    Map<String, Set<String>> usedFileNames = new ConcurrentHashMap<>();
    private void generateBodyResources(
            CachedOutput cache,
            List<CompletableFuture<?>> futures,
            IBody body,
            String folder
    ) {
        for (IBaseResource resource : body.getResources()) {
            String resourceName = getResourceName(resource);

            String fileName = createUniqueFileName(
                    resourceName,
                    usedFileNames.computeIfAbsent(body.getName(), k -> new HashSet<>()));

            ResourceLocation id = ResourceLocation.tryBuild(
                    Constants.MOD_ID,
                    "space_body_resource/" +
                            folder + "/" +
                            body.getName().toLowerCase() + "/" +
                            fileName
            );

            SpaceBodyResourceData data =
                    new SpaceBodyResourceData(body, resource);
            Path path =
                    output.getOutputFolder()
                            .resolve("data")
                            .resolve(id.getNamespace())
                            .resolve("recipe")
                            .resolve(id.getPath() + ".json");

            futures.add(
                    DataProvider.saveStable(
                            cache,
                            new GsonBuilder()
                                    .setPrettyPrinting()
                                    .create()
                                    .toJsonTree(data.toJson()),
                            path
                    )
            );
        }
    }

    private String getResourceName(IBaseResource resource) {
        if (resource.getItemStack() != null &&
                !resource.getItemStack().isEmpty()) {
            return resource.getItemStack()
                    .getItem()
                    .getDescriptionId()
                    .replace("item.", "")
                    .replace(".", "_");
        }

        if (resource.getFluidStack() != null &&
                !resource.getFluidStack().isEmpty()) {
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
