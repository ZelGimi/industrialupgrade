package com.denfop.recipes;

import com.denfop.IUItem;
import com.denfop.api.Recipes;
import com.denfop.api.crop.CropNetwork;
import com.denfop.api.recipe.BaseMachineRecipe;
import com.denfop.api.recipe.Input;
import com.denfop.api.recipe.RecipeOutput;
import com.denfop.blocks.FluidName;
import com.denfop.recipe.IInputHandler;
import com.denfop.register.RegisterOreDictionary;
import com.denfop.utils.ModUtils;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class CompressorRecipe {
    public static final String[] recipe = {"c:plates/", "c:smalldust/", "c:verysmalldust/"};
    public static final String[] recipe1 = {"c:doubleplate/", "c:dusts/", "c:smalldust/"};
    public static final String[] recipe2 = {"Osmium", "Tantalum", "Cadmium"};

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
        addcompressor(ModUtils.setSize(IUItem.iridiumShard, 9), IUItem.iridiumOre);

        addcompressor(new ItemStack(IUItem.sunnarium.getStack(3)), new ItemStack(IUItem.sunnarium.getStack(2)));
        addcompressor(IUItem.carbonPlate, 9, new ItemStack(IUItem.compresscarbon.getItem()));
        addcompressor(IUItem.advancedAlloy, 9, new ItemStack(IUItem.compressAlloy.getItem()));
        addcompressor(IUItem.iridiumPlate, 4, new ItemStack(IUItem.compressIridiumplate.getItem()));
        addcompressor(ModUtils.getCellFromFluid(FluidName.fluidneutron.getInstance().get()), 1, new ItemStack(IUItem.neutronium
                .getItem()));
        addcompressor(new ItemStack(IUItem.compressIridiumplate.getItem()), 9, new ItemStack(IUItem.doublecompressIridiumplate
                .getItem()));
        addcompressor(new ItemStack(IUItem.neutronium.getItem()), 9, new ItemStack(IUItem.neutroniumingot.getItem(),
                1));
        addcompressor(IUItem.coalBall, 1, IUItem.compressedCoalBall);
        addcompressor(IUItem.coal_chunk, 9, new ItemStack(IUItem.coal_chunk1.getItem()));
        addcompressor(new ItemStack(IUItem.smalldust.getStack(49)), 9, new ItemStack(IUItem.iudust.getStack(75)));
        addcompressor(new ItemStack(IUItem.smalldust.getStack(50)), 9, new ItemStack(IUItem.iudust.getStack(77)));
        addcompressor(new ItemStack(IUItem.smalldust.getStack(47)), 9, new ItemStack(IUItem.iudust.getStack(74)));
        addcompressor(new ItemStack(IUItem.smalldust.getStack(24)), 9, new ItemStack(IUItem.iudust.getStack(28)));
        addcompressor(new ItemStack(IUItem.smalldust.getStack(48)), 9, new ItemStack(IUItem.iudust.getStack(76)));

        addcompressor(new ItemStack(IUItem.smalldust.getStack(28)), 9, new ItemStack(IUItem.iudust.getStack(23)));

        for (int i = 0; i < itemNames().size(); i++) {
            addcompressor(
                    "c:storage_blocks/" + itemNames().get(i),
                    1,
                    "c:doubleplate/" + itemNames().get(i)
            );
        }
        for (int i = 0; i < itemNames7().size(); i++) {
            addcompressor(
                    "c:smalldust/" + itemNames7().get(i),
                    9,
                    "c:dusts/" + itemNames7().get(i)
            );
        }
        for (int i = 0; i < itemNames7().size(); i++) {
            addcompressor(
                    "c:storage_blocks/" + itemNames7().get(i),
                    1,
                    "c:doubleplate/" + itemNames7().get(i)
            );
        }
        addcompressor(
                "c:storage_blocks/Iron",
                1,
                "c:plateDense/Iron"
        );
        addcompressor(
                "c:storage_blocks/Gold",
                1,
                "c:plateDense/Gold"
        );
        addcompressor(
                "c:storage_blocks/Lapis",
                1,
                "c:plateDense/Lapis"
        );
        addcompressor(
                "c:storage_blocks/Bronze",
                1,
                "c:plateDense/Bronze"
        );
        addcompressor(
                "c:storage_blocks/Steel",
                1,
                "c:plateDense/Steel"
        );

        addcompressor(
                "c:storage_blocks/Copper",
                1,
                "c:plateDense/Copper"
        );

        addcompressor(
                "c:storage_blocks/Tin",
                1,
                "c:plateDense/Tin"
        );
        addcompressor(
                "c:storage_blocks/Lead",
                1,
                "c:plateDense/Lead"
        );
        for (int i = 0; i < itemNames1().size(); i++) {
            addcompressor(
                    "c:storage_blocks/" + itemNames1().get(i),
                    1,
                    "c:doubleplate/" + itemNames1().get(i)
            );
        }

        addcompressor(
                "c:storage_blocks/Osmium",
                1,
                "c:doubleplate/Osmium"
        );
        addcompressor(
                "c:storage_blocks/Tantalum",
                1,
                "c:doubleplate/Tantalum"
        );
        addcompressor(
                "c:storage_blocks/Cadmium",
                1,
                "c:doubleplate/Cadmium"
        );

        for (String s : recipe2) {
            for (int i = 0; i < recipe1.length; i++) {
                addcompressor(
                        recipe[i] + s,
                        9,
                        recipe1[i] + s
                );
            }
        }
        for (String s : RegisterOreDictionary.spaceElementList) {
            for (int i = 0; i < 1; i++) {
                addcompressor(
                        recipe[i] + s,
                        9,
                        recipe1[i] + s
                );
            }
        }

        for (int j = 0; j < recipe.length; j++) {
            for (int i = 0; i < itemNames().size(); i++) {
                addcompressor(
                        recipe[j] + itemNames().get(i),
                        9,
                        recipe1[j] + itemNames().get(i)
                );
            }
        }
        for (int j = 0; j < recipe.length; j++) {
            for (int i = 0; i < itemNames1().size(); i++) {
                if (j == 0) {
                    addcompressor(
                            recipe[j] + itemNames1().get(i),
                            9,
                            recipe1[j] + itemNames1().get(i)
                    );
                }
            }
        }

        addcompressor(new ItemStack(IUItem.iudust.getStack(78), 1), 1, new ItemStack(IUItem.itemiu.getStack(2),
                2));
        addcompressor(IUItem.crushedUraniumOre, 1, new ItemStack(IUItem.itemiu.getStack(2), 1));
        addcompressor(
                "c:plates/Copper",
                9,
                "c:plateDense/Copper"
        );
        addcompressor(
                new ItemStack(Items.SNOWBALL, 4),
                new ItemStack(Blocks.SNOW)
        );
        addcompressor(
                new ItemStack(Items.NETHER_BRICK, 4),
                new ItemStack(Blocks.NETHER_BRICKS)
        );
        addcompressor(
                "c:smalldust/Sulfur",
                9,
                "c:dusts/Sulfur"
        );
        addcompressor(
                "c:smalldust/Iron",
                9,
                "c:dusts/Iron"
        );
        addcompressor(
                new ItemStack(Items.REDSTONE, 9),
                new ItemStack(Blocks.REDSTONE_BLOCK)
        );
        addcompressor(
                new ItemStack(Items.BLAZE_POWDER, 5),
                new ItemStack(Items.BLAZE_ROD)
        );
        addcompressor(
                new ItemStack(Items.BRICK, 4),
                new ItemStack(Blocks.BRICKS)
        );
        addcompressor(
                IUItem.fluidCell.getItem(),
                ModUtils.getCellFromFluid(FluidName.fluidair.getInstance().get())
        );

        addcompressor(
                "c:smalldust/Gold",
                9,
                "c:dusts/Gold"
        );
        addcompressor(
                "c:plates/Bronze",
                9,
                "c:plateDense/Bronze"
        );

        addcompressor(
                "c:plates/Steel",
                9,
                "c:plateDense/Steel"
        );
        addcompressor(
                "c:plates/Lead",
                9,
                "c:plateDense/Lead"
        );

        addcompressor(
                new ItemStack(Items.LAPIS_LAZULI, 9),
                new ItemStack(Blocks.LAPIS_BLOCK)
        );
        addcompressor(
                new ItemStack(Blocks.ICE, 2),
                new ItemStack(Blocks.PACKED_ICE)
        );
        addcompressor(
                "c:plates/Iron",
                9,
                "c:plateDense/Iron"
        );

        addcompressor(
                IUItem.mixedMetalIngot,
                IUItem.advancedAlloy
        );
        addcompressor(
                "c:smalldust/Tin",
                9,
                "c:dusts/Tin"
        );
        addcompressor(
                "c:smalldust/Copper",
                9,
                "c:dusts/Copper"
        );
        addcompressor(
                "c:plates/Obsidian",
                9,
                "c:plateDense/Obsidian"
        );
        addcompressor(
                "c:dusts/Lapis",
                9,
                "c:plateDense/Lapis"
        );
        addcompressor(
                "c:ingots/Steel",
                9,
                "c:storage_blocks/Steel"
        );
        addcompressor(
                "c:ingots/Tin",
                9,
                "c:storage_blocks/Tin"
        );
        addcompressor(
                IUItem.smallPlutonium,
                9,
                IUItem.Plutonium
        );
        addcompressor(
                "c:ingots/Lead",
                9,
                "c:storage_blocks/Lead"
        );
        addcompressor(
                "c:ingots/Gold",
                9,
                "c:storage_blocks/Gold"
        );

        addcompressor(
                "c:dusts/Obsidian",
                1,
                "c:plates/Obsidian"
        );
        addcompressor(
                "c:ingots/Copper",
                9,
                "c:storage_blocks/Copper"
        );
        addcompressor(
                new ItemStack(Items.CLAY_BALL),
                4,
                new ItemStack(Blocks.CLAY)
        );
        addcompressor(
                "c:plates/Lapis",
                9,
                "c:plateDense/Lapis"
        );
        addcompressor(
                "c:plates/Tin",
                9,
                "c:plateDense/Tin"
        );
        addcompressor(
                "c:plates/Gold",
                9,
                "c:plateDense/Gold"
        );
        addcompressor(
                IUItem.energiumDust,
                9,
                new ItemStack(IUItem.energy_crystal.getItem())
        );
        addcompressor(
                new ItemStack(Items.GLOWSTONE_DUST),
                4,
                new ItemStack(Blocks.GLOWSTONE)
        );
        addcompressor(
                "c:ingots/Bronze",
                9,
                "c:storage_blocks/Bronze"
        );
        addcompressor(
                new ItemStack(Blocks.SNOW),
                1,
                new ItemStack(Blocks.ICE)
        );

        addcompressor(
                IUItem.carbonMesh,
                1,
                IUItem.carbonPlate
        );
        addcompressor1(
                CropNetwork.instance.getCrop(0).getStack(),
                new ItemStack(Items.WHEAT_SEEDS)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(17).getStack(),
                CropNetwork.instance.getCrop(17).getDrop().get(0)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(1).getStack(),
                new ItemStack(Items.SUGAR_CANE)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(4).getStack(),
                CropNetwork.instance.getCrop(4).getDrop().get(0)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(81).getStack(),
                CropNetwork.instance.getCrop(81).getDrop().get(0)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(5).getStack(),
                CropNetwork.instance.getCrop(5).getDrop().get(0)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(6).getStack(),
                CropNetwork.instance.getCrop(6).getDrop().get(0)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(7).getStack(),
                CropNetwork.instance.getCrop(7).getDrop().get(0)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(8).getStack(),
                CropNetwork.instance.getCrop(8).getDrop().get(0)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(9).getStack(),
                CropNetwork.instance.getCrop(9).getDrop().get(0)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(10).getStack(),
                CropNetwork.instance.getCrop(10).getDrop().get(0)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(11).getStack(),
                CropNetwork.instance.getCrop(11).getDrop().get(0)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(12).getStack(),
                CropNetwork.instance.getCrop(12).getDrop().get(0)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(13).getStack(),
                CropNetwork.instance.getCrop(13).getDrop().get(0)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(14).getStack(),
                CropNetwork.instance.getCrop(14).getDrop().get(0)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(15).getStack(),
                CropNetwork.instance.getCrop(15).getDrop().get(0)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(18).getStack(),
                CropNetwork.instance.getCrop(18).getDrop().get(0)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(19).getStack(),
                CropNetwork.instance.getCrop(19).getDrop().get(0)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(23).getStack(),
                CropNetwork.instance.getCrop(23).getDrop().get(0)
        );
        addcompressor1(
                CropNetwork.instance.getCrop(24).getStack(),
                CropNetwork.instance.getCrop(24).getDrop().get(0)
        );

        addcompressor("c:storage_blocks/adamantium", 1, "c:doubleplate/adamantium");
        addcompressor("c:storage_blocks/bloodstone", 1, "c:doubleplate/bloodstone");
        addcompressor("c:storage_blocks/draconid", 1, "c:doubleplate/draconid");
        addcompressor("c:storage_blocks/meteoric", 1, "c:doubleplate/meteoric");
        addcompressor("c:storage_blocks/mithril", 1, "c:doubleplate/mithril");
        addcompressor("c:storage_blocks/orichalcum", 1, "c:doubleplate/orichalcum");
    }

    public static void addcompressor(Item input, int n, Item output) {
        ItemStack input2 = new ItemStack(input, n);
        final IInputHandler input1 = Recipes.inputFactory;
        com.denfop.api.Recipes.recipes.addRecipe(
                "compressor",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input2)
                        ),
                        new RecipeOutput(null, new ItemStack(output))
                )
        );
    }

    public static void addcompressor1(ItemStack output, ItemStack input) {
        final IInputHandler input1 = Recipes.inputFactory;
        com.denfop.api.Recipes.recipes.addRecipe(
                "compressor",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input)
                        ),
                        new RecipeOutput(null, output)
                )
        );
    }

    public static void addcompressor(ItemStack input, int n, ItemStack output) {
        input = input.copy();
        input.setCount(n);
        final IInputHandler input1 = Recipes.inputFactory;
        com.denfop.api.Recipes.recipes.addRecipe(
                "compressor",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input)
                        ),
                        new RecipeOutput(null, output)
                )
        );
    }

    public static void addcompressor(String input, int n, ItemStack output) {
        final IInputHandler input1 = Recipes.inputFactory;
        com.denfop.api.Recipes.recipes.addRecipe(
                "compressor",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input, n)
                        ),
                        new RecipeOutput(null, output)
                )
        );
    }

    public static void addcompressor(String input, int n, String output) {
        final IInputHandler input1 = Recipes.inputFactory;
        com.denfop.api.Recipes.recipes.addRecipe(
                "compressor",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input, n)
                        ),
                        new RecipeOutput(null, input1.getInput(output))
                )
        );
    }

    public static void addcompressor(ItemStack input, ItemStack output) {
        final IInputHandler input1 = Recipes.inputFactory;
        com.denfop.api.Recipes.recipes.addRecipe(
                "compressor",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input)
                        ),
                        new RecipeOutput(null, output)
                )
        );
    }

    public static void addcompressor(Item input, Item output) {
        final IInputHandler input1 = Recipes.inputFactory;
        com.denfop.api.Recipes.recipes.addRecipe(
                "compressor",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input)
                        ),
                        new RecipeOutput(null, new ItemStack(output))
                )
        );
    }

    public static void addcompressor(Item input, ItemStack output) {
        final IInputHandler input1 = Recipes.inputFactory;
        com.denfop.api.Recipes.recipes.addRecipe(
                "compressor",
                new BaseMachineRecipe(
                        new Input(
                                input1.getInput(input)
                        ),
                        new RecipeOutput(null, output)
                )
        );
    }
}
