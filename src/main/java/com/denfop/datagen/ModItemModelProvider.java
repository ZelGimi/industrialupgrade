package com.denfop.datagen;

import com.denfop.Constants;
import com.denfop.IUItem;
import com.denfop.render.ItemPreviewModel;
import com.denfop.render.bee.BeeJarItemModel;
import com.denfop.render.base.DynamicFluidContainerModel;
import com.denfop.render.base.ItemOverrideModel;
import com.denfop.items.bee.ItemJarBees;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

public class ModItemModelProvider extends ModelProvider {
    private static final String FLUID_LOADER = "industrialupgrade:fluid_container";

    private static final Set<String> AUTHORED_DEFINITIONS = Set.of(
            "storagesystem/quantity_monitor", "storagesystem/crafting_status_monitor",
            "deposits2/deposits_redstone");

    public ModItemModelProvider(PackOutput output) {
        super(output, Constants.MOD_ID);
    }

    @Override
    protected Stream<? extends Holder<Block>> getKnownBlocks() {
        return Stream.empty();
    }

    @Override
    protected Stream<? extends Holder<Item>> getKnownItems() {
        return Stream.empty();
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        Item leaves = IUItem.leaves.getBlock().get().asItem();
        BuiltInRegistries.ITEM.stream().forEach(item -> {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            if (!Constants.MOD_ID.equals(id.getNamespace()) || AUTHORED_DEFINITIONS.contains(id.getPath())) {
                return;
            }
            Identifier model = id.withPrefix("item/");
            if (item == leaves) {
                itemModels.itemModelOutput.accept(item, ItemModelUtils.tintedModel(model, ItemModelUtils.constantTint(0xFF0A6008)));
                return;
            }
            JsonObject authored = readAuthoredModel(model);
            if (authored == null) {
                return;
            }
            if (authored.has("loader") && FLUID_LOADER.equals(authored.get("loader").getAsString())) {
                if (item instanceof BucketItem bucket) {
                    Identifier fluid = BuiltInRegistries.FLUID.getKey(bucket.getContent());
                    authored.addProperty("fluid", fluid.toString());
                }
                itemModels.itemModelOutput.accept(item, DynamicFluidContainerModel.read(model, authored));
            } else if (item instanceof ItemJarBees<?>) {
                var legacy = authored.has("overrides") ? modelWithOverrides(model, authored) : ItemModelUtils.plainModel(model);
                itemModels.itemModelOutput.accept(item, new BeeJarItemModel.Unbaked(model, legacy));
            } else if (authored.has("overrides")) {
                itemModels.itemModelOutput.accept(item, modelWithOverrides(model, authored));
            } else {
                itemModels.itemModelOutput.accept(item, ItemModelUtils.plainModel(model));
            }
        });
    }

    private static JsonObject readAuthoredModel(Identifier model) {
        String path = "/assets/" + model.getNamespace() + "/models/" + model.getPath() + ".json";
        try (var resource = ModItemModelProvider.class.getResourceAsStream(path)) {
            if (resource == null) {
                return null;
            }
            return JsonParser.parseReader(new InputStreamReader(resource, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException failure) {
            throw new UncheckedIOException("Reading item model " + model, failure);
        }
    }

    static ItemModel.Unbaked modelWithOverrides(Identifier model, JsonObject authored) {
        List<ItemOverrideModel.Variant> variants = new ArrayList<>();
        for (var jsonOverride : authored.getAsJsonArray("overrides")) {
            JsonObject override = jsonOverride.getAsJsonObject();
            Identifier overrideModel = Identifier.parse(override.get("model").getAsString());
            ItemModel.Unbaked selected = switch (overrideModel.toString()) {
                case "industrialupgrade:item/crops/crops_shift" ->
                        new ItemPreviewModel.Unbaked(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "item/crops/crops"));
                case "industrialupgrade:item/storage/pattern_shift" ->
                        new ItemPreviewModel.Unbaked(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "item/storage/pattern_written"));
                default -> ItemModelUtils.plainModel(overrideModel);
            };
            var thresholds = new LinkedHashMap<String, Float>();
            override.getAsJsonObject("predicate").entrySet().forEach(predicate ->
                    thresholds.put(predicate.getKey(), predicate.getValue().getAsFloat()));
            variants.add(new ItemOverrideModel.Variant(thresholds, selected));
        }
        return new ItemOverrideModel(ItemModelUtils.plainModel(model), variants);
    }
}
