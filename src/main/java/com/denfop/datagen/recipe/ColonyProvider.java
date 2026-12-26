package com.denfop.datagen.recipe;

import com.denfop.Constants;
import com.denfop.api.space.*;
import com.denfop.api.space.colonies.DataItem;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class ColonyProvider implements DataProvider {
    private static final String MOD_ID = "industrialupgrade";

    private final PackOutput output;

    private final Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .create();

    public ColonyProvider(PackOutput output) {
        this.output = output;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        List<CompletableFuture<?>> futures = new ArrayList<>();

        generatePlanets(cache, futures);
        generateSatellites(cache, futures);
        generateAsteroids(cache, futures);

        return CompletableFuture.allOf(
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
        var colonyNet = SpaceNet.instance.getColonieNet();

        List<DataItem<ItemStack>> items =
                colonyNet.getItemsFromBody(body);

        List<DataItem<FluidStack>> fluids =
                colonyNet.getFluidsFromBody(body);

        if (items.isEmpty() && fluids.isEmpty()) {
            return;
        }

        JsonObject json = new JsonObject();
        json.addProperty(
                "type",
                Constants.MOD_ID + ":" + "colony_resource_add"
        );
        json.addProperty(
                "body",
                body.getName()
        );

        JsonArray inputs = new JsonArray();

        for (DataItem<ItemStack> data : items) {
            ItemStack stack = data.getElement();

            if (stack.isEmpty()) {
                continue;
            }

            JsonObject input = new JsonObject();

            input.addProperty(
                    "type",
                    "item"
            );

            input.addProperty(
                    "id",
                    BuiltInRegistries.ITEM
                            .getKey(stack.getItem())
                            .toString()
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
            FluidStack stack = data.getElement();

            if (stack.isEmpty()) {
                continue;
            }

            JsonObject input = new JsonObject();

            input.addProperty(
                    "type",
                    "fluid"
            );

            input.addProperty(
                    "id",
                    BuiltInRegistries.FLUID
                            .getKey(stack.getFluid())
                            .toString()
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

        if (inputs.isEmpty()) {
            return;
        }

        json.add(
                "inputs",
                inputs
        );

        ResourceLocation id = ResourceLocation.tryBuild(
                MOD_ID,
                "colony/" +
                        folder +
                        "/" +
                        body.getName().toLowerCase()
        );

        Path path = output
                .getOutputFolder(PackOutput.Target.DATA_PACK)
                .resolve(
                        MOD_ID +
                                "/recipe/" +
                                id.getPath() +
                                ".json"
                );

        futures.add(
                DataProvider.saveStable(
                        cache,
                        gson.toJsonTree(json),
                        path
                )
        );
    }

    @Override
    public String getName() {
        return "Industrial Upgrade Colony Data";
    }
}
