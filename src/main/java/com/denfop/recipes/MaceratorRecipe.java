package com.denfop.recipes;

import com.denfop.IUItem;
import com.denfop.api.Recipes;
import com.denfop.api.recipe.BaseMachineRecipe;
import com.denfop.api.recipe.Input;
import com.denfop.api.recipe.RecipeOutput;
import com.denfop.blocks.BlockRaws;
import com.denfop.recipe.IInputHandler;
import com.denfop.recipe.IInputItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MaceratorRecipe {

    public static final String[] recipe = {"c:raw_materials/", "c:ingots/"};
    public static final String[] recipe1 = {"c:crushed/", "c:dusts/"};
    public static final int[] number = {2, 1};

    public static List<String> itemNames7() {
        return Arrays.asList(
                "Arsenic",
                "Barium",
                "Bismuth",
                "Gadolinium",
                "Gallium",
                "Hafnium",
                "Yttrium",
                "Molybdenum",
                "Neodymium",
                "Niobium",
                "Palladium",
                "Polonium",
                "Strontium",
                "Thallium",
                "Zirconium"
        );
    }

    public static List<String> itemNames() {
        List<String> list = new ArrayList<>();
        list.add("Mikhail");
        list.add("Aluminium");
        list.add("vanadium");
        list.add("Tungsten");
        list.add("Invar");
        list.add("Caravky");
        list.add("Cobalt");
        list.add("Magnesium");
        list.add("Nickel");
        list.add("Platinum");
        list.add("Titanium");
        list.add("Chromium");
        list.add("Spinel");
        list.add("Electrum");
        list.add("Silver");
        list.add("Zinc");
        list.add("Manganese");
        list.add("Iridium");
        list.add("Germanium");
        return list;
    }

    public static List<String> itemNames1() {
        List<String> list = new ArrayList<>();
        list.add("Aluminumbronze");
        list.add("Alumel");
        list.add("Redbrass");
        list.add("Muntsa");
        list.add("Nichrome");
        list.add("Alcled");
        list.add("Vanadoalumite");
        list.add("Vitalium");
        list.add("Duralumin");
        list.add("Ferromanganese");
        list.add("AluminiumSilicon");
        list.add("BerylliumBronze");
        list.add("Zeliber");
        list.add("StainlessSteel");
        list.add("Inconel");
        list.add("Nitenol");
        list.add("Stellite");
        list.add("HafniumBoride");
        list.add("Woods");
        list.add("Nimonic");
        list.add("TantalumTungstenHafnium");
        list.add("Permalloy");
        list.add("AluminiumLithium");
        list.add("CobaltChrome");
        list.add("HafniumCarbide");
        list.add("MolybdenumSteel");
        list.add("NiobiumTitanium");
        list.add("Osmiridium");
        list.add("SuperalloyHaynes");
        list.add("SuperalloyRene");
        list.add("YttriumAluminiumGarnet");
        list.add("GalliumArsenic");
        return list;
    }

    public static void recipe() {


        for (int j = 0; j < recipe.length; j++) {
            for (int i = 0; i < itemNames().size(); i++) {
                if (i != 4 && i != 5 && i != 13) {
                    addmacerator(
                            recipe[j] + itemNames().get(i),
                            recipe1[j] + itemNames().get(i),
                            number[j]
                    );
                }

            }
        }
        for (int j = 1; j < recipe.length; j++) {
            for (int i = 0; i < itemNames1().size(); i++) {
                addmacerator(
                        recipe[j] + itemNames1().get(i),
                        recipe1[j] + itemNames1().get(i),
                        number[j]
                );

            }
        }


        for (int j = 0; j < recipe.length; j++) {
            for (int i = 0; i < itemNames7().size(); i++) {
                addmacerator(
                        recipe[j] + itemNames7().get(i),
                        recipe1[j] + itemNames7().get(i),
                        number[j]
                );

            }
        }

        addmacerator(IUItem.plateobsidian, IUItem.obsidianDust);


        addmacerator("wool", "c:strings", 4);
        addmacerator("c:raw_materials/Osmium", "c:crushed/Osmium", 2);
        addmacerator("c:dusts/Osmium", "c:smalldust/Osmium", 9);
        addmacerator("c:dusts/Platinum", "c:smalldust/Platinum", 9);
        addmacerator("c:raw_materials/Tantalum", "c:crushed/Tantalum", 2);
        addmacerator("c:raw_materials/Cadmium", "c:crushed/Cadmium", 2);
        addmacerator("c:raw_materials/Tin", "c:crushed/Tin", 2);
        addmacerator("c:raw_materials/Iron", "c:crushed/Iron", 2);
        addmacerator("c:raw_materials/Gold", "c:crushed/Gold", 2);
        addmacerator("c:raw_materials/Copper", "c:crushed/Copper", 2);
        addmacerator("c:raw_materials/Lead", "c:crushed/Lead", 2);
        addmacerator("c:ingots/Osmium", "c:dusts/Osmium");
        addmacerator("c:ingots/Tantalum", "c:dusts/Tantalum");
        addmacerator("c:ingots/Cadmium", "c:dusts/Cadmium");
        addmacerator("c:ingots/Electrum", "c:dusts/Electrum");
        addmacerator("c:ingots/Invar", "c:dusts/Invar");
        addmacerator("c:gems/Quartz", "c:dusts/Quartz");

        addmacerator("c:ingots/Bronze", "c:dusts/Bronze");
        addmacerator("c:ingots/Lead", "c:dusts/Lead");
        addmacerator("c:plateDense/Lead", "c:dusts/Lead", 9);
        addmacerator(new ItemStack(Blocks.QUARTZ_BLOCK), new ItemStack(Items.QUARTZ, 4));
        addmacerator(new ItemStack(Items.FLINT, 2), new ItemStack(IUItem.iudust.getStack(60), 1));
        addmacerator(new ItemStack(Items.WHEAT_SEEDS, 16), IUItem.biochaff);
        addmacerator(new ItemStack(IUItem.crops.getStack(0), 16), IUItem.biochaff);
        addmacerator(new ItemStack(Blocks.CLAY), "c:dusts/Clay");
        addmacerator("c:crushed/Copper", "c:dusts/Copper");
        addmacerator("c:plateDense/Obsidian", "c:dusts/Obsidian", 9);
        addmacerator("c:plateDense/Lapis", "c:dusts/Lapis", 9);
        addmacerator(new ItemStack(Blocks.TALL_GRASS, 8), IUItem.biochaff);
        addmacerator("c:ingots/Copper", "c:dusts/Copper");
        addmacerator(new ItemStack(Items.BONE, 1), new ItemStack(Items.WHITE_DYE, 4));
        addmacerator(new ItemStack(Items.MELON, 8), IUItem.biochaff);
        addmacerator("saplings", 4, IUItem.biochaff);
        addmacerator("c:plateDense/Iron", "c:dusts/Iron", 9);
        addmacerator("c:crushed/Iron", "c:dusts/Iron");
        addmacerator("c:gems/Emerald", new ItemStack(IUItem.iudust.getStack(74), 1));

        addmacerator("c:ores/calciumphosphate", new ItemStack(IUItem.iudust.getStack(66), 1));
        addmacerator("c:ores/sodiumphosphate", new ItemStack(IUItem.iudust.getStack(69), 1));
        addmacerator("c:ores/potassiumphosphate", new ItemStack(IUItem.iudust.getStack(70), 1));


        addmacerator("minecraft:coals", "c:dusts/Coal");
        addmacerator("c:crushed/Lead", "c:dusts/Lead");
        addmacerator("c:crushed/Tin", "c:dusts/Tin");
        addmacerator("c:crushed/Gold", "c:dusts/Gold");
        addmacerator("c:plateDense/Copper", "c:dusts/Copper", 9);
        addmacerator("c:plateDense/Tin", "c:dusts/Tin", 9);
        addmacerator("c:plateDense/Gold", "c:dusts/Gold", 9);
        addmacerator(new ItemStack(Blocks.ICE), new ItemStack(Items.SNOWBALL));
        addmacerator(new ItemStack(Items.PUMPKIN_SEEDS, 16), IUItem.biochaff);
        addmacerator("c:plates/Lapis", "c:dusts/Lapis");
        addmacerator("c:plateDense/Bronze", "c:dusts/Bronze", 9);

        addmacerator(IUItem.biochaff, new ItemStack(Blocks.DIRT));
        addmacerator(new ItemStack(Blocks.PUMPKIN, 8), IUItem.biochaff);
        addmacerator("c:gems/Diamond", "c:dusts/Diamond");
        addmacerator(new ItemStack(Items.RABBIT, 8), IUItem.biochaff);
        addmacerator("c:storage_blocks/Coal", "c:dusts/Coal", 9);
        addmacerator(new ItemStack(Blocks.OBSIDIAN), IUItem.obsidianDust);
        addmacerator(new ItemStack(Items.SUGAR_CANE, 8), IUItem.biochaff);
        addmacerator("c:ingots/Gold", "c:dusts/Gold");
        addmacerator("c:ingots/Iron", "c:dusts/Iron");
        addmacerator("c:ingots/Tin", "c:dusts/Tin");
        addmacerator(new ItemStack(Blocks.SANDSTONE), new ItemStack(Blocks.SAND));
        addmacerator("leaves", 8, IUItem.biochaff);
        addmacerator(new ItemStack(Items.MELON_SEEDS, 16), IUItem.biochaff);
        addmacerator(new ItemStack(Items.POTATO, 8), IUItem.biochaff);
        addmacerator("c:purifiedcrushed/Gold", "c:dusts/Gold", 1);
        addmacerator("c:purifiedcrushed/Iron", "c:dusts/Iron", 1);
        addmacerator("c:purifiedcrushed/Tin", "c:dusts/Tin", 1);
        addmacerator("c:purifiedcrushed/Copper", "c:dusts/Copper", 1);
        addmacerator("c:purifiedcrushed/Lead", "c:dusts/Lead", 1);
        addmacerator(new ItemStack(Blocks.GRAVEL), new ItemStack(Items.FLINT));
        addmacerator(new ItemStack(Blocks.GLOWSTONE), new ItemStack(Items.GLOWSTONE_DUST, 4));
        addmacerator(new ItemStack(Blocks.REDSTONE_BLOCK), new ItemStack(Items.REDSTONE, 9));
        addmacerator(new ItemStack(Blocks.COBBLESTONE), new ItemStack(Blocks.SAND));
        addmacerator(
                new ItemStack(IUItem.energy_crystal.getItem(), 1),
                IUItem.energiumDust, 9
        );
        addmacerator(new ItemStack(Items.BLAZE_ROD), new ItemStack(Items.BLAZE_POWDER, 5));
        addmacerator(new ItemStack(Items.WHEAT, 8), IUItem.biochaff);
        addmacerator(new ItemStack(Blocks.LAPIS_BLOCK), "c:dusts/Lapis", 9);
        addmacerator(new ItemStack(Items.LAPIS_LAZULI), "c:dusts/Lapis", 1);
        addmacerator(new ItemStack(Blocks.STONE), new ItemStack(Blocks.COBBLESTONE));


        for (int i = 0; i < BlockRaws.Type.values().length; i++) {
            addmacerator("c:storage_blocks/" + BlockRaws.Type.values()[i].getName(), "c:crushed/" + BlockRaws.Type.values()[i].name(), 18);
        }
        addmacerator("c:storage_blocks/raw_iron", "c:crushed/iron", 18);
        addmacerator("c:storage_blocks/raw_copper", "c:crushed/copper", 18);
        addmacerator("c:storage_blocks/raw_gold", "c:crushed/gold", 18);


        addmacerator("c:ores/aluminium", "c:crushed/aluminium", 2);
        addmacerator("c:ores/arsenic", "c:crushed/arsenic", 2);
        addmacerator("c:ores/barium", "c:crushed/barium", 2);
        addmacerator("c:ores/bismuth", "c:crushed/bismuth", 2);
        addmacerator("c:ores/cadmium", "c:crushed/cadmium", 2);
        addmacerator("c:ores/chromium", "c:crushed/chromium", 2);
        addmacerator("c:ores/cobalt", "c:crushed/cobalt", 2);
        addmacerator("c:ores/copper", "c:crushed/copper", 2);
        addmacerator("c:ores/gadolinium", "c:crushed/gadolinium", 2);
        addmacerator("c:ores/gallium", "c:crushed/gallium", 2);
        addmacerator("c:ores/germanium", "c:crushed/germanium", 2);
        addmacerator("c:ores/gold", "c:crushed/gold", 2);
        addmacerator("c:ores/hafnium", "c:crushed/hafnium", 2);
        addmacerator("c:ores/iridium", "c:crushed/iridium", 2);
        addmacerator("c:ores/iron", "c:crushed/iron", 2);
        addmacerator("c:ores/lead", "c:crushed/lead", 2);
        addmacerator("c:ores/magnesium", "c:crushed/magnesium", 2);
        addmacerator("c:ores/manganese", "c:crushed/manganese", 2);
        addmacerator("c:ores/mikhail", "c:crushed/mikhail", 2);
        addmacerator("c:ores/molybdenum", "c:crushed/molybdenum", 2);
        addmacerator("c:ores/neodymium", "c:crushed/neodymium", 2);
        addmacerator("c:ores/nickel", "c:crushed/nickel", 2);
        addmacerator("c:ores/niobium", "c:crushed/niobium", 2);
        addmacerator("c:ores/osmium", "c:crushed/osmium", 2);
        addmacerator("c:ores/palladium", "c:crushed/palladium", 2);
        addmacerator("c:ores/platinum", "c:crushed/platinum", 2);
        addmacerator("c:ores/polonium", "c:crushed/polonium", 2);
        addmacerator("c:ores/silver", "c:crushed/silver", 2);
        addmacerator("c:ores/spinel", "c:crushed/spinel", 2);
        addmacerator("c:ores/strontium", "c:crushed/strontium", 2);
        addmacerator("c:ores/tantalum", "c:crushed/tantalum", 2);
        addmacerator("c:ores/thallium", "c:crushed/thallium", 2);
        addmacerator("c:ores/tin", "c:crushed/tin", 2);
        addmacerator("c:ores/titanium", "c:crushed/titanium", 2);
        addmacerator("c:ores/tungsten", "c:crushed/tungsten", 2);
        addmacerator("c:ores/vanadium", "c:crushed/vanadium", 2);
        addmacerator("c:ores/yttrium", "c:crushed/yttrium", 2);
        addmacerator("c:ores/zinc", "c:crushed/zinc", 2);
        addmacerator("c:ores/zirconium", "c:crushed/zirconium", 2);
    }

    private static void addmacerator(ItemStack input, String output, int i) {
        final IInputHandler input1 = Recipes.inputFactory;
        com.denfop.api.Recipes.recipes.addRecipe(
                "macerator",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input)
                        ),
                        new RecipeOutput(null, input1.getInput(output,i))
                )
        );
    }

    private static void addmacerator(ItemStack input, String output) {
        final IInputHandler input1 = Recipes.inputFactory;
        com.denfop.api.Recipes.recipes.addRecipe(
                "macerator",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input, 1)
                        ),
                        new RecipeOutput(null, input1.getInput(output,1))
                )
        );
    }

    private static void addmacerator(String input, int i, ItemStack stack) {
        final IInputHandler input1 = Recipes.inputFactory;
        com.denfop.api.Recipes.recipes.addRecipe(
                "macerator",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input, i)
                        ),
                        new RecipeOutput(null, stack)
                )
        );
    }

    public static void addmacerator(String input, ItemStack output) {
        final IInputHandler input1 = Recipes.inputFactory;
        com.denfop.api.Recipes.recipes.addRecipe(
                "macerator",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input, 1)
                        ),
                        new RecipeOutput(null, output)
                )
        );


    }

    public static void addmacerator(String input, String output) {
        final IInputHandler input1 = Recipes.inputFactory;
        com.denfop.api.Recipes.recipes.addRecipe(
                "macerator",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input, 1)
                        ),
                        new RecipeOutput(null, input1.getInput(output,1))
                )
        );


    }

    public static void addmacerator(
            String input,
            String output,
            int n
    ) {
        final IInputHandler inputFactory = Recipes.inputFactory;

        IInputItemStack outputInput =
                inputFactory.getInput(output, n);

        Recipes.recipes.addRecipe(
                "macerator",
                new BaseMachineRecipe(
                        new Input(
                                inputFactory.getInput(input, 1)
                        ),
                        new RecipeOutput(
                                null,
                                outputInput
                        )
                )
        );
    }

    public static void addmacerator(ItemStack input, ItemStack output) {
        final IInputHandler input1 = Recipes.inputFactory;
        com.denfop.api.Recipes.recipes.addRecipe(
                "macerator",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input)
                        ),
                        new RecipeOutput(null, output)
                )
        );


    }

    public static void addmacerator1(ItemStack input, ItemStack output) {
        final IInputHandler input1 = Recipes.inputFactory;
        com.denfop.api.Recipes.recipes.addRecipe(
                "macerator",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(output)
                        ),
                        new RecipeOutput(null, input)
                )
        );


    }

    public static void addmacerator(ItemStack input, int i, ItemStack output) {
        final IInputHandler input1 = Recipes.inputFactory;
        input = input.copy();
        input.setCount(i);
        com.denfop.api.Recipes.recipes.addRecipe(
                "macerator",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input)
                        ),
                        new RecipeOutput(null, output)
                )
        );


    }

    public static void addmacerator(Item input, int i, Item output) {
        final IInputHandler input1 = Recipes.inputFactory;
        ItemStack input2 = new ItemStack(input, i);
        com.denfop.api.Recipes.recipes.addRecipe(
                "macerator",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input2)
                        ),
                        new RecipeOutput(null, new ItemStack(output))
                )
        );


    }

    public static void addmacerator(Item input, Item output) {
        final IInputHandler input1 = Recipes.inputFactory;
        ItemStack input2 = new ItemStack(input, 1);
        com.denfop.api.Recipes.recipes.addRecipe(
                "macerator",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input2)
                        ),
                        new RecipeOutput(null, new ItemStack(output))
                )
        );


    }

    public static void addmacerator(ItemStack input, int i, ItemStack output, int j) {
        final IInputHandler input1 = Recipes.inputFactory;
        input = input.copy();
        input.setCount(i);
        output = output.copy();
        output.setCount(j);
        com.denfop.api.Recipes.recipes.addRecipe(
                "macerator",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input)
                        ),
                        new RecipeOutput(null, output)
                )
        );


    }

    public static void addmacerator(ItemStack input, ItemStack output, int j) {
        final IInputHandler input1 = Recipes.inputFactory;
        output = output.copy();
        output.setCount(j);
        com.denfop.api.Recipes.recipes.addRecipe(
                "macerator",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input)
                        ),
                        new RecipeOutput(null, output)
                )
        );


    }

}
