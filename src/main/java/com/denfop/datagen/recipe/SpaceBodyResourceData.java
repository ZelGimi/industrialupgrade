package com.denfop.datagen.recipe;

import com.denfop.Constants;
import com.denfop.api.space.IBaseResource;
import com.denfop.api.space.IBody;
import com.denfop.api.space.IAsteroid;
import com.denfop.api.space.IPlanet;
import com.denfop.api.space.ISatellite;
import com.denfop.api.space.rovers.enums.EnumTypeRovers;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

public class SpaceBodyResourceData {
    private final IBody body;
    private final IBaseResource resource;

    public SpaceBodyResourceData(IBody body, IBaseResource resource) {
        this.body = body;
        this.resource = resource;
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty(
                "type",
                Constants.MOD_ID + ":" + "body_resource"
        );
        json.addProperty("body", body.getName());
        json.addProperty("percent", resource.getPercentResearchBody());
        json.addProperty("chance", resource.getChance());
        json.addProperty("maxChance", resource.getMaxChance());
        json.addProperty("roverType", getRoverType(resource.getTypeRovers()));

        JsonArray inputs = new JsonArray();

        ItemStack item = resource.getItemStack();

        if (item != null && !item.isEmpty()) {
            JsonObject input = new JsonObject();
            input.addProperty("type", "item");

            input.addProperty(
                    "id",
                    BuiltInRegistries.ITEM.getKey(item.getItem()).toString()
            );

            input.addProperty("amount", item.getCount());

            inputs.add(input);
        }

        FluidStack fluid = resource.getFluidStack();

        if (fluid != null && !fluid.isEmpty()) {
            JsonObject input = new JsonObject();
            input.addProperty("type", "fluid");

            input.addProperty(
                    "id",
                    BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString()
            );

            input.addProperty("amount", fluid.getAmount());

            inputs.add(input);
        }

        json.add("inputs", inputs);

        return json;
    }

    private String getRoverType(EnumTypeRovers type) {
        return switch (type) {
            case ROVERS -> "rover";
            case PROBE -> "probe";
            case SATELLITE -> "satellite";
            case ROCKET -> "rocket";
        };
    }

    public IBody getBody() {
        return body;
    }

    public IBaseResource getResource() {
        return resource;
    }
}
