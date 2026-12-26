package com.denfop.datagen.recipe;

import com.denfop.Constants;
import com.denfop.api.space.IAsteroid;
import com.denfop.api.space.IBody;
import com.denfop.api.space.IPlanet;
import com.denfop.api.space.ISatellite;
import com.denfop.api.space.SpaceNet;
import com.denfop.api.space.colonies.DataItem;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.DataProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ColonyProvider implements DataProvider {
    private final DataGenerator generator;

    private final Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .create();

    public ColonyProvider(DataGenerator generator) {
        this.generator = generator;
    }

    @Override
    public void run(CachedOutput cache) {
        if (SpaceNet.instance == null) {
            return;
        }

        List<CompletableFuture<?>> futures = new ArrayList<>();

        generatePlanets(cache, futures);
        generateSatellites(cache, futures);
        generateAsteroids(cache, futures);

        CompletableFuture.allOf(
                futures.toArray(new CompletableFuture[0])
        );
    }

    private void generatePlanets(
            CachedOutput cache,
            List<CompletableFuture<?>> futures
    ) {
        for (IPlanet planet : SpaceNet.instance.getPlanetList()) {
            generateBody(
                    cache,
                    futures,
                    planet,
                    "planets"
            );
        }
    }

    private void generateSatellites(
            CachedOutput cache,
            List<CompletableFuture<?>> futures
    ) {
        for (ISatellite satellite : SpaceNet.instance.getSatelliteList()) {
            generateBody(
                    cache,
                    futures,
                    satellite,
                    "satellites"
            );
        }
    }

    private void generateAsteroids(
            CachedOutput cache,
            List<CompletableFuture<?>> futures
    ) {
        for (IAsteroid asteroid : SpaceNet.instance.getAsteroidList()) {
            generateBody(
                    cache,
                    futures,
                    asteroid,
                    "asteroids"
            );
        }
    }

    private void generateBody(
            CachedOutput cache,
            List<CompletableFuture<?>> futures,
            IBody body,
            String folder
    ) {
        if (body == null) {
            return;
        }

        if (SpaceNet.instance.getColonieNet() == null) {
            return;
        }

        var colonyNet = SpaceNet.instance.getColonieNet();

        List<DataItem<ItemStack>> items =
                colonyNet.getItemsFromBody(body);

        List<DataItem<FluidStack>> fluids =
                colonyNet.getFluidsFromBody(body);

        if (items == null) {
            items = new ArrayList<>();
        }

        if (fluids == null) {
            fluids = new ArrayList<>();
        }

        if (items.isEmpty() && fluids.isEmpty()) {
            return;
        }

        JsonObject json = new JsonObject();

        json.addProperty(
                "type",
                Constants.MOD_ID + ":colony_resource_add"
        );

        json.addProperty(
                "body",
                body.getName()
        );

        JsonArray inputs = new JsonArray();

        for (DataItem<ItemStack> data : items) {
            if (data == null) {
                continue;
            }

            ItemStack stack = data.getElement();

            if (stack == null || stack.isEmpty()) {
                continue;
            }

            ResourceLocation itemId =
                    ForgeRegistries.ITEMS.getKey(stack.getItem());

            if (itemId == null) {
                continue;
            }

            JsonObject input = new JsonObject();

            input.addProperty(
                    "type",
                    "item"
            );

            input.addProperty(
                    "id",
                    itemId.toString()
            );

            input.addProperty(
                    "amount",
                    stack.getCount()
            );

            input.addProperty(
                    "level",
                    data.getLevel()
            );

            inputs.add(input);
        }

        for (DataItem<FluidStack> data : fluids) {
            if (data == null) {
                continue;
            }

            FluidStack stack = data.getElement();

            if (stack == null || stack.isEmpty()) {
                continue;
            }

            ResourceLocation fluidId =
                    ForgeRegistries.FLUIDS.getKey(stack.getFluid());

            if (fluidId == null) {
                continue;
            }

            JsonObject input = new JsonObject();

            input.addProperty(
                    "type",
                    "fluid"
            );

            input.addProperty(
                    "id",
                    fluidId.toString()
            );

            input.addProperty(
                    "amount",
                    stack.getAmount()
            );

            input.addProperty(
                    "level",
                    data.getLevel()
            );

            inputs.add(input);
        }

        if (inputs.size() == 0) {
            return;
        }

        json.add(
                "inputs",
                inputs
        );

        ResourceLocation id = new ResourceLocation(
                Constants.MOD_ID,
                "colony/" +
                        folder +
                        "/" +
                        cleanName(body.getName())
        );

        Path path = generator
                .getOutputFolder()
                .resolve("data")
                .resolve(id.getNamespace())
                .resolve("recipes")
                .resolve(id.getPath() + ".json");

        try {
                    DataProvider.saveStable(
                            cache,
                            gson.toJsonTree(json),
                            path
                    );
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static String cleanName(String name) {
        if (name == null || name.isEmpty()) {
            return "unknown";
        }

        return name
                .toLowerCase()
                .replaceAll("[^a-z0-9_\\-/]+", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_", "")
                .replaceAll("_$", "");
    }

    @Override
    public String getName() {
        return "Industrial Upgrade Colony Data";
    }
}
