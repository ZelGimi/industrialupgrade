package com.denfop.datagen.loader;

import com.denfop.Constants;
import com.denfop.utils.ModUtils;
import com.denfop.world.vein.ChanceOre;
import com.denfop.world.vein.TypeVein;
import com.denfop.world.vein.VeinDefinition;
import com.denfop.world.vein.VeinType;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.denfop.items.ItemVeinSensor.dataColors;
import static com.denfop.world.WorldBaseGen.*;

@EventBusSubscriber(modid = Constants.MOD_ID)
public class VeinDataLoader extends SimpleJsonResourceReloadListener<JsonElement> {
    private static final Codec<JsonElement> JSON = Codec.PASSTHROUGH.xmap(
            value -> value.convert(JsonOps.INSTANCE).getValue(),
            value -> new Dynamic<>(JsonOps.INSTANCE, value));


    public static Map<Identifier, VeinType> VEIN_DATA = new HashMap<>();

    public VeinDataLoader() {
        super(JSON, FileToIdConverter.json("vein"));
    }

    @SubscribeEvent
    public static void onAddReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "vein"), new VeinDataLoader());
    }

    @Override
    protected void apply(Map<Identifier, JsonElement> map, ResourceManager pResourceManager, ProfilerFiller pProfiler) {
        for (Map.Entry<Identifier, JsonElement> entry : map.entrySet()) {
            try {
                if (VEIN_DATA.containsKey(entry.getKey()))
                    continue;
                JsonObject json = entry.getValue().getAsJsonObject();
                VeinType builtin = builtinVeins().get(entry.getKey());
                if (builtin != null && json.has("enabled")) {
                    if (!VeinDefinition.encode(builtin).equals(json)) {
                        throw new IllegalArgumentException("Built-in vein definition differs from the installed registry");
                    }
                    continue;
                }


                List<ChanceOre> inputs = new ArrayList<>();
                JsonArray inputsArray = GsonHelper.getAsJsonArray(json, "inputs");
                for (JsonElement e : inputsArray) {
                    JsonObject obj = e.getAsJsonObject();
                    String id = GsonHelper.getAsString(obj, "id");
                    int chance = GsonHelper.getAsInt(obj, "chance", 100);
                    inputs.add(new ChanceOre(blockState(id), chance, 0));
                }

                JsonArray colorsArray = GsonHelper.getAsJsonArray(json, "colors");
                for (JsonElement e : colorsArray) {
                    JsonObject obj = e.getAsJsonObject();
                    String id = GsonHelper.getAsString(obj, "id");
                    int color = GsonHelper.getAsInt(obj, "color", ModUtils.convertRGBAcolorToInt(255, 255, 255));
                    dataColors.put(blockState(id), color);
                }
                List<BlockState> deposit = new ArrayList<>();
                JsonArray depositArray = GsonHelper.getAsJsonArray(json, "deposit");
                for (JsonElement e : depositArray) {
                    JsonObject obj = e.getAsJsonObject();
                    String id = GsonHelper.getAsString(obj, "id");
                    deposit.add(blockState(id));
                }
                VeinType type = new VeinType(deposit.get(0), TypeVein.SMALL, inputs);
                veinTypes.add(type);
                VEIN_DATA.put(entry.getKey(), type);
                for (ChanceOre chanceOre : type.getOres()) {
                    BlockState state = chanceOre.getBlock();
                    if (!idToblockStateMap.containsKey(state)) {
                        idToblockStateMap.put(state, id);
                        blockStateMap.put(id, state);
                        id++;
                    }
                }

            } catch (Exception ex) {
                System.err.println("[VeinLoader] Error parsing file " + entry.getKey() + ": " + ex.getMessage());
            }
        }

        System.out.println("[VeinLoader] Vein files loaded: " + VEIN_DATA.size());

    }
    private static BlockState blockState(String id) {
        return BuiltInRegistries.BLOCK.get(Identifier.parse(id))
                .orElseThrow(() -> new IllegalArgumentException("Unknown block " + id))
                .value().defaultBlockState();
    }
}