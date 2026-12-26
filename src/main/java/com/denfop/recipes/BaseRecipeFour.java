package com.denfop.recipes;

import com.denfop.IUItem;
import com.denfop.api.Recipes;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.blockentity.mechanism.BlockEntityGenerationMicrochip;
import com.denfop.blocks.BlockRaws;
import com.denfop.blocks.TileBlockCreator;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.blocks.mechanism.BlockImpSolarEnergyEntity;
import com.denfop.blocks.mechanism.BlockSteamTurbineEntity;
import com.denfop.blocks.mechanism.BlockStorageSystemEntity;
import com.denfop.items.resource.ItemRawMetals;
import com.denfop.utils.ModUtils;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.fml.ModList;

import static com.denfop.register.RegisterOreDictionary.spaceElementList;

public class BaseRecipeFour {
    public static Item DEFAULT_SENSOR;

    public static Item ADV_SENSOR;

    public static Item IMP_SENSOR;

    public static Item PER_SENSOR;
    public static Item PHOTON_SENSOR;

    public static ItemStack getBlockStack(MultiBlockEntity block) {
        return TileBlockCreator.instance.get(block.getIDBlock()).getItemStack();
    }

    public static void init() {
        DEFAULT_SENSOR = IUItem.crafting_elements.getItemFromMeta(21);

        ADV_SENSOR = IUItem.crafting_elements.getItemFromMeta(25);

        IMP_SENSOR = IUItem.crafting_elements.getItemFromMeta(23);

        PER_SENSOR = IUItem.crafting_elements.getItemFromMeta(24);

        PHOTON_SENSOR = IUItem.crafting_elements.getItemFromMeta(620);
        Recipes.recipe.addRecipe(
                ModUtils.setSize(getBlockStack(BlockSteamTurbineEntity.steam_turbine_imp_pressure), 1), "DCD",
                "BAB",
                "FEF",

                ('A'), getBlockStack(BlockSteamTurbineEntity.steam_turbine_adv_pressure),

                ('B'), "forge:plates/Draconid",

                ('C'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 77),

                ('D'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 373),

                ('E'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 372),

                ('F'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 563)

        );
        Recipes.recipe.addRecipe(ModUtils.setSize(getBlockStack(BlockSteamTurbineEntity.steam_turbine_per_pressure),
                1), "DCD", "BAB",
                "FEF",

                ('A'), getBlockStack(BlockSteamTurbineEntity.steam_turbine_imp_pressure),

                ('B'), "forge:plates/Woods",

                ('C'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 102),

                ('D'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 402),

                ('E'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 398),

                ('F'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 585)

        );

        Recipes.recipe.addRecipe(ModUtils.setSize(getBlockStack(BlockSteamTurbineEntity.steam_turbine_exchanger),
                1), "DCD", "BAB",
                "FEF",

                ('A'), getBlockStack(BlockSteamTurbineEntity.steam_turbine_casing),

                ('B'), "forge:plates/Neodymium",

                ('C'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 39),

                ('D'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 414),

                ('E'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 582),

                ('F'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 581)

        );
        Recipes.recipe.addRecipe(ModUtils.setSize(getBlockStack(BlockSteamTurbineEntity.steam_turbine_adv_exchanger),
                1), "DCD", "BAB",
                "FEF",

                ('A'), getBlockStack(BlockSteamTurbineEntity.steam_turbine_exchanger),

                ('B'), "forge:plates/MolybdenumSteel",

                ('C'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 15),

                ('D'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 426),

                ('E'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 599),

                ('F'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 579)

        );
        Recipes.recipe.addRecipe(ModUtils.setSize(getBlockStack(BlockSteamTurbineEntity.steam_turbine_imp_exchanger),
                1), "DCD", "BAB",
                "FEF",

                ('A'), getBlockStack(BlockSteamTurbineEntity.steam_turbine_adv_exchanger),

                ('B'), "forge:plates/Draconid",

                ('C'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 91),

                ('D'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 373),

                ('E'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 583),

                ('F'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 563)

        );
        Recipes.recipe.addRecipe(ModUtils.setSize(getBlockStack(BlockSteamTurbineEntity.steam_turbine_per_exchanger),
                1), "DCD", "BAB",
                "FEF",

                ('A'), getBlockStack(BlockSteamTurbineEntity.steam_turbine_imp_exchanger),

                ('B'), "forge:plates/Woods",

                ('C'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 115),

                ('D'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 402),

                ('E'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 597),

                ('F'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 585)

        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.bee_frame_template), "AAA", "ABA",
                "AAA",

                ('A'), Items.STICK,

                ('B'), "planks"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.adv_bee_frame_template), "AAA", "ABA",
                "AAA",

                ('A'), ItemStackHelper.fromData(IUItem.wax_stick),

                ('B'), "planks"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.imp_bee_frame_template), "AAA", "ABA",
                "AAA",

                ('A'), ItemStackHelper.fromData(IUItem.polished_stick),

                ('B'), "planks"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 0), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Polonium",

                ('B'), IUItem.bee_frame_template,
                'C', "forge:plates/vanadium",
                'D', "forge:casings/Copper"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 1), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Polonium",

                ('B'), IUItem.adv_bee_frame_template,
                'C', "forge:plates/vanadium",
                'D', "forge:casings/Copper"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 2), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Polonium",

                ('B'), IUItem.imp_bee_frame_template,
                'C', "forge:plates/vanadium",
                'D', "forge:casings/Copper"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 9), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Spinel",

                ('B'), IUItem.bee_frame_template,
                'C', "forge:plates/Obsidian",
                'D', "forge:casings/Cobalt"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 10), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Spinel",

                ('B'), IUItem.adv_bee_frame_template,
                'C', "forge:plates/Obsidian",
                'D', "forge:casings/Cobalt"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 11), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Spinel",

                ('B'), IUItem.imp_bee_frame_template,
                'C', "forge:plates/Obsidian",
                'D', "forge:casings/Cobalt"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 15), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Molybdenum",

                ('B'), IUItem.bee_frame_template,
                'C', "forge:plates/Tantalum",
                'D', "forge:casings/Silver"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 16), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Molybdenum",

                ('B'), IUItem.adv_bee_frame_template,
                'C', "forge:plates/Tantalum",
                'D', "forge:casings/Silver"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 17), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Molybdenum",

                ('B'), IUItem.imp_bee_frame_template,
                'C', "forge:plates/Tantalum",
                'D', "forge:casings/Silver"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 12), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Barium",

                ('B'), IUItem.bee_frame_template,
                'C', "forge:plates/Gadolinium",
                'D', "forge:casings/vanadium"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 13), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Barium",

                ('B'), IUItem.adv_bee_frame_template,
                'C', "forge:plates/Gadolinium",
                'D', "forge:casings/vanadium"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 14), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Barium",

                ('B'), IUItem.imp_bee_frame_template,
                'C', "forge:plates/Gadolinium",
                'D', "forge:casings/vanadium"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 18), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Gallium",

                ('B'), IUItem.bee_frame_template,
                'C', "forge:plates/Lead",
                'D', "forge:casings/Aluminium"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 19), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Gallium",

                ('B'), IUItem.adv_bee_frame_template,
                'C', "forge:plates/Lead",
                'D', "forge:casings/Aluminium"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 20), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Gallium",

                ('B'), IUItem.imp_bee_frame_template,
                'C', "forge:plates/Lead",
                'D', "forge:casings/Aluminium"
        );

        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 21), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Germanium",

                ('B'), IUItem.bee_frame_template,
                'C', "forge:plates/Iron",
                'D', "forge:casings/Bronze"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 22), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Germanium",

                ('B'), IUItem.adv_bee_frame_template,
                'C', "forge:plates/Iron",
                'D', "forge:casings/Bronze"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 23), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Germanium",

                ('B'), IUItem.imp_bee_frame_template,
                'C', "forge:plates/Iron",
                'D', "forge:casings/Bronze"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 3), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Muntsa",

                ('B'), IUItem.bee_frame_template,
                'C', "forge:plates/Osmium",
                'D', "forge:casings/Gold"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 4), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Muntsa",

                ('B'), IUItem.adv_bee_frame_template,
                'C', "forge:plates/Osmium",
                'D', "forge:casings/Gold"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 5), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Muntsa",

                ('B'), IUItem.imp_bee_frame_template,
                'C', "forge:plates/Osmium",
                'D', "forge:casings/Gold"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 6), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Aluminumbronze",

                ('B'), IUItem.bee_frame_template,
                'C', "forge:plates/Mithril",
                'D', "forge:casings/Yttrium"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 7), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Aluminumbronze",

                ('B'), IUItem.adv_bee_frame_template,
                'C', "forge:plates/Mithril",
                'D', "forge:casings/Yttrium"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.frame, 1, 8), "CDC", "ABA",
                " D ",

                ('A'), "forge:gears/Aluminumbronze",

                ('B'), IUItem.imp_bee_frame_template,
                'C', "forge:plates/Mithril",
                'D', "forge:casings/Yttrium"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.double_molecular), " B ", "CAC",
                " B ",

                ('A'), IUItem.module_schedule,

                ('B'), "forge:plates/Woods",

                ('C'), "forge:plates/Bloodstone"

        );

        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.quad_molecular), " B ", "CAC",
                " B ",

                ('A'), IUItem.module_schedule,

                ('B'), "forge:plates/Permalloy",

                ('C'), "forge:plates/Draconid"

        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.booze_mug), "AA ", "AAB",
                "AA ",

                ('A'), "planks"
                , 'B', Items.STICK

        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.nightpipes), " B ", "CAC",
                " B ",

                ('A'), IUItem.scable
                , 'B', "forge:plates/Mithril", 'C', IUItem.synthetic_rubber

        );
        Recipes.recipe.addRecipe(getBlockStack(BlockBaseMachine3Entity.night_transformer), " C ", "DAE",
                " B ",

                ('A'), getBlockStack(BlockImpSolarEnergyEntity.imp_se_gen)
                , 'B', IUItem.imp_motors_with_improved_bearings_,
                'C', IUItem.advancedMachine,
                'D', ItemStackHelper.fromData(IUItem.crafting_elements, 1, 30),
                'E', ItemStackHelper.fromData(IUItem.crafting_elements, 1, 68)

        );
        Recipes.recipe.addRecipe(getBlockStack(BlockBaseMachine3Entity.night_converter), "DCD", " A ",
                "DBD",

                ('A'), getBlockStack(BlockBaseMachine3Entity.moon_spotter)
                , 'B', IUItem.imp_motors_with_improved_bearings_,
                'C', IUItem.advancedMachine,
                'D', "forge:plates/Permalloy"

        );
        Recipes.recipe.addRecipe(getBlockStack(BlockBaseMachine3Entity.peat_generator), " C ", " A ",
                " B ",
                ('A'), getBlockStack(BlockBaseMachine3Entity.steam_peat_generator)
                , 'B', IUItem.motors_with_improved_bearings_,
                'C', IUItem.advancedMachine
        );
        Recipes.recipe.addRecipe(IUItem.relocator, "ABA", "BCB",
                "ABA",
                ('A'), IUItem.iridiumPlate
                , 'B', Items.ENDER_PEARL,
                'C', getBlockStack(BlockBaseMachine3Entity.teleporter_iu)
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.adv_cokeoven, 1, 0), " A ", "CBC",
                " A ",
                ('A'), "forge:plates/BerylliumBronze"
                , 'B', ItemStackHelper.fromData(IUItem.cokeoven, 1, 0),
                'C', "forge:plates/Permalloy"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.adv_cokeoven, 1, 1), " A ", "CBC",
                " A ",
                ('A'), "forge:plates/BerylliumBronze"
                , 'B', ItemStackHelper.fromData(IUItem.cokeoven, 1, 1),
                'C', "forge:plates/Permalloy"
        );

        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.adv_cokeoven, 1, 2), " A ", "CBC",
                " A ",
                ('A'), "forge:plates/BerylliumBronze"
                , 'B', ItemStackHelper.fromData(IUItem.cokeoven, 1, 2),
                'C', "forge:plates/Permalloy"
        );

        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.adv_cokeoven, 1, 3), " A ", "CBC",
                " A ",
                ('A'), "forge:plates/BerylliumBronze"
                , 'B', ItemStackHelper.fromData(IUItem.cokeoven, 1, 3),
                'C', "forge:plates/Permalloy"
        );

        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.adv_cokeoven, 1, 4), " A ", "CBC",
                " A ",
                ('A'), "forge:plates/BerylliumBronze"
                , 'B', ItemStackHelper.fromData(IUItem.cokeoven, 1, 4),
                'C', "forge:plates/Permalloy"
        );

        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.adv_cokeoven, 1, 5), " A ", "CBC",
                " A ",
                ('A'), "forge:plates/BerylliumBronze"
                , 'B', ItemStackHelper.fromData(IUItem.cokeoven, 1, 5),
                'C', "forge:plates/Permalloy"
        );

        for (int i = 0; i < spaceElementList.size(); i++) {
            String s = spaceElementList.get(i);
            Recipes.recipe.addRecipe(IUItem.preciousblock.getItem(3 + i), "AAA", "AAA",
                    "AAA",
                    ('A'), "forge:ingots/" + s
            );
        }
        for (int i = 0; i < spaceElementList.size(); i++) {
            Recipes.recipe.addShapelessRecipe(
                    ModUtils.setSize(ItemStackHelper.fromData(IUItem.iuingot, 1, 43 + i), 9),
                    ItemStackHelper.fromData(IUItem.preciousblock, 1, 3 + i)
            );
        }

        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.lightning_rod, 1, 3), "A A", "A A",
                "A A",
                ('A'), "forge:plates/Steel"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.lightning_rod, 1, 4), "AAA", " A ",
                " A ",
                ('A'), "forge:plates/Steel"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.lightning_rod, 1, 1), " A ", "ABA",
                " A ",
                ('A'), "forge:casings/Steel", 'B', Blocks.BRICKS
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.lightning_rod, 1, 5), " A ", " A ",
                "ABA",
                ('A'), "forge:plates/Steel", 'B', ItemStackHelper.fromData(IUItem.lightning_rod, 1, 1)
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.lightning_rod, 1, 2), "ACA", "ACA",
                "CBC",
                ('A'), "forge:plates/Steel", 'B', ItemStackHelper.fromData(IUItem.lightning_rod, 1, 1), 'C',
                IUItem.charged_redstone
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.lightning_rod, 1, 0),
                "",
                "ACA",
                "DBD",
                ('A'),
                "forge:plates/Steel",
                'B',
                ItemStackHelper.fromData(IUItem.lightning_rod, 1, 1),
                'C',
                BlockEntityGenerationMicrochip.getLevelCircuit(IUItem.advancedCircuit, 3),
                'D',
                ItemStackHelper.fromData(IUItem.crafting_elements, 1, 356)
        );
        Recipes.recipe.addRecipe(getBlockStack(BlockBaseMachine3Entity.ampere_storage), " A ", " B ",
                " C ",
                ('A'), IUItem.reBattery, 'B', IUItem.advancedMachine,
                'C', ItemStackHelper.fromData(IUItem.crafting_elements, 1,
                        276
                )
        );
        Recipes.recipe.addRecipe(getBlockStack(BlockBaseMachine3Entity.gen_bio), "   ", "ABD",
                " C ",
                ('A'), ItemStackHelper.fromData(IUItem.crafting_elements, 1,
                        27
                ), 'B', IUItem.machine,
                'C', ItemStackHelper.fromData(IUItem.crafting_elements, 1,
                        276
                ), 'D', ItemStackHelper.fromData(IUItem.crafting_elements, 1,
                        64
                )
        );
        Recipes.recipe.addRecipe(getBlockStack(BlockBaseMachine3Entity.bio_generator), " A ", " B ",
                " C ",
                ('A'), getBlockStack(BlockBaseMachine3Entity.steam_bio_generator), 'B', IUItem.machine,
                'C', ItemStackHelper.fromData(IUItem.crafting_elements, 1,
                        276
                ), 'D', ItemStackHelper.fromData(IUItem.crafting_elements, 1,
                        64
                )
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.amperepipes), "   ", "ABA",
                "   ",
                ('A'), "forge:plates/Platinum", 'B', IUItem.copperCableItem
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.tomeResearch), "   ", "ABA",
                " C ",
                ('A'), "forge:plates/Meteoric", 'B', Items.BOOK, 'C', "forge:gems/Ruby"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.pollutionDevice), "AAA", "ABA",
                " C ",
                ('A'), "forge:plates/Iron", 'B', BlockEntityGenerationMicrochip.getLevelCircuit(IUItem.electronicCircuit,
                2), 'C', "forge:ingots/Uranium"
        );

        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.ruby_axe), "AA", "AB ",
                " B ",
                ('A'), "forge:gems/Ruby", 'B', Items.STICK
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.sapphire_axe), "AA", "AB ",
                " B ",
                ('A'), "forge:gems/Sapphire", 'B', Items.STICK
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.topaz_axe), "AA", "AB ",
                " B ",
                ('A'), "forge:gems/Topaz", 'B', Items.STICK
        );

        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.ruby_pickaxe), "AAA", " B ",
                " B ",
                ('A'), "forge:gems/Ruby", 'B', Items.STICK
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.sapphire_pickaxe), "AAA", " B ",
                " B ",
                ('A'), "forge:gems/Sapphire", 'B', Items.STICK
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.topaz_pickaxe), "AAA", " B ",
                " B ",
                ('A'), "forge:gems/Topaz", 'B', Items.STICK
        );

        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.ruby_shovel), " A ", " B ",
                " B ",
                ('A'), "forge:gems/Ruby", 'B', Items.STICK
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.sapphire_shovel), " A ", " B ",
                " B ",
                ('A'), "forge:gems/Sapphire", 'B', Items.STICK
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.topaz_shovel), " A ", " B ",
                " B ",
                ('A'), "forge:gems/Topaz", 'B', Items.STICK
        );

        Recipes.recipe.addRecipe(getBlockStack(BlockBaseMachine3Entity.steam_generator), " A ", " B ",
                " C ",
                ('A'), getBlockStack(BlockBaseMachine3Entity.steam_converter), 'B', ItemStackHelper.fromData(IUItem.blockResource,
                1, 8),
                'C', ItemStackHelper.fromData(IUItem.crafting_elements, 1, 276)
        );
        Recipes.recipe.addShapelessRecipe(new ItemStack(IUItem.book.getItem()),
                Items.BOOK,
                Items.COPPER_INGOT
        );
        for (int i = 0; i < BlockRaws.Type.values().length; i++) {
            Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.rawsBlock.getItem(i), 1), "AAA", "AAA",
                    "AAA",

                    ('A'), "forge:raw_materials/" + BlockRaws.Type.values()[i].name()
            );
            for (int ii = 0; ii < ItemRawMetals.Types.values().length; ii++) {
                if (IUItem.rawMetals.getRegistryObject(ii) != null && IUItem.rawMetals.getStack(ii).getTags()[0].equals("forge:raw_materials/"
                        + BlockRaws.Type.values()[i].name())) {
                    Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.rawMetals.getStack(ii),
                            9), ItemStackHelper.fromData(IUItem.rawsBlock.getItem(i), 1));
                    break;
                }
            }
        }
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 4, 773),

                Items.CLAY_BALL, Items.CLAY_BALL, "forge:nuggets/spinel", "forge:nuggets/spinel",
                "forge:nuggets/yttrium", "forge:nuggets/yttrium", Blocks.SAND, Blocks.GRAVEL
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 4, 770),

                Items.CLAY_BALL, Items.CLAY_BALL, "forge:ingots/magnesium", "forge:ingots/magnesium", Blocks.SAND,
                Blocks.GRAVEL
        );
        Recipes.recipe.addRecipe(IUItem.pipette.getItem(1), "  A", "BA ",
                "CCB",
                ('A'), ItemStackHelper.fromData(IUItem.blockResource, 1, 13), 'B', "forge:plates/yttrium",
                'C', "forge:plates/spinel"
        );
        Recipes.recipe.addShapelessRecipe(ModUtils.setSize(IUItem.blockRubberWoods.getItem(0), 4), ItemStackHelper.fromData(IUItem
                .rubWood, 1));
        Recipes.recipe.addShapelessRecipe(ModUtils.setSize(IUItem.blockRubberWoods.getItem(1), 4), ItemStackHelper.fromData(IUItem
                .swampRubWood, 1));
        Recipes.recipe.addShapelessRecipe(ModUtils.setSize(IUItem.blockRubberWoods.getItem(2), 4), ItemStackHelper.fromData(IUItem
                .tropicalRubWood, 1));

        Recipes.recipe.addRecipe(IUItem.smallFluidCell.getItem(1), " A ", "ABA",
                " A ",
                ('A'), "forge:casings/copper", 'B', Blocks.GLASS_PANE
        );
        Recipes.recipe.addRecipe(IUItem.reinforcedFluidCell.getItem(1), " A ", "ABA",
                " A ",
                ('A'), "forge:casings/tungsten", 'B', Blocks.GLASS_PANE
        );
        Recipes.recipe.addRecipe(IUItem.latexPipette, "  A", "DB ",
                "CD ",
                ('A'), "forge:casings/steel", 'B', Blocks.GLASS_PANE, 'C', IUItem.treetap, 'D', "forge:casings/cobalt"
        );
        Recipes.recipe.addRecipe(getBlockStack(BlockBaseMachine3Entity.auto_latex_collector), "A  ", "CBC",
                "CCC",
                ('A'), "planks", 'B', IUItem.latexPipette.getItem(), 'C', "terracotta"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 2, 21), "ABA", "D D", "BBB",
                ('A'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 42),('B'), "forge:casings/osmiridium",
                'D', ItemStackHelper.fromData(IUItem.crafting_elements, 1, 650)
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 2, 21), "CCC", "DAD", "BBB",
                ('A'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 42),('B'), "forge:casings/osmiridium",
                'D', ItemStackHelper.fromData(IUItem.crafting_elements, 1, 650), 'C', "forge:casings/adamantium"
        );
        if (ModList.get().isLoaded("powerutils")) {
            RecipesPowerUtils.register();
        }
        if (ModList.get().isLoaded("simplyquarries")) {
            RecipeSimplyQuarries.register();
        }
        if (ModList.get().isLoaded("quantumgenerators")) {
            RecipeQuantumGenerators.register();
        }
        if (ModList.get().isLoaded("wateringcan")) {
            RecipeWateringCan.register();
        }
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.rawMetals.getStack(36), 9), ItemStackHelper.fromData(IUItem
                .rawsBlock.getItem(30), 1));
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.rawMetals.getStack(37), 9), ItemStackHelper.fromData(IUItem
                .rawsBlock.getItem(31), 1));
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.rawMetals.getStack(38), 9), ItemStackHelper.fromData(IUItem
                .rawsBlock.getItem(32), 1));
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.rawMetals.getStack(39), 9), ItemStackHelper.fromData(IUItem
                .rawsBlock.getItem(33), 1));

        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 1, 775), " A ", "ABA",
                " A ",
                ('A'), "forge:plates/hafnium",('B'), Items.REDSTONE
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 1, 774), " A ", "ABA",
                " A ",
                ('A'), "forge:plates/osmium",('B'), Items.REDSTONE
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 1, 776), "CAC", "ABA",
                "CAC",
                ('A'), "forge:casings/niobiumtitanium",('B'), IUItem.charged_quartz.getItem(), 'C', "forge:casings/invar"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 1, 777), "A A", "BDB",
                "ABA",
                ('A'), "forge:casings/thallium",('B'), ItemStackHelper.fromData(IUItem.crafting_elements, 1,
                776), 'D', "forge:plates/tantalum"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 1, 778), "A A", "BDB",
                "ABA",
                ('A'), "forge:casings/electrum",('B'), ItemStackHelper.fromData(IUItem.crafting_elements, 1,
                777), 'D', "forge:plates/barium"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 1, 779), "A A", "BDB",
                "ABA",
                ('A'), "forge:casings/strontium",('B'), ItemStackHelper.fromData(IUItem.crafting_elements,
                1, 778), 'D', "forge:plates/gadolinium"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 1, 780), "A A", "BDB",
                "ABA",
                ('A'), "forge:casings/adamantium",('B'), ItemStackHelper.fromData(IUItem.crafting_elements,
                1, 779), 'D', "forge:plates/redbrass"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 1, 781), "A A", "BDB",
                "ABA",
                ('A'), "forge:casings/aluminiumlithium",('B'), ItemStackHelper.fromData(IUItem.crafting_elements,
                1, 780), 'D', "forge:plates/hafniumboride"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 1, 782), "A A", "BDB",
                "ABA",
                ('A'), "forge:casings/stellite",('B'), ItemStackHelper.fromData(IUItem.crafting_elements, 1,
                781), 'D', "forge:plates/bloodstone"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 1, 783), "ACA", "BDB",
                "ABA",
                ('A'), "forge:plates/hafniumcarbide",('B'), ItemStackHelper.fromData(IUItem.crafting_elements,
                1, 782), 'D', "forge:plates/cobaltchrome",
                'C', "forge:plates/orichalcum"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 1, 784), "ACA", "BDB",
                "ABA",
                ('A'), "forge:plates/berylliumbronze",('B'), ItemStackHelper.fromData(IUItem.crafting_elements,
                1, 783), 'D', "forge:plates/mithril",
                'C', "forge:plates/superalloyhaynes"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 1, 785), "ACA", "BDB",
                "ABA",
                ('A'), "forge:plates/inconel",('B'), ItemStackHelper.fromData(IUItem.crafting_elements, 1,
                784), 'D', "forge:plates/alcled",
                'C', "forge:plates/arsenic"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 1, 786), "ACA", "BDB",
                "ABA",
                ('A'), "forge:plates/nimonic",('B'), ItemStackHelper.fromData(IUItem.crafting_elements, 1,
                785), 'D', "forge:plates/superalloyrene",
                'C', "forge:plates/vitalium"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 1, 787), "ACA", "DDD",
                "ABA",
                ('A'), "forge:plates/permalloy",('B'), ItemStackHelper.fromData(IUItem.crafting_elements, 1,
                786), 'D', "forge:plates/draconid",
                'C', "forge:plates/molybdenumsteel"
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.fluidCell1000)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 774)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 776)
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.fluidCell4000)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 774)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 777)
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.fluidCell16000)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 774)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 778)
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.fluidCell64000)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 774)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 779)
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.fluidCell256000)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 774)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 780)
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.fluidCell1024000)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 774)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 781)
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.itemCell1000)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 775)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 776)
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.itemCell4000)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 775)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 777)
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.itemCell16000)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 775)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 778)
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.itemCell64000)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 775)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 779)
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.itemCell256000)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 775)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 780)
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.itemCell1024000)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 775)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 781)
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.itemCell4096000)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 775)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 782)
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.itemCell16384000)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 775)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 783)
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.itemCell65536000)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 775)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 784)
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.itemCell262144000)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 775)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 785)
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.itemCell1048576000)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 775)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 786)
        );
        Recipes.recipe.addShapelessRecipe(ItemStackHelper.fromData(IUItem.itemCell2097152000)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 775)
                , ItemStackHelper.fromData(IUItem.crafting_elements, 1, 787)
        );

        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.controller), "ABA", "BCB", "ADA",
                ('A'), "forge:plates/hafnium",('B'), ItemStackHelper.fromData(IUItem.charged_redstone), 'D',
                BlockEntityGenerationMicrochip.getLevelCircuit(IUItem.electronicCircuit, 1),
                'C', IUItem.machine
        );
        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.storage_cells), "ABA", "ECE", "ADA",
                ('A'), "forge:plates/hafnium",('B'), ItemStackHelper.fromData(IUItem.charged_redstone), 'D',
                BlockEntityGenerationMicrochip.getLevelCircuit(IUItem.electronicCircuit, 1),
                'C', IUItem.machine, 'E', "forge:gears/gadolinium"
        );
        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.monitor), "ABA", "ECE", "ADA",
                ('A'), "forge:plates/hafnium",('B'), ItemStackHelper.fromData(IUItem.charged_redstone), 'D',
                ItemStackHelper.fromData(IUItem.crafting_elements, 1, 42),
                'C', IUItem.machine, 'E', "forge:gears/gadolinium"
        );

        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.fluid_monitor), "ABA", "ECE", "ADA",
                ('A'), "forge:plates/hafnium",('B'), ItemStackHelper.fromData(IUItem.charged_redstone), 'D',
                ItemStackHelper.fromData(IUItem.crafting_elements, 1, 42),
                'C', IUItem.machine, 'E', "forge:gears/niobiumtitanium"
        );

        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.pattern_monitor), "ABA", "ECE", "ADA",
                ('A'), "forge:plates/hafnium",('B'), ItemStackHelper.fromData(IUItem.patternStack), 'D', ItemStackHelper
                .fromData(IUItem.crafting_elements, 1, 42),
                'C', IUItem.machine, 'E', "forge:gears/cobaltchrome"
        );

        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.pressure_pipes, 6), "BBB", "AAA", "BBB",
                'A', "forge:plates/titanium", 'B', "forge:casings/steel"
        );
        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.craft_monitor), " A ", "BCB", " D ",
                'A', Items.CRAFTING_TABLE, 'B', "forge:plates/hafnium",
                'C', getBlockStack(BlockStorageSystemEntity.monitor),
                'D', ItemStackHelper.fromData(IUItem.crafting_elements, 1, 42)
        );

        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.quantity_monitor), " A ", "BCB", " D ",
                'A', Items.REDSTONE, 'B', "forge:plates/hafnium", 'C', getBlockStack(BlockStorageSystemEntity.monitor),
                'D', ItemStackHelper.fromData(IUItem.crafting_elements, 1, 42));
        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.crafting_status_monitor), " A ", "BCB",
                " D ",
                'A', Items.REDSTONE, 'B', "forge:plates/hafnium", 'C', getBlockStack(BlockStorageSystemEntity.autocraft_monitor),
                'D', ItemStackHelper.fromData(IUItem.crafting_elements, 1, 42));

        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.autocraft_monitor), "ABA", "ECE", "ADA",
                ('A'), "forge:plates/hafnium",('B'), ItemStackHelper.fromData(IUItem.plastic_plate), 'D', ItemStackHelper
                .fromData(IUItem.crafting_elements, 1, 42),
                'C', IUItem.machine, 'E', "forge:gears/alumel"
        );

        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.storagepipes, 8), "AAA", "BCB", "AAA",
                ('A'), "wool",('B'), "forge:casings/neodymium", 'C', ItemStackHelper.fromData(IUItem.charged_redstone)
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.patternStack, 2), " A ", "ABA", "AAA",
                ('A'), "forge:casings/hafnium",('B'), "forge:casings/iron"
        );
        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.interface_workbench), "ABA", "BCB",
                "ADA",
                ('A'), "forge:plates/hafnium",('B'), ItemStackHelper.fromData(IUItem.charged_redstone), 'D',
                ItemStackHelper.fromData(IUItem.patternStack, 1),
                'C', IUItem.machine
        );
        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.interface_entity), "ADA", "BCB", "ADA",
                ('A'), "forge:plates/hafnium",('B'), ItemStackHelper.fromData(IUItem.charged_redstone), 'D',
                ItemStackHelper.fromData(IUItem.patternStack, 1),
                'C', IUItem.machine
        );

        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.importbus), "ABA", " D ", "A A",
                ('A'), "forge:plates/hafnium",('B'), ItemStackHelper.fromData(IUItem.charged_redstone), 'D',
                IUItem.pullingUpgrade
        );
        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.fluid_importbus), "ABA", " D ", "A A",
                ('A'), "forge:plates/hafnium",('B'), ItemStackHelper.fromData(IUItem.charged_redstone), 'D',
                IUItem.fluidpullingUpgrade
        );
        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.exportbus), "ABA", " D ", "A A",
                ('A'), "forge:plates/hafnium",('B'), ItemStackHelper.fromData(IUItem.charged_redstone), 'D',
                IUItem.ejectorUpgrade
        );
        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.fluid_exportbus), "ABA", " D ", "A A",
                ('A'), "forge:plates/hafnium",('B'), ItemStackHelper.fromData(IUItem.charged_redstone), 'D',
                IUItem.fluidEjectorUpgrade
        );
        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.processor), "A A", "BCB", "ADA",
                ('A'), "forge:plates/hafnium",('B'), ItemStackHelper.fromData(IUItem.charged_redstone), 'D',
                BlockEntityGenerationMicrochip.getLevelCircuit(IUItem.advancedCircuit, 3),
                'C', IUItem.advancedMachine
        );
        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.adv_processor), "   ", "BCB", " D ",
                ('B'), ItemStackHelper.fromData(IUItem.charged_redstone), 'D', BlockEntityGenerationMicrochip.getLevelCircuit(IUItem
                .circuitNano, 5),
                'C', getBlockStack(BlockStorageSystemEntity.processor)
        );
        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.imp_processor), "   ", "BCB", " D ",
                ('B'), ItemStackHelper.fromData(IUItem.charged_redstone), 'D', BlockEntityGenerationMicrochip.getLevelCircuit(IUItem
                .cirsuitQuantum, 7),
                'C', getBlockStack(BlockStorageSystemEntity.adv_processor)
        );
        Recipes.recipe.addRecipe(getBlockStack(BlockStorageSystemEntity.per_processor), "   ", "BCB", " D ",
                ('B'), ItemStackHelper.fromData(IUItem.charged_redstone), 'D', BlockEntityGenerationMicrochip.getLevelCircuit(IUItem
                .circuitSpectral, 9),
                'C', getBlockStack(BlockStorageSystemEntity.imp_processor)
        );

        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.crafting_elements, 1, 443), "AAA", "AAA",
                "AAA",
                ('A'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 788)
        );
        Recipes.recipe.addRecipe(IUItem.coalDust, "AAA", "AAA", "AAA",
                ('A'), ItemStackHelper.fromData(IUItem.crafting_elements, 1, 789)
        );

        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.planetary_translocator, 1), " A ", "BDB",
                "BCB",
                ('A'), "forge:plates/bloodstone",('B'), "forge:plates/stellite", 'D', BlockEntityGenerationMicrochip.getLevelCircuit(IUItem
                .cirsuitQuantum, 8), 'C', "forge:plates/woods"
        );
        Recipes.recipe.addRecipe(ItemStackHelper.fromData(IUItem.terminalWireless, 1), " AA", "BCB", "BBB",
                ('A'), "forge:casings/mithril",('B'), "forge:plates/steel", 'C', ItemStackHelper.fromData(IUItem.frequency_transmitter,
                1)
        );
    }
}
