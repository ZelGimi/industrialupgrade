package com.denfop.datagen;

import com.denfop.Constants;
import com.denfop.IUCore;
import com.denfop.IUItem;
import com.denfop.api.Recipes;
import com.denfop.api.item.upgrade.BaseUpgradeBaseSystem;
import com.denfop.api.item.upgrade.UpgradeSystem;
import com.denfop.api.recipe.*;
import com.denfop.api.space.upgrades.BaseSpaceUpgradeSystem;
import com.denfop.api.space.upgrades.SpaceUpgradeSystem;
import com.denfop.blockentity.mechanism.BlockEntityPalletGenerator;
import com.denfop.blockentity.mechanism.BlockEntitySolidCooling;
import com.denfop.blockentity.smeltery.BlockEntitySmelteryController;
import com.denfop.blocks.TileBlockCreator;
import com.denfop.blocks.mechanism.BlockSmelteryEntity;
import com.denfop.datagen.itemtag.IItemTag;
import com.denfop.datagen.itemtag.ItemTagProvider;
import com.denfop.datagen.recipe.QuantumQuarryRecipe;
import com.denfop.datagen.recipe.RecipeJsonConverter;
import com.denfop.recipe.IInputHandler;
import com.denfop.recipes.*;
import com.google.gson.JsonObject;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import static com.denfop.api.Recipes.inputFactory;

public class IndustrialRecipeDataProvider implements DataProvider {
    public static HolderLookup.Provider registryAccess = null;
    private final PackOutput output;
    private final String modID;
    private final HolderLookup.Provider registries;
    Map<String, List<Runnable>> modsGenerator = new ConcurrentHashMap<>();

    public IndustrialRecipeDataProvider(HolderLookup.Provider registries, PackOutput output) {
        this(registries, output, Constants.MOD_ID);
    }

    public IndustrialRecipeDataProvider(HolderLookup.Provider registries, PackOutput output, String modID) {
        this.output = output;
        this.modID = modID;
        this.registries = registries;
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cache) {
        LOGGER.warn("[IndustrialRecipeDataProvider] Load recipes:");

        for (IItemTag iItemTag : ItemTagProvider.list) {
            Item item = iItemTag.getItem();
            String[] stringTags = iItemTag.getTags();
            for (String stringTag : stringTags) {
                ItemTagProvider.mapItems.computeIfAbsent(ResourceLocation.tryParse(stringTag), k -> new ArrayList<>()).add(new ItemStack(item));
            }
        }
        addIngot("Lithium", IUItem.crafting_elements.getStack(447));
        addGem("Bor", IUItem.crafting_elements.getStack(448));
        addGem("Beryllium", IUItem.crafting_elements.getStack(449));
        addIngot("Uranium", IUItem.itemiu.getStack(2));
        addPlate("Lithium", IUItem.crafting_elements.getStack(450));
        addPlate("Bor", IUItem.crafting_elements.getStack(451));
        addPlate("Beryllium", IUItem.crafting_elements.getStack(452));
        addPlateDense("Beryllium", IUItem.crafting_elements.getStack(452));
        addCustom("machineBlock", IUItem.machine.getItem());
        addCustom("machineBlockCasing", IUItem.machine.getItem());
        addCustom("machineBlockAdvanced", IUItem.advancedMachine.getItem());
        addCustom("machineBlockAdvancedCasing", IUItem.advancedMachine.getItem());
        addPlate("AdvancedAlloy", IUItem.advancedAlloy.getItem());
        addPlate("Carbon", IUItem.carbonPlate.getItem());
        addCustom("circuitBasic", IUItem.electronicCircuit.getItem());
        addCustom("circuitAdvanced", IUItem.advancedCircuit.getItem());
        addCustom("dusts/redstone", Items.REDSTONE);
        addPlateDense("Steel", IUItem.denseplateadviron.getItem());
        addPlateDense("Iron", IUItem.denseplateiron.getItem());
        addPlateDense("Gold", IUItem.denseplategold.getItem());
        addPlateDense("Copper", IUItem.denseplatecopper.getItem());
        addPlateDense("Tin", IUItem.denseplatetin.getItem());
        addPlateDense("Lead", IUItem.denseplatelead.getItem());
        addPlateDense("Lapis", IUItem.denseplatelapi.getItem());
        addPlateDense("Obsidian", IUItem.denseplateobsidian.getItem());
        addPlateDense("Bronze", IUItem.denseplatebronze.getItem());
        addGem("Americium", IUItem.radiationresources.getStack(0));
        addGem("Neptunium", IUItem.radiationresources.getStack(1));
        addGem("Curium", IUItem.radiationresources.getStack(2));

        addIngot("gold", Items.GOLD_INGOT);
        addIngot("iron", Items.IRON_INGOT);
        addIngot("copper", Items.COPPER_INGOT);
        addGem("diamond", Items.DIAMOND);
        addGem("emerald", Items.EMERALD);
        addGem("coal", Items.COAL);
        addGem("lapis", Items.LAPIS_LAZULI);
        addGem("quarts", Items.QUARTZ);
        addCustomMinecraft("wool", Blocks.WHITE_WOOL.asItem());
        addCustom("string", Items.STRING);
        addCustomMinecraft("saplings", Blocks.OAK_SAPLING.asItem());
        addRawMaterials("gold", Items.GOLD_INGOT);
        addRawMaterials("iron", Items.IRON_INGOT);
        addRawMaterials("copper", Items.COPPER_INGOT);
        addStorageBlocks("gold", Blocks.GOLD_BLOCK.asItem());
        addStorageBlocks("iron", Blocks.IRON_BLOCK.asItem());
        addStorageBlocks("copper", Blocks.COPPER_BLOCK.asItem());
        addStorageBlocks("coal", Blocks.COAL_BLOCK.asItem());
        addCustomMinecraft("leaves", Blocks.OAK_LEAVES.asItem());
        addStorageBlocks("lapis", Blocks.LAPIS_BLOCK.asItem());
        UpgradeSystem.system = new BaseUpgradeBaseSystem();
        SpaceUpgradeSystem.system = new BaseSpaceUpgradeSystem();
        registryAccess = registries;
        new com.denfop.api.windsystem.upgrade.RotorUpgradeSystem();
        new com.denfop.api.water.upgrade.RotorUpgradeSystem();
        try {
            TileBlockCreator.instance.buildBlocks();
            if (this.modID.equals(Constants.MOD_ID)) {
                MaceratorRecipe.recipe();
                CompressorRecipe.recipe();
                ExtractorRecipe.init();
                OreWashingRecipe.init();
                ReplicatorRecipe.init();
                CentrifugeRecipe.init();
                MetalFormerRecipe.init();

                BlockEntityPalletGenerator.init();

                IUItem.register_mineral();

                Recipes.recipes.initializationRecipes();

                BaseSpaceUpgradeSystem.list.forEach(Runnable::run);
                IUCore.runnableListAfterRegisterItem.forEach(Runnable::run);
                QuantumQuarryRecipe.init();
            }
        } catch (Exception e) {
            System.out.println(2);
        }
        modsGenerator.getOrDefault(modID, new ArrayList<>()).forEach(Runnable::run);

        Map<String, Set<String>> usedFileNamesMap = new HashMap<>();

        try {
            if (this.modID.equals(Constants.MOD_ID)) {
                PotionRecipes.init();

                List<PotionRecipes.Mix<Potion>> potionMixes =
                        PotionRecipes.potionMixes;

                for (PotionRecipes.Mix<Potion> mix : potionMixes) {
                    Holder<Potion> from = mix.from();
                    Holder<Potion> to = mix.to();

                    Ingredient ingredient = mix.ingredient();

                    ItemStack inputPotion =
                            setPotion(
                                    new ItemStack(Items.POTION),
                                    from.value()
                            );

                    ItemStack outputPotion =
                            setPotion(
                                    new ItemStack(Items.POTION),
                                    to.value()
                            );

                    ItemStack[] ingredientItems = ingredient.getItems();

                    if (ingredientItems.length == 0) {
                        continue;
                    }

                    Recipes.recipes.addRecipe(
                            "brewing",
                            new BaseMachineRecipe(
                                    new Input(
                                            inputFactory.getInput(inputPotion),
                                            inputFactory.getInput(ingredientItems[0])
                                    ),
                                    new RecipeOutput(null, outputPotion)
                            )
                    );
                }
            }
        } catch (Exception e) {
            LOGGER.error(
                    "[IndustrialRecipeDataProvider] Failed to initialize potion recipes",
                    e
            );
        }

        if (this.modID.equals(Constants.MOD_ID)) {
            final IInputHandler input =
                    com.denfop.api.Recipes.inputFactory;

            for (int i = 0; i < 8; i++) {
                Recipes.recipes.addRecipe(
                        "matter",
                        new BaseMachineRecipe(
                                new Input(
                                        input.getInput(
                                                new ItemStack(
                                                        IUItem.matter.getStack(i),
                                                        1
                                                )
                                        )
                                ),
                                new RecipeOutput(
                                        null,
                                        new ItemStack(
                                                IUItem.matter.getStack(i),
                                                1
                                        )
                                )
                        )
                );
            }
        }
        Map<String, List<BaseMachineRecipe>> itemRecipes =
                Recipes.recipes.getAllRecipes();

        List<CompletableFuture<?>> futures =
                new ArrayList<>();

        List<String> recipeTypes =
                new ArrayList<>();

        recipeTypes.addAll(itemRecipes.keySet());

        for (String recipeType :
                Recipes.recipes.getRecipeFluid().map_recipes_fluid.keySet()) {
            if (!recipeTypes.contains(recipeType)) {
                recipeTypes.add(recipeType);
            }
        }

        for (String recipeType : recipeTypes) {
            Set<String> usedFileNames = usedFileNamesMap.computeIfAbsent(recipeType, k -> new HashSet<>());
            List<BaseMachineRecipe> normalRecipes =
                    itemRecipes.getOrDefault(
                            recipeType,
                            List.of()
                    );

            List<BaseFluidMachineRecipe> fluidRecipes =
                    Recipes.recipes
                            .getRecipeFluid()
                            .getRecipeList(recipeType);

            for (int i = 0; i < normalRecipes.size(); i++) {
                BaseMachineRecipe recipe =
                        normalRecipes.get(i);

                BaseFluidMachineRecipe fluidRecipe =
                        i < fluidRecipes.size()
                                ? fluidRecipes.get(i)
                                : null;

                JsonObject json;

                if (fluidRecipe != null) {
                    json = RecipeJsonConverter.toJson(
                            recipeType,
                            recipe,
                            fluidRecipe, registries
                    );
                } else {
                    json = RecipeJsonConverter.toJson(
                            recipeType,
                            recipe, registries
                    );
                }

                String outputName =
                        RecipeJsonConverter.getOutputName(
                                recipe,
                                fluidRecipe
                        );

                String fileName = createUniqueFileName(
                        outputName,
                        usedFileNames
                );

                ResourceLocation id =
                        ResourceLocation.tryBuild(
                                modID,
                                recipeType + "/" + fileName
                        );

                Path path =
                        output.getOutputFolder()
                                .resolve("data")
                                .resolve(id.getNamespace())
                                .resolve("recipe")
                                .resolve(id.getPath() + ".json");

                futures.add(
                        DataProvider.saveStable(
                                cache,
                                json,
                                path
                        )
                );
            }

            for (int i = normalRecipes.size();
                    i < fluidRecipes.size();
                    i++) {
                BaseFluidMachineRecipe fluidRecipe =
                        fluidRecipes.get(i);

                JsonObject json =
                        RecipeJsonConverter.toJson(
                                recipeType,
                                fluidRecipe, registries
                        );

                String outputName =
                        RecipeJsonConverter.getOutputName(
                                null,
                                fluidRecipe
                        );

                String fileName = createUniqueFileName(
                        outputName,
                        usedFileNames
                );

                ResourceLocation id =
                        ResourceLocation.tryBuild(
                                modID,
                                recipeType + "/" + fileName
                        );

                Path path =
                        output.getOutputFolder()
                                .resolve("data")
                                .resolve(id.getNamespace())
                                .resolve("recipe")
                                .resolve(id.getPath() + ".json");

                futures.add(
                        DataProvider.saveStable(
                                cache,
                                json,
                                path
                        )
                );
            }
        }
        generateSmelteryRecipes(
                cache,
                futures,
                usedFileNamesMap
        );
        LOGGER.warn(
                "[IndustrialRecipeDataProvider] Loaded recipes successful"
        );

        return CompletableFuture.allOf(
                futures.toArray(
                        new CompletableFuture[0]
                )
        );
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

    public void addCustom(String tag, Item item) {
        String[] stringTags = new String[]{"c:" + tag};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(ResourceLocation.tryParse(stringTag.toLowerCase()), k
                    -> new ArrayList<>()).add(new ItemStack(item));
        }
    }

    public void addRawMaterials(String tag, Item item) {
        String[] stringTags = new String[]{"c:raw_materials/" + tag};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(ResourceLocation.tryParse(stringTag.toLowerCase()), k
                    -> new ArrayList<>()).add(new ItemStack(item));
        }
    }

    public void addStorageBlocks(String tag, Item item) {
        String[] stringTags = new String[]{"c:storage_blocks/" + tag};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(ResourceLocation.tryParse(stringTag.toLowerCase()), k
                    -> new ArrayList<>()).add(new ItemStack(item));
        }
    }

    public void addCustomMinecraft(String tag, Item item) {
        String[] stringTags = new String[]{"minecraft:" + tag};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(ResourceLocation.tryParse(stringTag.toLowerCase()), k
                    -> new ArrayList<>()).add(new ItemStack(item));
        }
    }

    public void addPlate(String tag, Item item) {
        String[] stringTags = new String[]{"c:plates/" + tag, "c:plates"};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(ResourceLocation.tryParse(stringTag.toLowerCase()), k
                    -> new ArrayList<>()).add(new ItemStack(item));
        }
    }

    public void addPlateDense(String tag, Item item) {
        String[] stringTags = new String[]{"c:platedense/" + tag, "c:platedense"};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(ResourceLocation.tryParse(stringTag.toLowerCase()), k
                    -> new ArrayList<>()).add(new ItemStack(item));
        }
    }

    public void addIngot(String tag, Item item) {
        String[] stringTags = new String[]{"c:ingots/" + tag, "c:ingots"};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(ResourceLocation.tryParse(stringTag.toLowerCase()), k
                    -> new ArrayList<>()).add(new ItemStack(item));
        }
    }

    public void addDust(String tag, Item item) {
        String[] stringTags = new String[]{"c:dusts/" + tag, "c:dusts"};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(ResourceLocation.tryParse(stringTag.toLowerCase()), k
                    -> new ArrayList<>()).add(new ItemStack(item));
        }
    }

    public void addCasing(String tag, Item item) {
        String[] stringTags = new String[]{"c:casings/" + tag, "c:casings"};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(ResourceLocation.tryParse(stringTag.toLowerCase()), k
                    -> new ArrayList<>()).add(new ItemStack(item));
        }
    }

    public void addGem(String tag, Item item) {
        String[] stringTags = new String[]{"c:gems/" + tag, "c:gems"};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(ResourceLocation.tryParse(stringTag.toLowerCase()), k
                    -> new ArrayList<>()).add(new ItemStack(item));
        }
    }

    private void generateSmelteryRecipes(
            CachedOutput cache,
            List<CompletableFuture<?>> futures,
            Map<String, Set<String>> usedFileNamesMap
    ) {
        for (Map.Entry<List<FluidStack>, FluidStack> entry
                : BlockEntitySmelteryController.mapRecipes.entrySet()) {
            List<FluidStack> inputs = entry.getKey();
            FluidStack output = entry.getValue();

            BaseFluidMachineRecipe recipe =
                    createFluidRecipe(inputs, output);

            saveFluidRecipe(
                    cache,
                    futures,
                    usedFileNamesMap,
                    "smeltery_mix",
                    recipe
            );
        }

        for (Map.Entry<FluidStack, List<FluidStack>> entry
                : BlockEntitySmelteryController.mapRecipes1.entrySet()) {
            FluidStack input = entry.getKey();
            List<FluidStack> outputs = entry.getValue();

            BaseFluidMachineRecipe recipe =
                    createFluidRecipe(input, outputs);

            saveFluidRecipe(
                    cache,
                    futures,
                    usedFileNamesMap,
                    "smeltery_separate",
                    recipe
            );
        }
    }

    private void saveFluidRecipe(
            CachedOutput cache,
            List<CompletableFuture<?>> futures,
            Map<String, Set<String>> usedFileNamesMap,
            String recipeType,
            BaseFluidMachineRecipe recipe
    ) {
        Set<String> usedFileNames =
                usedFileNamesMap.computeIfAbsent(
                        recipeType,
                        k -> new HashSet<>()
                );

        JsonObject json =
                RecipeJsonConverter.toJson(
                        recipeType,
                        recipe, registries
                );

        String outputName =
                RecipeJsonConverter.getOutputName(
                        null,
                        recipe
                );

        String fileName =
                createUniqueFileName(
                        outputName,
                        usedFileNames
                );

        ResourceLocation id =
                ResourceLocation.tryBuild(
                        modID,
                        recipeType + "/" + fileName
                );

        Path path =
                output.getOutputFolder()
                        .resolve("data")
                        .resolve(id.getNamespace())
                        .resolve("recipe")
                        .resolve(id.getPath() + ".json");

        futures.add(
                DataProvider.saveStable(
                        cache,
                        json,
                        path
                )
        );
    }

    private BaseFluidMachineRecipe createFluidRecipe(
            List<FluidStack> inputs,
            FluidStack output
    ) {
        return new BaseFluidMachineRecipe(new InputFluid(inputs), Collections.singletonList(output));
    }

    private BaseFluidMachineRecipe createFluidRecipe(
            FluidStack inputs,
            List<FluidStack> output
    ) {
        return new BaseFluidMachineRecipe(new InputFluid(inputs), output);
    }

    public static ItemStack setPotion(ItemStack stack, Potion potion) {
        Holder<Potion> potionHolder = BuiltInRegistries.POTION.wrapAsHolder(potion);
        stack.update(DataComponents.POTION_CONTENTS, PotionContents.EMPTY, potionHolder, PotionContents::withPotion);
        return stack;
    }

    @Override
    public String getName() {
        return "IndustrialUpgrade Recipes";
    }
}
