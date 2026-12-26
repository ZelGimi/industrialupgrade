package com.denfop.world.vein;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Locale;

public final class VeinDefinition {

    private VeinDefinition() {}

    public static JsonObject encode(VeinType vein) {
        var definition = new JsonObject();
        definition.addProperty("type", vein.getVein().name().toLowerCase(Locale.ROOT));
        definition.addProperty("enabled", true);
        definition.addProperty("meta", vein.getMeta());
        definition.addProperty("deposit_meta", vein.getDeposits_meta());

        if (vein.getHeavyOre() != null) {
            var heavyOre = writeState(vein.getHeavyOre().getBlock().defaultBlockState());
            heavyOre.addProperty("meta", vein.getMeta());
            definition.add("heavy_ore", heavyOre);
        }
        if (vein.getDeposits() != null) {
            definition.add("deposit", writeState(vein.getDeposits()));
        }

        var inputs = new JsonArray();
        for (ChanceOre ore : vein.getOres()) {
            var input = writeState(ore.getBlock());
            input.addProperty("chance", ore.getChance());
            input.addProperty("meta", ore.getMeta());
            inputs.add(input);
        }
        definition.add("inputs", inputs);
        definition.add("colors", new JsonArray());
        return definition;
    }

    private static JsonObject writeState(BlockState state) {
        var value = new JsonObject();
        value.addProperty("id", BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
        if (!state.getProperties().isEmpty()) {
            var properties = new JsonObject();
            for (Property<?> property : state.getProperties()) {
                properties.addProperty(property.getName(), propertyValue(state, property));
            }
            value.add("properties", properties);
        }
        return value;
    }

    private static <T extends Comparable<T>> String propertyValue(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }
}
