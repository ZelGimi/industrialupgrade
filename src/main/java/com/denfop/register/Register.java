package com.denfop.register;

import com.denfop.items.RepairMaterial;
import com.denfop.Constants;
import com.denfop.IUCore;
import com.denfop.IUItem;
import com.denfop.api.Recipes;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.api.crafting.BaseShapelessRecipe;
import com.denfop.api.crafting.BaseRecipe;
import com.denfop.api.recipe.CommonSerializer;
import com.denfop.api.recipe.IBaseRecipe;
import com.denfop.api.recipe.RecipeManager;
import com.denfop.api.space.rovers.enums.EnumRoversLevel;
import com.denfop.api.space.rovers.enums.EnumRoversLevelFluid;
import com.denfop.api.space.rovers.enums.EnumTypeRovers;
import com.denfop.api.storage.cell.CellInfo;
import com.denfop.api.upgrades.UpgradeRegistry;
import com.denfop.blockentity.base.BlockEntityInventory;
import com.denfop.blocks.*;
import com.denfop.blocks.blockitem.*;
import com.denfop.blocks.fluid.IUFluidType;
import com.denfop.blocks.mechanism.*;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.datacomponent.DataComponentsInit;
import com.denfop.dataregistry.*;
import com.denfop.effects.EffectsRegister;
import com.denfop.entity.EntityNuclearBombPrimed;
import com.denfop.entity.SmallBee;
import com.denfop.items.*;
import com.denfop.items.armour.*;
import com.denfop.items.armour.special.EnumSubTypeArmor;
import com.denfop.items.armour.special.EnumTypeArmor;
import com.denfop.items.armour.special.ItemSpecialArmor;
import com.denfop.items.bags.ItemEnergyBags;
import com.denfop.items.bags.ItemLeadBox;
import com.denfop.items.bee.ItemBeeAnalyzer;
import com.denfop.items.bee.ItemJarBees;
import com.denfop.items.book.ItemBook;
import com.denfop.items.creative.ItemCreativeBattery;
import com.denfop.items.creative.ItemCreativeTomeResearchSpace;
import com.denfop.items.crop.ItemAgriculturalAnalyzer;
import com.denfop.items.crop.ItemCrops;
import com.denfop.items.energy.*;
import com.denfop.items.energy.instruments.EnumTypeInstruments;
import com.denfop.items.energy.instruments.EnumVarietyInstruments;
import com.denfop.items.energy.instruments.ItemEnergyInstruments;
import com.denfop.items.genome.ItemBeeGenome;
import com.denfop.items.genome.ItemCropGenome;
import com.denfop.items.modules.ItemUpgradeModule;
import com.denfop.items.modules.*;
import com.denfop.items.panel.*;
import com.denfop.items.reactors.*;
import com.denfop.items.relocator.ItemRelocator;
import com.denfop.items.resource.*;
import com.denfop.items.resource.alloys.*;
import com.denfop.items.resource.preciousresources.ItemPreciousGem;
import com.denfop.items.space.*;
import com.denfop.items.storage.ItemCell;
import com.denfop.items.storage.ItemPattern;
import com.denfop.items.storage.ItemWirelessTerminal;
import com.denfop.items.upgradekit.ItemUpgradeKit;
import com.denfop.items.upgradekit.ItemUpgradeMachinesKit;
import com.denfop.items.upgradekit.ItemUpgradePanelKit;
import com.denfop.loot.AddFromLootTableModifier;
import com.denfop.network.DecoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.potion.IUPotion;
import com.denfop.recipe.IndustrialShapedRecipeSerializer;
import com.denfop.recipe.IndustrialShapelessRecipeSerializer;
import com.denfop.recipe.universalrecipe.*;
import com.denfop.sound.Sounds;
import com.denfop.villager.VillagerInit;
import com.mojang.serialization.MapCodec;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.awt.*;
import java.io.IOException;
import java.util.List;
import java.util.Map;


public class Register {


    public static DeferredRegister<PlacedFeature> PLACED_FEATURES = DeferredRegister.create(Registries.PLACED_FEATURE, IUCore.MODID);

    public static DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, IUCore.MODID);
    public static DeferredRegister<Block> BLOCKS = DeferredRegister.createBlocks(IUCore.MODID);


    public static DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, IUCore.MODID);

    public static DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, IUCore.MODID);
    public static DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, IUCore.MODID);
    public static DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, IUCore.MODID);
    public static DeferredRegister<MobEffect> MOB_EFFECT = DeferredRegister.create(Registries.MOB_EFFECT, IUCore.MODID);
    public static DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, IUCore.MODID);
    public static DeferredRegister<MenuType<?>> MENU_TYPE = DeferredRegister.create(Registries.MENU, IUCore.MODID);

    public static DeferredRegister<ConfiguredFeature<?, ?>> CONFIGURED_FEATURES = DeferredRegister.create(Registries.CONFIGURED_FEATURE, IUCore.MODID);

    public static DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZER = DeferredRegister.create(Registries.RECIPE_SERIALIZER, IUCore.MODID);
    public static DeferredRegister<RecipeType<?>> RECIPE_TYPE = DeferredRegister.create(Registries.RECIPE_TYPE, IUCore.MODID);

    public static DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, IUCore.MODID);
    public static DeferredRegister<DataComponentType<?>> DATA_COMPONENT_TYPE = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, IUCore.MODID);
    public static DeferredRegister<ParticleType<?>> PARTICLE_TYPE = DeferredRegister.create(Registries.PARTICLE_TYPE, IUCore.MODID);
    public static DeferredRegister<MapCodec<? extends IGlobalLootModifier>> GLOBAL_LOOT_MODIFIER_SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, Constants.MOD_ID);


    public static DeferredRegister<DamageType> DAMAGE_TYPE = DeferredRegister.create(Registries.DAMAGE_TYPE, IUCore.MODID);

    public static BaseFlowingFluid.Properties properties;
    public static DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, IUCore.MODID);
    public static DeferredHolder<MenuType<?>, MenuType<ContainerMenuBase<? extends CustomWorldContainer>>> containerBase;
    public static DeferredHolder<MenuType<?>, MenuType<ContainerMenuBase<? extends CustomWorldContainer>>> inventory_container;
    public static ArmorMaterial RUBY;
    public static ArmorMaterial SAPPHIRE;
    public static ArmorMaterial TOPAZ;
    public static ArmorMaterial HAZMAT;
    public static ArmorMaterial ENERGY_ITEM;
    public static ArmorMaterial BRONZE;

    public static DeferredHolder<RecipeSerializer<?>, RecipeSerializer<BaseRecipe>> RECIPE_SERIALIZER_SHAPED;

    public static DeferredHolder<RecipeType<?>, RecipeType<SpaceBodyRecipe>> BODY_RECIPE;
    public static DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SpaceBodyRecipe>> RECIPE_SERIALIZER_BODY_RECIPE;
    public static DeferredHolder<RecipeType<?>, RecipeType<SatelliteRecipe>> SATELLITE_RECIPE;
    public static DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SatelliteRecipe>> RECIPE_SERIALIZER_SATELLITE_RECIPE;
    public static DeferredHolder<RecipeType<?>, RecipeType<PlanetRecipe>> PLANET_RECIPE;
    public static DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PlanetRecipe>> RECIPE_SERIALIZER_PLANET_RECIPE;
    public static DeferredHolder<RecipeType<?>, RecipeType<StarRecipe>> STAR_RECIPE;
    public static DeferredHolder<RecipeSerializer<?>, RecipeSerializer<StarRecipe>> RECIPE_SERIALIZER_STAR_RECIPE;
    public static DeferredHolder<RecipeType<?>, RecipeType<SystemRecipe>> SYSTEM_RECIPE;
    public static DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SystemRecipe>> RECIPE_SERIALIZER_SYSTEM_RECIPE;
    public static DeferredHolder<RecipeType<?>, RecipeType<AsteroidRecipe>> ASTEROID_RECIPE;
    public static DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AsteroidRecipe>> RECIPE_SERIALIZER_ASTEROID_RECIPE;
    public static DeferredHolder<RecipeType<?>, RecipeType<ColonyRecipe>> COLONY_RECIPE;
    public static DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ColonyRecipe>> RECIPE_SERIALIZER_COLONY_RECIPE;
    public static DeferredRegister<PoiType> POI_TYPE = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, IUCore.MODID);
    public static DeferredRegister<VillagerProfession> VILLAGER_PROFESSIONS = DeferredRegister.create(Registries.VILLAGER_PROFESSION, IUCore.MODID);
    public static DeferredHolder<RecipeSerializer<?>, RecipeSerializer<BaseShapelessRecipe>> RECIPE_SERIALIZER_SHAPELESS;
    public static ItemStackInventory invent;


    public static void registerItemNames(ModifyDefaultComponentsEvent event) {

        setItemName(event, IUItem.magnet.getItem(), "iu.energy.magnet");
        setItemName(event, IUItem.impmagnet.getItem(), "iu.energy.impmagnet");
        setItemName(event, IUItem.efReader.getItem(), "iu.ef.reader");
        setItemName(event, IUItem.nanosaber.getItem(), "iu.nano_saber");
        setItemName(event, IUItem.book.getItem(), "iu.book.guide_book");
        setItemName(event, IUItem.pipette.getItem(), "iu.guide_quest_name.pipette");
        setItemName(event, IUItem.leadbox.getItem(), "item.lead_box");
        setItemName(event, IUItem.coolingsensor.getItem(), "iu.cooling_sensor");
        setItemName(event, IUItem.heatsensor.getItem(), "iu.heat_sensor");
        setItemName(event, IUItem.rocket.getItem(), "iu.rocket");
        setItemName(event, IUItem.adv_rocket.getItem(), "iu.adv_rocket");
        setItemName(event, IUItem.imp_rocket.getItem(), "iu.imp_rocket");
        setItemName(event, IUItem.per_rocket.getItem(), "iu.per_rocket");
        setItemName(event, IUItem.rover.getItem(), "iu.rover");
        setItemName(event, IUItem.adv_rover.getItem(), "iu.adv_rover");
        setItemName(event, IUItem.imp_rover.getItem(), "iu.imp_rover");
        setItemName(event, IUItem.per_rover.getItem(), "iu.per_rover");
        setItemName(event, IUItem.probe.getItem(), "iu.probe");
        setItemName(event, IUItem.adv_probe.getItem(), "iu.adv_probe");
        setItemName(event, IUItem.imp_probe.getItem(), "iu.imp_probe");
        setItemName(event, IUItem.per_probe.getItem(), "iu.per_probe");
        setItemName(event, IUItem.satellite.getItem(), "iu.satellite");
        setItemName(event, IUItem.adv_satellite.getItem(), "iu.adv_satellite");
        setItemName(event, IUItem.imp_satellite.getItem(), "iu.imp_satellite");
        setItemName(event, IUItem.per_satellite.getItem(), "iu.per_satellite");
        setItemName(event, IUItem.windmeter.getItem(), "item.wind_meter");
        setItemName(event, IUItem.crystalMemory.getItem(), "iu.crystal_memory");
        setItemName(event, IUItem.gasSensor.getItem(), "iu.tools.gas_sensor");
        setItemName(event, IUItem.facadeItem.getItem(), "iu.facadeitem");
        setItemName(event, IUItem.tomeResearch.getItem(), "iu.tome_research");
        setItemName(event, IUItem.planner.getItem(), "item.multiblock_planner");
        setItemName(event, IUItem.deplanner.getItem(), "item.multiblock_deplanner");
        setItemName(event, IUItem.pollutionDevice.getItem(), "iu.pollution_device");
        setItemName(event, IUItem.creativeTomeResearch.getItem(), "iu.creative_tome_research");
        setItemName(event, IUItem.agricultural_analyzer.getItem(), "item.agricultural_analyzer");
        setItemName(event, IUItem.bee_analyzer.getItem(), "item.bee_analyzer");
        setItemName(event, IUItem.frequency_transmitter.getItem(), "item.frequency_transmitter");
        setItemName(event, IUItem.terminalWireless.getItem(), "iu.wireless_terminal");
        setItemName(event, IUItem.impBatChargeCrystal.getItem(), "item.itemadvbatchargecrystal");
        setItemName(event, IUItem.perBatChargeCrystal.getItem(), "item.itembatchargecrystal");
        setItemName(event, IUItem.AdvlapotronCrystal.getItem(), "item.itembatlamacrystal");
        setItemName(event, IUItem.reBattery.getItem(), "item.re_battery");
        setItemName(event, IUItem.energy_crystal.getItem(), "item.energy_crystal");
        setItemName(event, IUItem.lapotron_crystal.getItem(), "item.lapotron_crystal");
        setItemName(event, IUItem.charging_re_battery.getItem(), "item.charging_re_battery");
        setItemName(event, IUItem.advanced_charging_re_battery.getItem(), "item.advanced_charging_re_battery");
        setItemName(event, IUItem.charging_energy_crystal.getItem(), "item.charging_energy_crystal");
        setItemName(event, IUItem.charging_lapotron_crystal.getItem(), "item.charging_lapotron_crystal");
        setItemName(event, IUItem.advBattery.getItem(), "item.advanced_re_battery");
        setItemName(event, IUItem.planetary_translocator.getItem(), "iu.space.planetary_translocator");
        registerRepairMaterials(event);
    }

    private static void registerRepairMaterials(ModifyDefaultComponentsEvent event) {
        RepairMaterial.RUBY.register(event, false,
                IUItem.ruby_pickaxe.getItem(), IUItem.ruby_axe.getItem(), IUItem.ruby_shovel.getItem(),
                IUItem.ruby_helmet.getItem(), IUItem.ruby_chestplate.getItem(), IUItem.ruby_leggings.getItem(),
                IUItem.ruby_boots.getItem());
        RepairMaterial.SAPPHIRE.register(event, false,
                IUItem.sapphire_pickaxe.getItem(), IUItem.sapphire_axe.getItem(), IUItem.sapphire_shovel.getItem(),
                IUItem.sapphire_helmet.getItem(), IUItem.sapphire_chestplate.getItem(), IUItem.sapphire_leggings.getItem(),
                IUItem.sapphire_boots.getItem());
        RepairMaterial.TOPAZ.register(event, false,
                IUItem.topaz_pickaxe.getItem(), IUItem.topaz_axe.getItem(), IUItem.topaz_shovel.getItem(),
                IUItem.topaz_helmet.getItem(), IUItem.topaz_chestplate.getItem(), IUItem.topaz_leggings.getItem(),
                IUItem.topaz_boots.getItem());
        RepairMaterial.BRONZE.register(event, false,
                IUItem.wrench.getItem(), IUItem.bronze_helmet.getItem(), IUItem.bronze_chestplate.getItem(),
                IUItem.bronze_leggings.getItem(), IUItem.bronze_boots.getItem());
        RepairMaterial.IRON_PLATE.register(event, false,
                IUItem.ironHammer.getItem(), IUItem.cutter.getItem());
        RepairMaterial.STEEL_PLATE.register(event, false,
                IUItem.steelHammer.getItem());
        RepairMaterial.IRON_INGOT.register(event, false,
                IUItem.ForgeHammer.getItem());
        RepairMaterial.OBSIDIAN_PLATE.register(event, false,
                IUItem.ObsidianForgeHammer.getItem());
        RepairMaterial.PROTECTIVE_FABRIC.register(event, true,
                IUItem.hazmat_helmet.getItem(), IUItem.hazmat_chestplate.getItem(), IUItem.hazmat_leggings.getItem(),
                IUItem.rubber_boots.getItem());
        RepairMaterial.RADIATION_FABRIC.register(event, true,
                IUItem.hazmathelmet.getItem(), IUItem.hazmatchest.getItem(), IUItem.hazmatleggins.getItem(),
                IUItem.hazmatboosts.getItem());
        RepairMaterial.CARBON_PLATE.register(event, true,
                IUItem.volcano_hazmat_helmet.getItem(), IUItem.volcano_hazmat_chestplate.getItem(), IUItem.volcano_hazmat_leggings.getItem(),
                IUItem.volcano_rubber_boots.getItem());
    }

    private static void setItemName(ModifyDefaultComponentsEvent event, Item item, String translationKey) {
        event.modify(item, components -> components.set(DataComponents.ITEM_NAME, Component.translatable(translationKey)));
    }

    public static void register() {
        registerRegistries();
        registerParticles();
        registerRecipes();
        registerTabs();
        registerArmorMaterials();
        registerContainerMenu();
        registerDataComponents();
        registerSounds();
        registerFluids();
        registerPotions();
        registerEntity();
        registerBlockEntity();
        registerItemBeforeBlocks();
        registerBlocks();
        registerItemAfterBlocks();
        registerVillagers();
        registerLootModifier();
    }

    private static void registerLootModifier() {

        AddFromLootTableModifier.ADD_FROM_LOOT_TABLE =
                GLOBAL_LOOT_MODIFIER_SERIALIZERS.register("add_from_loot_table", () -> AddFromLootTableModifier.CODEC);

    }

    private static void registerItemAfterBlocks() {
        IUItem.coolupgrade = new DataItem<>(ItemCoolingUpgrade.Types.class, ItemCoolingUpgrade.class);
        IUItem.autoheater = new DataSimpleItem<>(Identifier.tryBuild("", "autoheater"), key -> new IUItemBase(key, IUCore.ModuleTab));
        IUItem.upgrade_speed_creation = new DataSimpleItem<>(Identifier.tryBuild("", "upgrade_speed_creation"), key -> new IUItemBase(key, IUCore.ModuleTab));

        IUItem.treetap = new DataSimpleItem<>(Identifier.tryBuild("tools", "treetap"), ItemTreetap::new);

        IUItem.recipe_schedule = new DataSimpleItem<>(Identifier.tryBuild("", "recipe_schedule"), ItemRecipeSchedule::new);
        IUItem.magnet = new DataSimpleItem<>(Identifier.tryBuild("energy", "magnet"), key -> new ItemMagnet(key, 100000, 5000, 2, 7));
        IUItem.impmagnet = new DataSimpleItem<>(Identifier.tryBuild("energy", "impmagnet"), key -> new ItemMagnet(key, 200000, 7500, 3, 11));
        IUItem.electric_treetap = new DataSimpleItem<>(Identifier.tryBuild("energy", "electric_treetap"), ItemTreetapEnergy::new);
        IUItem.electric_wrench = new DataSimpleItem<>(Identifier.tryBuild("energy", "electric_wrench"), ItemToolWrenchEnergy::new);
        IUItem.electric_hoe = new DataSimpleItem<>(Identifier.tryBuild("energy", "electric_hoe"), ItemEnergyToolHoe::new);
        IUItem.wrench = new DataSimpleItem<>(Identifier.tryBuild("energy", "wrench"), ItemToolWrench::new);
        IUItem.windmeter = new DataSimpleItem<>(Identifier.tryBuild("energy", "wind_meter"), ItemWindMeter::new);
        IUItem.itemiu = new DataItem<>(ItemIUCrafring.Types.class, ItemIUCrafring.class);
        IUItem.rawMetals = new DataItem<>(ItemRawMetals.Types.class, ItemRawMetals.class);
        IUItem.rawIngot = new DataItem<>(ItemRawIngot.Types.class, ItemRawIngot.class);
        IUItem.radiationModule = new DataItem<>(ItemReactorModules.Types.class, ItemReactorModules.class);
        IUItem.stik = new DataItem<>(ItemSticks.Types.class, ItemSticks.class);
        IUItem.verysmalldust = new DataItem<>(ItemVerySmallDust.Types.class, ItemVerySmallDust.class);
        IUItem.corewater = new DataItem<>(ItemCoreWater.Types.class, ItemCoreWater.class);
        IUItem.corewind = new DataItem<>(ItemCoreWind.Types.class, ItemCoreWind.class);
        IUItem.crystalMemory = new DataSimpleItem<>(Identifier.tryBuild("", "crystal_memory"), ItemCrystalMemory::new);
        IUItem.lens = new DataItem<>(ItemLens.Types.class, ItemLens.class);
        IUItem.spaceItem = new DataItem<>(ItemSpace.Types.class, ItemSpace.class);
        IUItem.rotors_upgrade = new DataItem<>(ItemRotorsUpgrade.Types.class, ItemRotorsUpgrade.class);
        IUItem.spaceupgrademodule_schedule = new DataSimpleItem<>(Identifier.tryBuild("", "spaceupgrademodule_schedule"), key -> new IUItemBase(key, IUCore.ModuleTab));
        IUItem.colonial_building = new DataItem<>(ItemColonialBuilding.Types.class, ItemColonialBuilding.class);
        IUItem.research_lens = new DataItem<>(ItemResearchLens.Types.class, ItemResearchLens.class);
        IUItem.spaceupgrademodule = new DataItem<>(ItemSpaceUpgradeModule.Types.class, ItemSpaceUpgradeModule.class);
        IUItem.water_rotors_upgrade = new DataItem<>(ItemWaterRotorsUpgrade.Types.class, ItemWaterRotorsUpgrade.class);
        IUItem.excitednucleus = new DataItem<>(ItemExcitedNucleus.Types.class, ItemExcitedNucleus.class);
        IUItem.water_rod = new DataItem<>(ItemWaterRod.Types.class, ItemWaterRod.class);
        IUItem.relocator = new DataSimpleItem<>(Identifier.tryBuild("energy", "relocator"), ItemRelocator::new);
        IUItem.rocket = new DataSimpleItem<>(Identifier.tryBuild("rover", "rocket"), key -> new ItemRover(key, "rocket", 10000, EnumRoversLevel.ONE, EnumTypeRovers.ROCKET, 2, 500000, 2048,
                EnumRoversLevelFluid.ONE, 2));
        IUItem.adv_rocket = new DataSimpleItem<>(Identifier.tryBuild("rover", "adv_rocket"), key -> new ItemRover(key, "adv_rocket", 20000, EnumRoversLevel.TWO, EnumTypeRovers.ROCKET, 3, 1000000, 4096,
                EnumRoversLevelFluid.TWO, 3.5));
        IUItem.imp_rocket = new DataSimpleItem<>(Identifier.tryBuild("rover", "imp_rocket"), key -> new ItemRover(key, "imp_rocket", 30000, EnumRoversLevel.THREE, EnumTypeRovers.ROCKET, 4, 2000000, 8192,
                EnumRoversLevelFluid.THREE, 5));
        IUItem.per_rocket = new DataSimpleItem<>(Identifier.tryBuild("rover", "per_rocket"), key -> new ItemRover(key, "per_rocket", 40000, EnumRoversLevel.FOUR, EnumTypeRovers.ROCKET, 5, 5000000, 16384,
                EnumRoversLevelFluid.FOUR, 7.5));
        IUItem.probe = new DataSimpleItem<>(Identifier.tryBuild("rover", "probe"), key -> new ItemRover(key, "probe", 10000, EnumRoversLevel.ONE, EnumTypeRovers.PROBE, 2, 500000, 2048,
                EnumRoversLevelFluid.ONE, 1.35));
        IUItem.adv_probe = new DataSimpleItem<>(Identifier.tryBuild("rover", "adv_probe"), key -> new ItemRover(key, "adv_probe", 20000, EnumRoversLevel.TWO, EnumTypeRovers.PROBE, 3, 1000000, 4096,
                EnumRoversLevelFluid.TWO, 2.25));
        IUItem.imp_probe = new DataSimpleItem<>(Identifier.tryBuild("rover", "imp_probe"), key -> new ItemRover(key, "imp_probe", 30000, EnumRoversLevel.THREE, EnumTypeRovers.PROBE, 4, 2000000, 8192,
                EnumRoversLevelFluid.THREE, 3));
        IUItem.per_probe = new DataSimpleItem<>(Identifier.tryBuild("rover", "per_probe"), key -> new ItemRover(key, "per_probe", 40000, EnumRoversLevel.FOUR, EnumTypeRovers.PROBE, 5, 5000000, 16384,
                EnumRoversLevelFluid.FOUR, 4));

        IUItem.rover = new DataSimpleItem<>(Identifier.tryBuild("rover", "rover"), key -> new ItemRover(key, "rover", 10000, EnumRoversLevel.ONE, EnumTypeRovers.ROVERS, 2, 500000, 2048,
                EnumRoversLevelFluid.ONE, 1));
        IUItem.adv_rover = new DataSimpleItem<>(Identifier.tryBuild("rover", "adv_rover"), key -> new ItemRover(key, "adv_rover", 20000, EnumRoversLevel.TWO, EnumTypeRovers.ROVERS, 3, 1000000, 4096,
                EnumRoversLevelFluid.TWO, 1.5));
        IUItem.imp_rover = new DataSimpleItem<>(Identifier.tryBuild("rover", "imp_rover"), key -> new ItemRover(key, "imp_rover", 30000, EnumRoversLevel.THREE, EnumTypeRovers.ROVERS, 4, 2000000, 8192,
                EnumRoversLevelFluid.THREE, 2));
        IUItem.per_rover = new DataSimpleItem<>(Identifier.tryBuild("rover", "per_rover"), key -> new ItemRover(key, "per_rover", 40000, EnumRoversLevel.FOUR, EnumTypeRovers.ROVERS, 5, 5000000, 16384,
                EnumRoversLevelFluid.FOUR, 3));
        IUItem.satellite = new DataSimpleItem<>(Identifier.tryBuild("rover", "satellite"), key -> new ItemRover(key, "satellite", 10000, EnumRoversLevel.ONE, EnumTypeRovers.SATELLITE, 2, 500000, 2048,
                EnumRoversLevelFluid.ONE, 1.65));
        IUItem.adv_satellite = new DataSimpleItem<>(Identifier.tryBuild("rover", "adv_satellite"), key -> new ItemRover(key, "adv_satellite", 20000, EnumRoversLevel.TWO, EnumTypeRovers.SATELLITE, 3, 1000000, 4096,
                EnumRoversLevelFluid.TWO, 3.1));
        IUItem.imp_satellite = new DataSimpleItem<>(Identifier.tryBuild("rover", "imp_satellite"), key -> new ItemRover(key, "imp_satellite", 30000, EnumRoversLevel.THREE, EnumTypeRovers.SATELLITE, 4, 2000000, 8192,
                EnumRoversLevelFluid.THREE, 4));
        IUItem.per_satellite = new DataSimpleItem<>(Identifier.tryBuild("rover", "per_satellite"), key -> new ItemRover(key, "per_satellite", 40000, EnumRoversLevel.FOUR, EnumTypeRovers.SATELLITE, 5, 5000000, 16384,
                EnumRoversLevelFluid.FOUR, 6));
        IUItem.cutter = new DataSimpleItem<>(Identifier.tryBuild("", "cutter"), ItemToolCutter::new);
        IUItem.ForgeHammer = new DataSimpleItem<>(Identifier.tryBuild("", "forge_hammer"), key -> new ItemToolHammer(key, 80));
        IUItem.ObsidianForgeHammer = new DataSimpleItem<>(Identifier.tryBuild("", "obsidian_hammer"), key -> new ItemToolHammer(key, 240));
        IUItem.solderingIron = new DataSimpleItem<>(Identifier.tryBuild("", "solderingiron"), key -> new ItemToolCrafting(key, 1500));
        IUItem.laser = new DataSimpleItem<>(Identifier.tryBuild("", "laser"), key -> new ItemToolCrafting(key, 60));
        IUItem.matter = new DataItem<>(ItemSolidMatter.Types.class, ItemSolidMatter.class);
        IUItem.windrod = new DataItem<>(ItemWindRod.Types.class, ItemWindRod.class);
        IUItem.preciousgem = new DataItem<>(ItemPreciousGem.Types.class, ItemPreciousGem.class);
        IUItem.photonglass = new DataItem<>(ItemPhotoniumGlass.Types.class, ItemPhotoniumGlass.class);
        IUItem.solar_day_glass = new DataItem<>(ItemDaySolarPanelGlass.Types.class, ItemDaySolarPanelGlass.class);
        IUItem.solar_night_glass = new DataItem<>(ItemNightSolarPanelGlass.Types.class, ItemNightSolarPanelGlass.class);
        IUItem.solar_night_day_glass = new DataItem<>(ItemDayNightSolarPanelGlass.Types.class, ItemDayNightSolarPanelGlass.class);
        IUItem.solar_battery = new DataItem<>(ItemBatterySolarPanel.Types.class, ItemBatterySolarPanel.class);
        IUItem.solar_output = new DataItem<>(ItemOutputSolarPanel.Types.class, ItemOutputSolarPanel.class);
        IUItem.alloyscasing = new DataItem<>(ItemAlloysCasing.Types.class, ItemAlloysCasing.class);
        IUItem.alloysdoubleplate = new DataItem<>(ItemAlloysDoublePlate.Type.class, ItemAlloysDoublePlate.class);
        IUItem.alloysdust = new DataItem<>(ItemAlloysDust.Type.class, ItemAlloysDust.class);
        IUItem.alloysingot = new DataItem<>(ItemAlloysIngot.Type.class, ItemAlloysIngot.class);
        IUItem.alloygear = new DataItem<>(ItemAlloysGear.Types.class, ItemAlloysGear.class);
        IUItem.alloysnugget = new DataItem<>(ItemAlloysNugget.Types.class, ItemAlloysNugget.class);
        IUItem.alloysplate = new DataItem<>(ItemAlloysPlate.Types.class, ItemAlloysPlate.class);
        IUItem.frame = new DataItem<>(ItemFrame.Types.class, ItemFrame.class);
        IUItem.entitymodules = new DataItem<>(ItemEntityModule.Types.class, ItemEntityModule.class);
        IUItem.purifier = new DataSimpleItem<>(Identifier.tryBuild("energy", "purifier"), key -> new ItemPurifier(key, 100000, 1000, 3));
        IUItem.gasSensor = new DataSimpleItem<>(Identifier.tryBuild("tools", "gas_sensor"), ItemGasSensor::new);
        IUItem.facadeItem = new DataSimpleItem<>(Identifier.tryBuild("", "facadeitem"), ItemFacadeItem::new);
        IUItem.efReader = new DataSimpleItem<>(Identifier.tryBuild("ef", "reader"), ItemEFReader::new);
        IUItem.rawLatex = new DataSimpleItem<>(Identifier.tryBuild("", "raw_latex"), IUItemBase::new);
        IUItem.net = new DataSimpleItem<>(Identifier.tryBuild("energy", "net"), ItemNet::new);
        IUItem.molot = new DataSimpleItem<>(Identifier.tryBuild("energy", "molot"), ItemHammer::new);
        IUItem.nanosaber = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "nano_saber"), () -> new ItemNanoSaber(160000, 500, 3, 19, 4));
        IUItem.quantumSaber = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "itemnanosaber1"), () -> new ItemQuantumSaber(200000, 15000, 4, 40, 8));
        IUItem.spectralSaber = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "itemnanosaber"), () -> new ItemSpectralSaber(600000, 40000, 5, 60, 12));
        IUItem.katana = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "katana"), () -> new ItemKatana());
        IUItem.bags = new DataSimpleItem<>(Identifier.tryBuild("bags", "iu_bags"), key -> new ItemEnergyBags(key, 27, 50000, 500));
        IUItem.adv_bags = new DataSimpleItem<>(Identifier.tryBuild("bags", "adv_iu_bags"), key -> new ItemEnergyBags(key, 45, 75000, 750));
        IUItem.imp_bags = new DataSimpleItem<>(Identifier.tryBuild("bags", "imp_iu_bags"), key -> new ItemEnergyBags(key, 63, 100000, 1000));
        IUItem.booze_mug = new DataSimpleItem<>(Identifier.tryBuild("", "booze_mug"), ItemBooze::new);
        IUItem.suBattery = new DataSimpleItem<>(Identifier.tryBuild("", "single_use_battery"), () -> new ItemBatterySU(1200, 1));
        IUItem.UpgradeKit = new DataItem<>(ItemUpgradeKit.Types.class, ItemUpgradeKit.class);

        IUItem.veinsencor = new DataItem<>(ItemVeinSensor.Types.class, ItemVeinSensor.class);
        IUItem.upgradepanelkit = new DataItem<>(ItemUpgradePanelKit.Types.class, ItemUpgradePanelKit.class);
        IUItem.machinekit = new DataItem<>(ItemUpgradeMachinesKit.Types.class, ItemUpgradeMachinesKit.class);
        IUItem.steelHammer = new DataSimpleItem<>(Identifier.tryBuild("energy", "steel_hammer"), ItemSteelHammer::new);
        IUItem.ironHammer = new DataSimpleItem<>(Identifier.tryBuild("energy", "iron_hammer"), ItemIronHammer::new);
        IUItem.double_molecular = new DataSimpleItem<>(Identifier.tryBuild("", "double_molecular"), key -> new IUItemBase(key, IUCore.ModuleTab));
        IUItem.quad_molecular = new DataSimpleItem<>(Identifier.tryBuild("", "quad_molecular"), key -> new IUItemBase(key, IUCore.ModuleTab));
        IUItem.bee_frame_template = new DataSimpleItem<>(Identifier.tryBuild("", "bee_frame_template"), IUItemBase::new);
        IUItem.adv_bee_frame_template = new DataSimpleItem<>(Identifier.tryBuild("", "adv_bee_frame_template"), IUItemBase::new);
        IUItem.imp_bee_frame_template = new DataSimpleItem<>(Identifier.tryBuild("", "imp_bee_frame_template"), IUItemBase::new);
        IUItem.larva = new DataSimpleItem<>(Identifier.tryBuild("", "larva"), IUItemBase::new);
        IUItem.plant_mixture = new DataSimpleItem<>(Identifier.tryBuild("", "plant_mixture"), IUItemBase::new);
        IUItem.tomeResearch = new DataSimpleItem<>(Identifier.tryBuild("", "tome_research"), ItemTomeResearchSpace::new);
        IUItem.ironMesh = new DataSimpleItem<>(Identifier.tryBuild("mesh", "ironmesh"), key -> new ItemMesh(key, "ironmesh", 1000, 1));
        IUItem.steelMesh = new DataSimpleItem<>(Identifier.tryBuild("mesh", "steelmesh"), key -> new ItemMesh(key, "steelmesh", 2000, 2));
        IUItem.boridehafniumMesh = new DataSimpleItem<>(Identifier.tryBuild("mesh", "boridehafniummesh"), key -> new ItemMesh(key, "boridehafniummesh", 3500, 3));
        IUItem.vanadiumaluminumMesh = new DataSimpleItem<>(Identifier.tryBuild("mesh", "vanadiumaluminummesh"), key -> new ItemMesh(key, "vanadiumaluminummesh", 5000, 4));
        IUItem.steleticMesh = new DataSimpleItem<>(Identifier.tryBuild("mesh", "steleticmesh"), key -> new ItemMesh(key, "steleticmesh", 8000, 5));
        IUItem.water_rotor_wood = new DataSimpleItem<>(Identifier.tryBuild("water_rotor", "water_rotor_wood"), key -> new ItemWaterRotor(key, "water_rotor_wood", 10800 / 2, 0.25F, Identifier.tryBuild(
                Constants.MOD_ID,
                "textures/item/rotor" +
                        "/wood_rotor_model.png"
        ), 1, 0, new Color(94, 71, 39)));
        IUItem.water_rotor_bronze = new DataSimpleItem<>(Identifier.tryBuild("water_rotor", "water_rotor_bronze"), key -> new ItemWaterRotor(key, "water_rotor_bronze", 86400 / 2, 0.5F, Identifier.tryBuild(
                Constants.MOD_ID,
                "textures/item/rotor/bronze_rotor_model_1.png"
        ), 2, 1, new Color(158, 79, 0)));
        IUItem.water_rotor_iron = new DataSimpleItem<>(Identifier.tryBuild("water_rotor", "water_rotor_iron"), key -> new ItemWaterRotor(key, "water_rotor_iron", (int) (86400 / 1.5), 0.5F, Identifier.tryBuild(
                Constants.MOD_ID,
                "textures/item/rotor/iron_rotor_model_1.png"
        ), 3, 2, new Color(159, 159, 159)));
        IUItem.water_rotor_steel = new DataSimpleItem<>(Identifier.tryBuild("water_rotor", "water_rotor_steel"), key -> new ItemWaterRotor(key,
                "water_rotor_steel",
                (int) (172800 / 1.5),
                0.75F,
                Identifier.tryBuild(
                        Constants.MOD_ID,
                        "textures/item/rotor/steel_rotor_model_1.png"
                ),
                4,
                3, new Color(157, 166, 170)
        ));
        IUItem.water_rotor_carbon = new DataSimpleItem<>(Identifier.tryBuild("water_rotor", "water_rotor_carbon"), key -> new ItemWaterRotor(key,
                "water_rotor_carbon",
                172800,
                1.0F,
                Identifier.tryBuild(
                        Constants.MOD_ID, "textures/item/rotor/carbon_rotor_model_1.png"),
                5,
                4, new Color(41, 41, 41)
        ));
        IUItem.water_iridium = new DataSimpleItem<>(Identifier.tryBuild("water_rotor", "water_iridium"), key -> new ItemWaterRotor(key, "water_iridium",
                241920, 2,
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbo_rotor_model1.png"), 6, 5, new Color(214, 212, 216)
        ));
        IUItem.water_compressiridium = new DataSimpleItem<>(Identifier.tryBuild("water_rotor", "water_compressiridium"), key -> new ItemWaterRotor(key, "water_compressiridium",
                345600, 4.0F,
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_2.png"), 7, 6, new Color(135, 134, 136)
        ));
        IUItem.water_spectral = new DataSimpleItem<>(Identifier.tryBuild("water_rotor", "water_spectral"), key -> new ItemWaterRotor(key, "water_spectral",
                529920, 8.0F,
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_3.png"), 8, 7, new Color(195, 151, 32)
        ));
        IUItem.water_myphical = new DataSimpleItem<>(Identifier.tryBuild("water_rotor", "water_myphical"), key -> new ItemWaterRotor(key, "water_myphical",
                695520, 16,
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_4.png"), 9, 8, new Color(98, 22, 182)
        ));

        IUItem.water_photon = new DataSimpleItem<>(Identifier.tryBuild("water_rotor", "water_photon"), key -> new ItemWaterRotor(key, "water_photon", 993600,
                32,
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_6.png"), 10, 9, new Color(36, 175, 17)
        ));
        IUItem.water_neutron = new DataSimpleItem<>(Identifier.tryBuild("water_rotor", "water_neutron"), key -> new ItemWaterRotor(key, "water_neutron", 1391040,
                64,
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_5.png"), 11, 10, new Color(41, 86, 208)
        ));

        IUItem.water_barionrotor = new DataSimpleItem<>(Identifier.tryBuild("water_rotor", "water_barionrotor"), key -> new ItemWaterRotor(key, "water_barionrotor",
                1987200, 64 * 2,
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_7.png"), 12, 11, new Color(155, 17, 175)
        ));

        IUItem.water_adronrotor = new DataSimpleItem<>(Identifier.tryBuild("water_rotor", "water_adronrotor"), key -> new ItemWaterRotor(key, "water_adronrotor",
                2782080, 64 * 4,
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_8.png"), 13, 12, new Color(0, 179, 192)
        ));
        IUItem.water_ultramarinerotor = new DataSimpleItem<>(Identifier.tryBuild("water_rotor", "water_ultramarinerotor"), key -> new ItemWaterRotor(key, "water_ultramarinerotor",
                3974400, 64 * 8,
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_9.png"), 14, 13, new Color(17, 175, 166)
        ));
        IUItem.wood_steam_blade = new DataSimpleItem<>(Identifier.tryBuild("steam_blade", "steam_blade_wood"), key -> new ItemSteamRod(key, 0, 0.02, 10800 / 2, Identifier.tryBuild(
                Constants.MOD_ID,
                "textures/item/rotor" +
                        "/wood_rotor_model.png"
        )));
        IUItem.rotor_wood = new DataSimpleItem<>(Identifier.tryBuild("rotor", "rotor_wood"), key -> new ItemWindRotor(key, "rotor_wood", 5, 10800 / 2, 0.25F, Identifier.tryBuild(
                Constants.MOD_ID,
                "textures/item/rotor" +
                        "/wood_rotor_model.png"
        ), 1, 0, new Color(158, 79, 0)));
        IUItem.rotor_bronze = new DataSimpleItem<>(Identifier.tryBuild("rotor", "rotor_bronze"), key -> new ItemWindRotor(key, "rotor_bronze", 7, 86400 / 2, 0.5F, Identifier.tryBuild(
                Constants.MOD_ID,
                "textures/item/rotor/bronze_rotor_model_1.png"
        ), 2, 1, new Color(158, 79, 0)));
        IUItem.rotor_iron = new DataSimpleItem<>(Identifier.tryBuild("rotor", "rotor_iron"), key -> new ItemWindRotor(key, "rotor_iron", 7, (int) (86400 / 1.5), 0.5F, Identifier.tryBuild(
                Constants.MOD_ID,
                "textures/item/rotor/iron_rotor_model_1.png"
        ), 3, 2, new Color(159, 159, 159)));
        IUItem.rotor_steel = new DataSimpleItem<>(Identifier.tryBuild("rotor", "rotor_steel"), key -> new ItemWindRotor(key, "rotor_steel", 9, (int) (172800 / 1.5), 0.75F, Identifier.tryBuild(
                Constants.MOD_ID,
                "textures/item/rotor/steel_rotor_model_1.png"
        ), 4, 3, new Color(157, 166, 170)));
        IUItem.rotor_carbon = new DataSimpleItem<>(Identifier.tryBuild("rotor", "rotor_carbon"), key -> new ItemWindRotor(key, "rotor_carbon", 11, 172800, 1.0F, Identifier.tryBuild(
                Constants.MOD_ID, "textures/item/rotor/carbon_rotor_model_1.png"), 5, 4, new Color(41, 41, 41)));

        IUItem.iridium = new DataSimpleItem<>(Identifier.tryBuild("rotor", "iridium"), key -> new ItemWindRotor(key, "iridium", 11, 241920,
                2,
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_1.png"), 6, 5, new Color(214, 212, 216)
        ));
        IUItem.compressiridium = new DataSimpleItem<>(Identifier.tryBuild("rotor", "compressiridium"), key -> new ItemWindRotor(key, "compressiridium", 11,
                345600, 4,
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_2.png"), 7, 6, new Color(135, 134, 136)
        ));
        IUItem.spectral = new DataSimpleItem<>(Identifier.tryBuild("rotor", "spectral"), key -> new ItemWindRotor(key, "spectral", 11,
                529920, 8,
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_3.png"), 8, 7, new Color(195, 151, 32)
        ));
        IUItem.myphical = new DataSimpleItem<>(Identifier.tryBuild("rotor", "myphical"), key -> new ItemWindRotor(key, "myphical", 11,
                695520, 16,
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_4.png"), 9, 8, new Color(98, 22, 182)
        ));

        IUItem.photon = new DataSimpleItem<>(Identifier.tryBuild("rotor", "photon"), key -> new ItemWindRotor(key, "photon", 11, 993600,
                32,
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_6.png"), 10, 9, new Color(36, 175, 17)
        ));
        IUItem.neutron = new DataSimpleItem<>(Identifier.tryBuild("rotor", "neutron"), key -> new ItemWindRotor(key, "neutron", 11, 1391040,
                64,
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_5.png"), 11, 10, new Color(41, 86, 208)
        ));

        IUItem.barionrotor = new DataSimpleItem<>(Identifier.tryBuild("rotor", "barionrotor"), key -> new ItemWindRotor(key, "barionrotor", 11,
                1987200, 64 * 2,
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_7.png"), 12, 11, new Color(155, 17, 175)
        ));

        IUItem.adronrotor = new DataSimpleItem<>(Identifier.tryBuild("rotor", "adronrotor"), key -> new ItemWindRotor(key, "adronrotor", 11,
                2782080, 64 * 4,
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_8.png"), 13, 12, new Color(0, 179, 192)
        ));
        IUItem.ultramarinerotor = new DataSimpleItem<>(Identifier.tryBuild("rotor", "ultramarinerotor"), key -> new ItemWindRotor(key, "ultramarinerotor", 11,
                3974400, 64 * 8,
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_9.png"), 14, 13, new Color(17, 175, 166)
        ));
        IUItem.bronze_steam_blade = new DataSimpleItem<>(Identifier.tryBuild("steam_blade", "steam_blade_bronze"), key -> new ItemSteamRod(key, 0, 0.04, 10800, Identifier.tryBuild(
                Constants.MOD_ID,
                "textures/item/rotor/bronze_rotor_model_1.png"
        )));
        IUItem.iron_steam_blade = new DataSimpleItem<>(Identifier.tryBuild("steam_blade", "steam_blade_iron"), key -> new ItemSteamRod(key, 0, 0.08, (int) (10800 * 1.5), Identifier.tryBuild(
                Constants.MOD_ID,
                "textures/item/rotor/iron_rotor_model_1.png"
        )));
        IUItem.steel_steam_blade = new DataSimpleItem<>(Identifier.tryBuild("steam_blade", "steam_blade_steel"), key -> new ItemSteamRod(key, 0, 0.1, (int) (20800 * 1.5), Identifier.tryBuild(
                Constants.MOD_ID,
                "textures/item/rotor/steel_rotor_model_1.png"
        )));
        IUItem.carbon_steam_blade = new DataSimpleItem<>(Identifier.tryBuild("steam_blade", "steam_blade_carbon"), key -> new ItemSteamRod(key, 1, 0.2, (int) (60800 * 1.5), Identifier.tryBuild(
                Constants.MOD_ID, "textures/item/rotor/carbon_rotor_model_1.png")));


        IUItem.iridium_steam_blade = new DataSimpleItem<>(Identifier.tryBuild("steam_blade", "steam_blade_iridium"), key -> new ItemSteamRod(key, 1, 0.4, (int) (60800 * 2),
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbo_rotor_model1.png")
        ));
        IUItem.compressiridium_steam_blade = new DataSimpleItem<>(Identifier.tryBuild("steam_blade", "steam_blade_compressiridium"), key -> new ItemSteamRod(key, 1, 0.6, (int) (60800 * 3),
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_2.png")
        ));
        IUItem.spectral_steam_blade = new DataSimpleItem<>(Identifier.tryBuild("steam_blade", "steam_blade_spectral"), key -> new ItemSteamRod(key, 1, 0.95, (int) (60800 * 4),
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_3.png")
        ));
        IUItem.myphical_steam_blade = new DataSimpleItem<>(Identifier.tryBuild("steam_blade", "steam_blade_myphical"), key -> new ItemSteamRod(key, 2, 1.15, (int) (60800 * 6),
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_4.png")
        ));

        IUItem.photon_steam_blade = new DataSimpleItem<>(Identifier.tryBuild("steam_blade", "steam_blade_photon"), key -> new ItemSteamRod(key, 2, 1.5, (int) (60800 * 10),
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_6.png")
        ));
        IUItem.neutron_steam_blade = new DataSimpleItem<>(Identifier.tryBuild("steam_blade", "steam_blade_neutron"), key -> new ItemSteamRod(key, 2, 2.0, (int) (60800 * 15),
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_5.png")
        ));

        IUItem.barion_steam_blade = new DataSimpleItem<>(Identifier.tryBuild("steam_blade", "steam_blade_barion"), key -> new ItemSteamRod(key, 3, 2.5, (int) (60800 * 20),
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_7.png")
        ));

        IUItem.hadron_steam_blade = new DataSimpleItem<>(Identifier.tryBuild("steam_blade", "steam_blade_hadron"), key -> new ItemSteamRod(key, 3, 3, (int) (60800 * 30),
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_8.png")
        ));
        IUItem.ultramarine_steam_blade = new DataSimpleItem<>(Identifier.tryBuild("steam_blade", "steam_blade_ultramarine"), key -> new ItemSteamRod(key, 3, 3.5, (int) (60800 * 50),
                Identifier.tryBuild(Constants.MOD_ID, "textures/item/carbon_rotor_model_9.png")
        ));
        IUItem.book = new DataSimpleItem<>(Identifier.tryBuild("book", "guide_book"), key -> new ItemBook(key, "guide_book"));

        IUItem.hops = new DataSimpleItem<>(Identifier.tryBuild("", "hops"), key -> new IUItemBase(key, IUCore.CropsTab));
        IUItem.tomato = new DataSimpleItem<>(Identifier.tryBuild("", "tomato"), key -> new ItemFoodIU(key, "tomato", 3, 0.6F));
        IUItem.terra_wart = new DataSimpleItem<>(Identifier.tryBuild("", "terra_wart"), key -> new ItemFoodIU(key, "terra_wart", 1, 0.4F, true));
        IUItem.corn = new DataSimpleItem<>(Identifier.tryBuild("", "corn"), key -> new ItemFoodIU(key, "corn", 2, 0.4f));
        IUItem.raspberry = new DataSimpleItem<>(Identifier.tryBuild("", "raspberry"), key -> new ItemFoodIU(key, "raspberry", 2, 0.4f));
        IUItem.fertilizer = new DataSimpleItem<>(Identifier.tryBuild("", "fertilizer"), IUItemBase::new);
        IUItem.raw_apatite = new DataSimpleItem<>(Identifier.tryBuild("", "raw_apatite"), IUItemBase::new);
        IUItem.apatite_cube = new DataSimpleItem<>(Identifier.tryBuild("", "apatite_cube"), IUItemBase::new);
        IUItem.white_phosphorus = new DataSimpleItem<>(Identifier.tryBuild("", "white_phosphorus"), IUItemBase::new);
        IUItem.red_phosphorus = new DataSimpleItem<>(Identifier.tryBuild("", "red_phosphorus"), IUItemBase::new);
        IUItem.phosphorus_oxide = new DataSimpleItem<>(Identifier.tryBuild("", "phosphorus_oxide"), IUItemBase::new);
        IUItem.honeycomb = new DataSimpleItem<>(Identifier.tryBuild("", "honeycomb"), IUItemBase::new);
        IUItem.honey_drop = new DataSimpleItem<>(Identifier.tryBuild("", "honey_drop"), IUItemBase::new);
        IUItem.bee_pollen = new DataSimpleItem<>(Identifier.tryBuild("", "bee_pollen"), IUItemBase::new);
        IUItem.planner = new DataSimpleItem<>(Identifier.tryBuild("tools", "multiblock_planner"), ItemPlaner::new);
        IUItem.deplanner = new DataSimpleItem<>(Identifier.tryBuild("tools", "multiblock_deplanner"), ItemDeplanner::new);
        IUItem.pollutionDevice = new DataSimpleItem<>(Identifier.tryBuild("", "pollution_device"), ItemPollutionDevice::new);
        IUItem.reactorData = new DataSimpleItem<>(Identifier.tryBuild("tools", "reactor_data_item"), ItemReactorData::new);
        IUItem.coolingsensor = new DataSimpleItem<>(Identifier.tryBuild("tools", "cooling_sensor"), ItemsCoolingSensor::new);
        IUItem.heatsensor = new DataSimpleItem<>(Identifier.tryBuild("tools", "heat_sensor"), ItemsHeatSensor::new);
        IUItem.synthetic_rubber = new DataSimpleItem<>(Identifier.tryBuild("", "synthetic_rubber"), IUItemBase::new);
        IUItem.synthetic_plate = new DataSimpleItem<>(Identifier.tryBuild("", "synthetic_plate"), IUItemBase::new);
        IUItem.charged_redstone = new DataSimpleItem<>(Identifier.tryBuild("", "charged_redstone"), IUItemBase::new);
        IUItem.charged_quartz = new DataSimpleItem<>(Identifier.tryBuild("", "charged_quartz"), IUItemBase::new);
        IUItem.peat_balls = new DataSimpleItem<>(Identifier.tryBuild("", "peat_balls"), IUItemBase::new);
        IUItem.cultivated_peat_balls = new DataSimpleItem<>(Identifier.tryBuild("", "cultivated_peat"), IUItemBase::new);
        IUItem.nether_star_ingot = new DataSimpleItem<>(Identifier.tryBuild("", "nether_star_ingot"), IUItemBase::new);
        IUItem.wolframite = new DataSimpleItem<>(Identifier.tryBuild("", "wolframite"), IUItemBase::new);
        IUItem.pipette = new DataSimpleItem<>(Identifier.tryBuild("", "pipette"), ItemPipette::new);

        IUItem.wax_stick = new DataSimpleItem<>(Identifier.tryBuild("", "wax_stick"), IUItemBase::new);
        IUItem.royal_jelly = new DataSimpleItem<>(Identifier.tryBuild("", "royal_jelly"), IUItemBase::new);
        IUItem.beeswax = new DataSimpleItem<>(Identifier.tryBuild("", "beeswax"), IUItemBase::new);
        IUItem.cooling_mixture = new DataSimpleItem<>(Identifier.tryBuild("", "cooling_mixture"), IUItemBase::new);
        IUItem.helium_cooling_mixture = new DataSimpleItem<>(Identifier.tryBuild("", "helium_cooling_mixture"), IUItemBase::new);
        IUItem.cryogenic_cooling_mixture = new DataSimpleItem<>(Identifier.tryBuild("", "cryogenic_cooling_mixture"), IUItemBase::new);
        IUItem.medium_current_converter_to_low = new DataSimpleItem<>(Identifier.tryBuild("", "medium_current_converter_to_low"), IUItemBase::new);
        IUItem.high_current_converter_to_low = new DataSimpleItem<>(Identifier.tryBuild("", "high_current_converter_to_low"), IUItemBase::new);
        IUItem.extreme_current_converter_to_low = new DataSimpleItem<>(Identifier.tryBuild("", "extreme_current_converter_to_low"), IUItemBase::new);
        IUItem.upgrade_casing = new DataSimpleItem<>(Identifier.tryBuild("", "upgrade_casing"), IUItemBase::new);
        IUItem.voltage_sensor_for_mechanism = new DataSimpleItem<>(Identifier.tryBuild("", "voltage_sensor_for_mechanism"), IUItemBase::new);
        IUItem.graphene_wire = new DataSimpleItem<>(Identifier.tryBuild("", "graphene_wire"), IUItemBase::new);
        IUItem.graphene = new DataSimpleItem<>(Identifier.tryBuild("", "graphene"), IUItemBase::new);
        IUItem.graphene_plate = new DataSimpleItem<>(Identifier.tryBuild("", "graphene_plate"), IUItemBase::new);
        IUItem.motors_with_improved_bearings_ = new DataSimpleItem<>(Identifier.tryBuild("", "motors_with_improved_bearings_"), IUItemBase::new);
        IUItem.adv_motors_with_improved_bearings_ = new DataSimpleItem<>(Identifier.tryBuild("", "adv_motors_with_improved_bearings_"), IUItemBase::new);
        IUItem.imp_motors_with_improved_bearings_ = new DataSimpleItem<>(Identifier.tryBuild("", "imp_motors_with_improved_bearings_"), IUItemBase::new);
        IUItem.compressed_redstone = new DataSimpleItem<>(Identifier.tryBuild("", "compressed_redstone"), IUItemBase::new);
        IUItem.electronic_stabilizers = new DataSimpleItem<>(Identifier.tryBuild("", "electronic_stabilizers"), IUItemBase::new);
        IUItem.polonium_palladium_composite = new DataSimpleItem<>(Identifier.tryBuild("", "polonium_palladium_composite"), IUItemBase::new);
        IUItem.polished_stick = new DataSimpleItem<>(Identifier.tryBuild("", "polished_stick"), IUItemBase::new);
        IUItem.ruby_helmet = new DataSimpleItem<>(Identifier.tryBuild("armour", "ruby_helmet"), () -> new BaseArmor(RUBY, ArmorType.HELMET, "ruby", 450));
        IUItem.ruby_chestplate = new DataSimpleItem<>(Identifier.tryBuild("armour", "ruby_chestplate"), () -> new BaseArmor(RUBY, ArmorType.CHESTPLATE, "ruby", 450));
        IUItem.ruby_leggings = new DataSimpleItem<>(Identifier.tryBuild("armour", "ruby_leggings"), () -> new BaseArmor(RUBY, ArmorType.LEGGINGS, "ruby", 450));
        IUItem.ruby_boots = new DataSimpleItem<>(Identifier.tryBuild("armour", "ruby_boots"), () -> new BaseArmor(RUBY, ArmorType.BOOTS, "ruby", 450));
        IUItem.topaz_helmet = new DataSimpleItem<>(Identifier.tryBuild("armour", "topaz_helmet"), () -> new BaseArmor(TOPAZ, ArmorType.HELMET, "topaz", 650));
        IUItem.topaz_chestplate = new DataSimpleItem<>(Identifier.tryBuild("armour", "topaz_chestplate"), () -> new BaseArmor(TOPAZ, ArmorType.CHESTPLATE, "topaz", 650));
        IUItem.topaz_leggings = new DataSimpleItem<>(Identifier.tryBuild("armour", "topaz_leggings"), () -> new BaseArmor(TOPAZ, ArmorType.LEGGINGS, "topaz", 650));
        IUItem.topaz_boots = new DataSimpleItem<>(Identifier.tryBuild("armour", "topaz_boots"), () -> new BaseArmor(TOPAZ, ArmorType.BOOTS, "topaz", 650));
        IUItem.sapphire_helmet = new DataSimpleItem<>(Identifier.tryBuild("armour", "sapphire_helmet"), () -> new BaseArmor(SAPPHIRE, ArmorType.HELMET, "sapphire", 550));
        IUItem.sapphire_chestplate = new DataSimpleItem<>(Identifier.tryBuild("armour", "sapphire_chestplate"), () -> new BaseArmor(
                SAPPHIRE,
                ArmorType.CHESTPLATE,
                "sapphire", 550
        ));
        IUItem.sapphire_leggings = new DataSimpleItem<>(Identifier.tryBuild("armour", "sapphire_leggings"), () -> new BaseArmor(SAPPHIRE, ArmorType.LEGGINGS, "sapphire", 550));
        IUItem.sapphire_boots = new DataSimpleItem<>(Identifier.tryBuild("armour", "sapphire_boots"), () -> new BaseArmor(SAPPHIRE, ArmorType.BOOTS, "sapphire", 550));

        IUItem.batpack = new DataSimpleItem<>(Identifier.tryBuild("armour", "batpack"), () -> new ItemLappack("batpack", 60000.0, 1, 100.0));
        IUItem.advanced_batpack = new DataSimpleItem<>(Identifier.tryBuild("armour", "advanced_batpack"), () -> new ItemLappack("advanced_batpack", 600000.0, 2, 1000.0));
        IUItem.lappack = new DataSimpleItem<>(Identifier.tryBuild("armour", "lappack"), () -> new ItemLappack("lappack", 2.0E6, 3, 2500.0));

        IUItem.bronze_helmet = new DataSimpleItem<>(Identifier.tryBuild("armour", "bronze_helmet"), () -> new BaseArmor(BRONZE, ArmorType.HELMET, "bronze", ArmorType.HELMET.getDurability(15)));
        IUItem.bronze_chestplate = new DataSimpleItem<>(Identifier.tryBuild("armour", "bronze_chestplate"), () -> new BaseArmor(BRONZE, ArmorType.CHESTPLATE, "bronze", ArmorType.CHESTPLATE.getDurability(15)));
        IUItem.bronze_leggings = new DataSimpleItem<>(Identifier.tryBuild("armour", "bronze_leggings"), () -> new BaseArmor(BRONZE, ArmorType.LEGGINGS, "bronze", ArmorType.LEGGINGS.getDurability(15)));
        IUItem.bronze_boots = new DataSimpleItem<>(Identifier.tryBuild("armour", "bronze_boots"), () -> new BaseArmor(BRONZE, ArmorType.BOOTS, "bronze", ArmorType.BOOTS.getDurability(15)));


        IUItem.adv_lappack = new DataSimpleItem<>(Identifier.tryBuild("armour", "adv_lappack"), () -> new ItemLappack(
                "adv_lappack",
                25000000,
                3,
                50000
        ));
        IUItem.imp_lappack = new DataSimpleItem<>(Identifier.tryBuild("armour", "imp_lappack"), () -> new ItemLappack(
                "imp_lappack",
                50000000,
                4,
                100000
        ));
        IUItem.per_lappack = new DataSimpleItem<>(Identifier.tryBuild("armour", "per_lappack"), () -> new ItemLappack(
                "per_lappack",
                100000000,
                5,
                500000
        ));
        IUItem.electricJetpack = new DataSimpleItem<>(Identifier.tryBuild("armour", "jetpack"), () -> new ItemAdvJetpack("jetpack", 30000.0, 60.0, 1));

        IUItem.advjetpack = new DataSimpleItem<>(Identifier.tryBuild("armour", "advjetpack"), () -> new ItemAdvJetpack(
                "advjetpack",
                60000,
                120,
                2
        ));
        IUItem.impjetpack = new DataSimpleItem<>(Identifier.tryBuild("armour", "impjetpack"), () -> new ItemAdvJetpack(
                "impjetpack",
                120000,
                500,
                3
        ));
        IUItem.perjetpack = new DataSimpleItem<>(Identifier.tryBuild("armour", "perjetpack"), () -> new ItemAdvJetpack(
                "perjetpack",
                250000,
                1000,
                4
        ));
        IUItem.nightvision = new DataSimpleItem<>(Identifier.tryBuild("armour", "nightvision_goggles"), ItemArmorNightvisionGoggles::new);
        IUItem.hazmat_chestplate = new DataSimpleItem<>(Identifier.tryBuild("armour", "hazmat_chestplate"), () -> new ItemArmorHazmat("hazmat_chestplate", ArmorType.CHESTPLATE));
        IUItem.hazmat_helmet = new DataSimpleItem<>(Identifier.tryBuild("armour", "hazmat_helmet"), () -> new ItemArmorHazmat("hazmat_helmet", ArmorType.HELMET));
        IUItem.hazmat_leggings = new DataSimpleItem<>(Identifier.tryBuild("armour", "hazmat_leggings"), () -> new ItemArmorHazmat("hazmat_leggings", ArmorType.LEGGINGS));
        IUItem.rubber_boots = new DataSimpleItem<>(Identifier.tryBuild("armour", "rubber_boots"), () -> new ItemArmorHazmat("rubber_boots", ArmorType.BOOTS));

        IUItem.volcano_hazmat_chestplate = new DataSimpleItem<>(Identifier.tryBuild("armour", "volcano_hazmat_chestplate"), () -> new ItemArmorVolcanoHazmat("volcano_hazmat_chestplate", ArmorType.CHESTPLATE));
        IUItem.volcano_hazmat_helmet = new DataSimpleItem<>(Identifier.tryBuild("armour", "volcano_hazmat_helmet"), () -> new ItemArmorVolcanoHazmat("volcano_hazmat_helmet", ArmorType.HELMET));
        IUItem.volcano_hazmat_leggings = new DataSimpleItem<>(Identifier.tryBuild("armour", "volcano_hazmat_leggings"), () -> new ItemArmorVolcanoHazmat("volcano_hazmat_leggings", ArmorType.LEGGINGS));
        IUItem.volcano_rubber_boots = new DataSimpleItem<>(Identifier.tryBuild("armour", "volcano_rubber_boots"), () -> new ItemArmorVolcanoHazmat("volcano_rubber_boots", ArmorType.BOOTS));

        IUItem.spectralSolarHelmet = new DataSimpleItem<>(Identifier.tryBuild("armour", "spectral_solar_helmet"), () -> new ItemSolarPanelHelmet(

                4,
                "spectral_solar_helmet"
        ));
        IUItem.singularSolarHelmet = new DataSimpleItem<>(Identifier.tryBuild("armour", "singular_solar_helmet"), () -> new ItemSolarPanelHelmet(

                5,
                "singular_solar_helmet"
        ));
        IUItem.advancedSolarHelmet = new DataSimpleItem<>(Identifier.tryBuild("armour", "advanced_solar_helmet"), () -> new ItemSolarPanelHelmet(

                1,
                "advanced_solar_helmet"
        ));
        IUItem.hybridSolarHelmet = new DataSimpleItem<>(Identifier.tryBuild("armour", "hybrid_solar_helmet"), () -> new ItemSolarPanelHelmet(

                2,
                "hybrid_solar_helmet"
        ));
        IUItem.ultimateSolarHelmet = new DataSimpleItem<>(Identifier.tryBuild("armour", "ultimate_solar_helmet"), () -> new ItemSolarPanelHelmet(

                3,
                "ultimate_solar_helmet"
        ));

        IUItem.hazmathelmet = new DataSimpleItem<>(Identifier.tryBuild("armour", "hazmathelmet"), () -> new ItemAdvArmorHazmat("hazmathelmet", ArmorType.HELMET));
        IUItem.hazmatchest = new DataSimpleItem<>(Identifier.tryBuild("armour", "hazmatchest"), () -> new ItemAdvArmorHazmat("hazmatchest", ArmorType.CHESTPLATE));
        IUItem.hazmatleggins = new DataSimpleItem<>(Identifier.tryBuild("armour", "hazmatleggins"), () -> new ItemAdvArmorHazmat("hazmatleggins", ArmorType.LEGGINGS));
        IUItem.hazmatboosts = new DataSimpleItem<>(Identifier.tryBuild("armour", "hazmatboosts"), () -> new ItemAdvArmorHazmat("hazmatboosts", ArmorType.BOOTS));

        IUItem.spectral_helmet = new DataSimpleItem<>(Identifier.tryBuild("armour", "spectral_helmet"), () -> new ItemSpecialArmor(
                EnumSubTypeArmor.HELMET, EnumTypeArmor.SPECTRAL
        ));
        IUItem.spectral_chestplate = new DataSimpleItem<>(Identifier.tryBuild("armour", "spectral_chestplate"), () -> new ItemSpecialArmor(
                EnumSubTypeArmor.CHESTPLATE, EnumTypeArmor.SPECTRAL
        ));
        IUItem.spectral_leggings = new DataSimpleItem<>(Identifier.tryBuild("armour", "spectral_leggings"), () -> new ItemSpecialArmor(
                EnumSubTypeArmor.LEGGINGS, EnumTypeArmor.SPECTRAL
        ));
        IUItem.spectral_boots = new DataSimpleItem<>(Identifier.tryBuild("armour", "spectral_boots"), () -> new ItemSpecialArmor(
                EnumSubTypeArmor.BOOTS, EnumTypeArmor.SPECTRAL
        ));
        IUItem.adv_nano_helmet = new DataSimpleItem<>(Identifier.tryBuild("armour", "adv_nano_helmet"), () -> new ItemSpecialArmor(EnumSubTypeArmor.HELMET, EnumTypeArmor.ADV_NANO));
        IUItem.adv_nano_chestplate = new DataSimpleItem<>(Identifier.tryBuild("armour", "adv_nano_chestplate"), () -> new ItemSpecialArmor(EnumSubTypeArmor.CHESTPLATE, EnumTypeArmor.ADV_NANO));
        IUItem.adv_nano_leggings = new DataSimpleItem<>(Identifier.tryBuild("armour", "adv_nano_leggings"), () -> new ItemSpecialArmor(EnumSubTypeArmor.LEGGINGS, EnumTypeArmor.ADV_NANO));
        IUItem.adv_nano_boots = new DataSimpleItem<>(Identifier.tryBuild("armour", "adv_nano_boots"), () -> new ItemSpecialArmor(EnumSubTypeArmor.BOOTS, EnumTypeArmor.ADV_NANO));

        IUItem.nano_boots = new DataSimpleItem<>(Identifier.tryBuild("armour", "nano_boots"), () -> new ItemSpecialArmor(EnumSubTypeArmor.BOOTS, EnumTypeArmor.NANO));
        IUItem.nano_chestplate = new DataSimpleItem<>(Identifier.tryBuild("armour", "nano_chestplate"), () -> new ItemSpecialArmor(EnumSubTypeArmor.CHESTPLATE, EnumTypeArmor.NANO));
        IUItem.nano_helmet = new DataSimpleItem<>(Identifier.tryBuild("armour", "nano_helmet"), () -> new ItemSpecialArmor(EnumSubTypeArmor.HELMET, EnumTypeArmor.NANO));
        IUItem.nano_leggings = new DataSimpleItem<>(Identifier.tryBuild("armour", "nano_leggings"), () -> new ItemSpecialArmor(EnumSubTypeArmor.LEGGINGS, EnumTypeArmor.NANO));
        IUItem.quantum_boots = new DataSimpleItem<>(Identifier.tryBuild("armour", "quantum_boots"), () -> new ItemSpecialArmor(EnumSubTypeArmor.BOOTS, EnumTypeArmor.QUANTUM));
        IUItem.quantum_chestplate = new DataSimpleItem<>(Identifier.tryBuild("armour", "quantum_chestplate"), () -> new ItemSpecialArmor(EnumSubTypeArmor.CHESTPLATE, EnumTypeArmor.QUANTUM));
        IUItem.quantum_helmet = new DataSimpleItem<>(Identifier.tryBuild("armour", "quantum_helmet"), () -> new ItemSpecialArmor(EnumSubTypeArmor.HELMET, EnumTypeArmor.QUANTUM));
        IUItem.quantum_leggings = new DataSimpleItem<>(Identifier.tryBuild("armour", "quantum_leggings"), () -> new ItemSpecialArmor(EnumSubTypeArmor.LEGGINGS, EnumTypeArmor.QUANTUM));
        IUItem.chainsaw = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "chainsaw"), key -> new ItemEnergyInstruments(key, EnumTypeInstruments.CHAINSAW, EnumVarietyInstruments.CHAINSAW, "chainsaw"));
        IUItem.vajra = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "vajra"), key -> new ItemEnergyInstruments(key, EnumTypeInstruments.VAJRA, EnumVarietyInstruments.VAJRA, "vajra"));
        IUItem.ult_vajra = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "ult_vajra"), key -> new ItemEnergyInstruments(key, EnumTypeInstruments.ULT_VAJRA, EnumVarietyInstruments.VAJRA, "ult_vajra"));

        IUItem.GraviTool = new DataSimpleItem<>(Identifier.tryBuild("gravitool", "gravitool".toLowerCase()), () -> new ItemGraviTool());
        IUItem.drill = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "drill"), key -> new ItemEnergyInstruments(key, EnumTypeInstruments.SIMPLE_DRILL, EnumVarietyInstruments.SIMPLE, "drill"));
        IUItem.diamond_drill = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "diamond_drill"), key -> new ItemEnergyInstruments(key, EnumTypeInstruments.DIAMOND_DRILL, EnumVarietyInstruments.DIAMOND,
                "diamond_drill"
        ));
        IUItem.nanodrill = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "nanodrill"), key -> new ItemEnergyInstruments(key, EnumTypeInstruments.DRILL, EnumVarietyInstruments.NANO, "nanodrill"));
        IUItem.quantumdrill = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "quantumdrill"), key -> new ItemEnergyInstruments(key,
                EnumTypeInstruments.DRILL,
                EnumVarietyInstruments.QUANTUM,
                "quantumdrill"
        ));
        IUItem.spectraldrill = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "spectraldrill"), key -> new ItemEnergyInstruments(key,
                EnumTypeInstruments.DRILL,
                EnumVarietyInstruments.SPECTRAL,
                "spectraldrill"
        ));
        IUItem.nanopickaxe = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "nanopickaxe"), key -> new ItemEnergyInstruments(key, EnumTypeInstruments.PICKAXE, EnumVarietyInstruments.NANO, "nanopickaxe"));
        IUItem.nanoshovel = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "nanoshovel"), key -> new ItemEnergyInstruments(key, EnumTypeInstruments.SHOVEL, EnumVarietyInstruments.NANO, "nanoshovel"));
        IUItem.nanoaxe = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "nanoaxe"), key -> new ItemEnergyInstruments(key, EnumTypeInstruments.AXE, EnumVarietyInstruments.NANO, "nanoaxe"));
        IUItem.quantumpickaxe = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "quantumpickaxe"), key -> new ItemEnergyInstruments(key,
                EnumTypeInstruments.PICKAXE,
                EnumVarietyInstruments.QUANTUM,
                "quantumpickaxe"
        ));
        IUItem.quantumshovel = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "quantumshovel"), key -> new ItemEnergyInstruments(key,
                EnumTypeInstruments.SHOVEL,
                EnumVarietyInstruments.QUANTUM,
                "quantumshovel"
        ));
        IUItem.quantumaxe = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "quantumaxe"), key -> new ItemEnergyInstruments(key, EnumTypeInstruments.AXE, EnumVarietyInstruments.QUANTUM, "quantumaxe"));
        IUItem.spectralpickaxe = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "spectralpickaxe"), key -> new ItemEnergyInstruments(key,
                EnumTypeInstruments.PICKAXE,
                EnumVarietyInstruments.SPECTRAL,
                "spectralpickaxe"
        ));
        IUItem.perfect_drill = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "ultDDrill".toLowerCase()), key -> new ItemEnergyInstruments(key,
                EnumTypeInstruments.PERFECT_DRILL,
                EnumVarietyInstruments.PERFECT_DRILL,
                "ultDDrill"
        ));
        IUItem.spectralshovel = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "spectralshovel"), key -> new ItemEnergyInstruments(key,
                EnumTypeInstruments.SHOVEL,
                EnumVarietyInstruments.SPECTRAL,
                "spectralshovel"
        ));
        IUItem.spectralaxe = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "spectralaxe"), key -> new ItemEnergyInstruments(key, EnumTypeInstruments.AXE, EnumVarietyInstruments.SPECTRAL, "spectralaxe"));
        IUItem.nano_bow = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "nano_bow"), key -> new ItemEnergyBow(key,
                "nano_bow",
                0,
                2,
                5000,
                50000,
                1f
        ));
        IUItem.quantum_bow = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "quantum_bow"), key -> new ItemEnergyBow(key,
                "quantum_bow",
                0,
                3,
                25000,
                80000,
                2f
        ));
        IUItem.spectral_bow = new DataSimpleItem<>(Identifier.tryBuild("energy_tools", "spectral_bow"), key -> new ItemEnergyBow(key,
                "spectral_bow",
                0,
                4,
                50000,
                150000,
                4f
        ));
        IUItem.ruby_pickaxe = new DataSimpleItem<>(Identifier.tryBuild("", "ruby_pickaxe"), () -> new ItemPickaxe("ruby_pickaxe"));
        IUItem.topaz_pickaxe = new DataSimpleItem<>(Identifier.tryBuild("", "topaz_pickaxe"), () -> new ItemPickaxe("topaz_pickaxe"));
        IUItem.sapphire_pickaxe = new DataSimpleItem<>(Identifier.tryBuild("", "sapphire_pickaxe"), () -> new ItemPickaxe("sapphire_pickaxe"));
        IUItem.ruby_axe = new DataSimpleItem<>(Identifier.tryBuild("", "ruby_axe"), () -> new ItemAxe("ruby_axe"));
        IUItem.topaz_axe = new DataSimpleItem<>(Identifier.tryBuild("", "topaz_axe"), () -> new ItemAxe("topaz_axe"));
        IUItem.sapphire_axe = new DataSimpleItem<>(Identifier.tryBuild("", "sapphire_axe"), () -> new ItemAxe("sapphire_axe"));
        IUItem.ruby_shovel = new DataSimpleItem<>(Identifier.tryBuild("", "ruby_shovel"), () -> new ItemShovel("ruby_shovel"));
        IUItem.topaz_shovel = new DataSimpleItem<>(Identifier.tryBuild("", "topaz_shovel"), () -> new ItemShovel("topaz_shovel"));
        IUItem.sapphire_shovel = new DataSimpleItem<>(Identifier.tryBuild("", "sapphire_shovel"), () -> new ItemShovel("sapphire_shovel"));
        IUItem.creativeBattery = new DataSimpleItem<>(Identifier.tryBuild("battery", "creative_battery"), key -> new ItemCreativeBattery(key, false));
        IUItem.creativeBatteryWireless = new DataSimpleItem<>(Identifier.tryBuild("battery", "creative_battery_wireless"), key -> new ItemCreativeBattery(key, true));
        IUItem.creativeTomeResearch = new DataSimpleItem<>(Identifier.tryBuild("", "creative_tome_research"), ItemCreativeTomeResearchSpace::new);

    }

    private static void registerBlocks() {
        IUItem.sprayer = new DataSimpleItem<>(Identifier.tryBuild("tools", "foam_sprayer"), ItemSprayer::new);
        IUItem.ore = new DataBlock<>(BlockOre.Type.class, BlockOre.class, ItemBlockOre.class);
        IUItem.ore2 = new DataBlock<>(BlockOres2.Type.class, BlockOres2.class, ItemBlockOre2.class);
        IUItem.ore3 = new DataBlock<>(BlockOres3.Type.class, BlockOres3.class, ItemBlockOre3.class);
        IUItem.classic_ore = new DataBlock<>(BlockClassicOre.Type.class, BlockClassicOre.class, ItemBlockClassicOre.class);
        IUItem.toriyore = new DataBlock<>(BlockThoriumOre.Type.class, BlockThoriumOre.class, ItemBlockThoriumOre.class);
        IUItem.mineral = new DataBlock<>(BlockMineral.Type.class, BlockMineral.class, ItemBlockMineral.class);
        IUItem.apatite = new DataBlock<>(BlockApatite.Type.class, BlockApatite.class, ItemBlockApatite.class);
        IUItem.humus = new DataBlock<>(BlockHumus.Type.class, BlockHumus.class, ItemBlockHumus.class);
        IUItem.heavyore = new DataBlock<>(BlockHeavyOre.Type.class, BlockHeavyOre.class, ItemBlockHeavyOre.class);
        IUItem.blockResource = new DataBlock<>(BlockResource.Type.class, BlockResource.class, ItemBlockResource.class);
        IUItem.blockRubberWoods = new DataBlock<>(BlockPlanksRubberWood.Type.class, BlockPlanksRubberWood.class, ItemBlockRubberPlanks.class);

        IUItem.rubWood = new DataMultiBlock<>(BlockRubWood.RubberWoodState.class, BlockRubWood.class, ItemBlockRubWood.class);
        IUItem.swampRubWood = new DataMultiBlock<>(BlockSwampRubWood.RubberWoodState.class, BlockSwampRubWood.class, ItemBlockSwampRubWood.class);
        IUItem.tropicalRubWood = new DataMultiBlock<>(BlockTropicalRubWood.RubberWoodState.class, BlockTropicalRubWood.class, ItemBlockTropicalRubWood.class);
        IUItem.rubberSapling = new DataSimpleBlock<>(RubberSapling::new, ItemBlockRubberSapling::new, "sapling", "rubber_sapling");
        IUItem.foam = new DataBlock<>(BlockFoam.FoamType.class, BlockFoam.class, ItemBlockFoam.class);
        IUItem.blockdeposits = new DataBlock<>(BlockDeposits.Type.class, BlockDeposits.class, ItemBlockDeposits.class);
        IUItem.blockdeposits1 = new DataBlock<>(BlockDeposits1.Type.class, BlockDeposits1.class, ItemBlockDeposits1.class);
        IUItem.oilblock = new DataBlock<>(BlockOil.Type.class, BlockOil.class, ItemBlockOil.class);
        IUItem.gasBlock = new DataBlock<>(BlockGas.Type.class, BlockGas.class, ItemBlockGas.class);
        IUItem.blockdeposits2 = new DataBlock<>(BlockDeposits2.Type.class, BlockDeposits2.class, ItemBlockDeposits2.class);
        IUItem.preciousore = new DataBlock<>(BlockPreciousOre.Type.class, BlockPreciousOre.class, ItemBlockPreciousOre.class);
        IUItem.alloysblock = new DataBlock<>(BlocksAlloy.Type.class, BlocksAlloy.class, ItemBlockAlloy.class);
        IUItem.basalts = new DataBlock<>(BlockBasalts.Type.class, BlockBasalts.class, ItemBlockBasalts.class);
        IUItem.preciousblock = new DataBlock<>(BlockPrecious.Type.class, BlockPrecious.class, ItemBlockPrecious.class);
        IUItem.space_ore = new DataBlock<>(BlockSpace.Type.class, BlockSpace.class, ItemBlockSpace.class);
        IUItem.space_ore1 = new DataBlock<>(BlockSpace1.Type.class, BlockSpace1.class, ItemBlockSpace1.class);
        IUItem.space_ore2 = new DataBlock<>(BlockSpace2.Type.class, BlockSpace2.class, ItemBlockSpace2.class);
        IUItem.space_ore3 = new DataBlock<>(BlockSpace3.Type.class, BlockSpace3.class, ItemBlockSpace3.class);
        IUItem.asteroid_ore = new DataBlock<>(BlockAsteroidOre.Type.class, BlockAsteroidOre.class, ItemBlockAsteroidOre.class);
        IUItem.asteroid_ore1 = new DataBlock<>(BlockAsteroidOre1.Type.class, BlockAsteroidOre1.class, ItemBlockAsteroidOre1.class);
        IUItem.asteroid_ore2 = new DataBlock<>(BlockAsteroidOre2.Type.class, BlockAsteroidOre2.class, ItemBlockAsteroidOre2.class);
        IUItem.asteroid_ore3 = new DataBlock<>(BlockAsteroidOre3.Type.class, BlockAsteroidOre3.class, ItemBlockAsteroidOre3.class);
        IUItem.deep_ore = new DataBlock<>(BlockDeepOre.Type.class, BlockDeepOre.class, ItemBlockDeepOre.class);
        IUItem.deep_ore1 = new DataBlock<>(BlockDeepOre1.Type.class, BlockDeepOre1.class, ItemBlockDeepOre1.class);
        IUItem.deep_ore2 = new DataBlock<>(BlockDeepOre2.Type.class, BlockDeepOre2.class, ItemBlockDeepOre2.class);
        IUItem.deep_ore3 = new DataBlock<>(BlockDeepOre3.Type.class, BlockDeepOre3.class, ItemBlockDeepOre3.class);
        IUItem.nuclear_bomb = new DataBlock<>(BlockNuclearBomb.Type.class, BlockNuclearBomb.class, ItemBlockNuclearBomb.class);
        IUItem.space_stone = new DataBlock<>(BlockSpaceStone.Type.class, BlockSpaceStone.class, ItemBlockSpaceStone.class);
        IUItem.space_stone1 = new DataBlock<>(BlockSpaceStone1.Type.class, BlockSpaceStone1.class, ItemBlockSpaceStone1.class);
        IUItem.space_cobblestone = new DataBlock<>(BlockSpaceCobbleStone.Type.class, BlockSpaceCobbleStone.class, ItemBlockSpaceCobbleStone.class);
        IUItem.space_cobblestone1 = new DataBlock<>(BlockSpaceCobbleStone1.Type.class, BlockSpaceCobbleStone1.class, ItemBlockSpaceCobbleStone1.class);
        IUItem.rawsBlock = new DataBlock<>(BlockRaws.Type.class, BlockRaws.class, ItemBlockRaws.class);

        IUItem.basaltheavyore = new DataBlock<>(BlockBasaltHeavyOre.Type.class, BlockBasaltHeavyOre.class, ItemBlockBasaltHeavyOre.class);
        IUItem.basaltheavyore1 = new DataBlock<>(BlockBasaltHeavyOre1.Type.class, BlockBasaltHeavyOre1.class, ItemBlockBasaltHeavyOre1.class);
        IUItem.alloysblock1 = new DataBlock<>(BlocksAlloy1.Type.class, BlocksAlloy1.class, ItemBlockAlloy1.class);
        IUItem.block = new DataBlock<>(BlocksIngot.Type.class, BlocksIngot.class, ItemBlockIngot.class);
        IUItem.block1 = new DataBlock<>(BlockIngots1.Type.class, BlockIngots1.class, ItemBlockIngot1.class);
        IUItem.block2 = new DataBlock<>(BlockIngots2.Type.class, BlockIngots2.class, ItemBlockIngot2.class);
        IUItem.leaves = new DataSimpleBlock<>(RubberLeaves::new, ItemBlockLeaves::new, "leaves", "leaves");
        IUItem.radiationore = new DataBlock<>(BlocksRadiationOre.Type.class, BlocksRadiationOre.class, ItemBlockRadiationOre.class);
        IUItem.glass = new DataBlock<>(BlockTexGlass.Type.class, BlockTexGlass.class, ItemBlockTexGlass.class);
        IUItem.sootBlock = new DataBlock<>(SootBlock.Type.class, SootBlock.class, ItemBlockSoot.class);
        IUItem.radiationDustBlock = new DataBlock<>(RadiationDustBlock.Type.class, RadiationDustBlock.class, ItemBlockRadiationDust.class);

    }

    private static void registerVillagers() {
        VillagerInit.init();
    }

    private static void registerItemBeforeBlocks() {

        IUItem.crafting_elements = new DataItem<>(ItemCraftingElements.Types.class, ItemCraftingElements.class);
        IUItem.basecircuit = new DataItem<>(ItemBaseCircuit.Types.class, ItemBaseCircuit.class);
        IUItem.casing = new DataItem<>(ItemCasing.Types.class, ItemCasing.class);
        IUItem.nuclear_res = new DataItem<>(ItemNuclearResource.Types.class, ItemNuclearResource.class);
        IUItem.crops = new DataItem<>(ItemCrops.Types.class, ItemCrops.class);
        IUItem.crushed = new DataItem<>(ItemCrushed.Types.class, ItemCrushed.class);
        IUItem.genome_bee = new DataItem<>(ItemBeeGenome.Types.class, ItemBeeGenome.class);
        IUItem.genome_crop = new DataItem<>(ItemCropGenome.Types.class, ItemCropGenome.class);

        IUItem.purifiedcrushed = new DataItem<>(ItemPurifiedCrushed.Types.class, ItemPurifiedCrushed.class);

        IUItem.iuingot = new DataItem<>(ItemIngots.ItemIngotsTypes.class, ItemIngots.class);
        IUItem.nugget = new DataItem<>(ItemNugget.Types.class, ItemNugget.class);
        IUItem.plate = new DataItem<>(ItemPlate.Types.class, ItemPlate.class);
        IUItem.smalldust = new DataItem<>(ItemSmallDust.Types.class, ItemSmallDust.class);
        IUItem.sunnarium = new DataItem<>(ItemSunnarium.Types.class, ItemSunnarium.class);
        IUItem.sunnariumpanel = new DataItem<>(ItemSunnariumPanel.Types.class, ItemSunnariumPanel.class);
        IUItem.paints = new DataItem<>(ItemPaints.Types.class, ItemPaints.class);
        IUItem.spawnermodules = new DataItem<>(ItemSpawnerModules.Types.class, ItemSpawnerModules.class);
        IUItem.module7 = new DataItem<>(ItemAdditionModule.Types.class, ItemAdditionModule.class);
        IUItem.module6 = new DataItem<>(ItemModuleTypePanel.Types.class, ItemModuleTypePanel.class);
        IUItem.module5 = new DataItem<>(ItemModuleType.Types.class, ItemModuleType.class);

        IUItem.basemodules = new DataItem<>(ItemBaseModules.Types.class, ItemBaseModules.class);
        IUItem.iudust = new DataItem<>(ItemDust.ItemDustTypes.class, ItemDust.class);
        IUItem.jarBees = new DataItem<>(ItemJarBees.Types.class, ItemJarBees.class);
        IUItem.doubleplate = new DataItem<>(ItemDoublePlate.ItemDoublePlateTypes.class, ItemDoublePlate.class);
        IUItem.gear = new DataItem<>(ItemGear.Types.class, ItemGear.class);
        IUItem.core = new DataItem<>(ItemCore.Types.class, ItemCore.class);
        IUItem.pellets = new DataItem<>(RadiationPellets.Types.class, RadiationPellets.class);
        IUItem.radiationresources = new DataItem<>(RadiationResources.Types.class, RadiationResources.class);
        IUItem.agricultural_analyzer = new DataSimpleItem<>(Identifier.tryBuild("tools", "agricultural_analyzer"), ItemAgriculturalAnalyzer::new);

        IUItem.bee_analyzer = new DataSimpleItem<>(Identifier.tryBuild("tools", "bee_analyzer"), ItemBeeAnalyzer::new);
        IUItem.rotorupgrade_schemes = new DataSimpleItem<>(Identifier.tryBuild("", "rotorupgrade_schemes"), IUItemBase::new);
        IUItem.spectral_box = new DataSimpleItem<>(Identifier.tryBuild("", "spectral_box"), IUItemBase::new);
        IUItem.adv_spectral_box = new DataSimpleItem<>(Identifier.tryBuild("", "adv_spectral_box"), IUItemBase::new);
        IUItem.leadbox = new DataSimpleItem<>(Identifier.tryBuild("bags", "lead_box"), ItemLeadBox::new);
        IUItem.antiairpollution = new DataSimpleItem<>(Identifier.tryBuild("", "antiairpollution"), key -> new IUItemBase(key, IUCore.ModuleTab));
        IUItem.antiairpollution1 = new DataSimpleItem<>(Identifier.tryBuild("", "antiairpollution1"), key -> new IUItemBase(key, IUCore.ModuleTab));
        IUItem.antisoilpollution = new DataSimpleItem<>(Identifier.tryBuild("", "antisoilpollution"), key -> new IUItemBase(key, IUCore.ModuleTab));
        IUItem.antisoilpollution1 = new DataSimpleItem<>(Identifier.tryBuild("", "antisoilpollution1"), key -> new IUItemBase(key, IUCore.ModuleTab));


        IUItem.coal_chunk1 = new DataSimpleItem<>(Identifier.tryBuild("", "coal_chunk"), IUItemBase::new);
        IUItem.compresscarbon = new DataSimpleItem<>(Identifier.tryBuild("", "compresscarbon"), IUItemBase::new);
        IUItem.compressAlloy = new DataSimpleItem<>(Identifier.tryBuild("", "compresscarbonultra"), IUItemBase::new);
        IUItem.photoniy = new DataSimpleItem<>(Identifier.tryBuild("", "photoniy"), IUItemBase::new);
        IUItem.photoniy_ingot = new DataSimpleItem<>(Identifier.tryBuild("", "photoniy_ingot"), IUItemBase::new);
        IUItem.compressIridiumplate = new DataSimpleItem<>(Identifier.tryBuild("", "quantumitems2"), IUItemBase::new);
        IUItem.advQuantumtool = new DataSimpleItem<>(Identifier.tryBuild("", "quantumitems3"), IUItemBase::new);
        IUItem.canister = new DataSimpleItem<>(Identifier.tryBuild("tools", "canister"), ItemCanister::new);

        IUItem.radioprotector = new DataSimpleItem<>(Identifier.tryBuild("tools", "radioprotector"), ItemRadioprotector::new);
        IUItem.expmodule = new DataSimpleItem<>(Identifier.tryBuild("", "expmodule"), key -> new IUItemBase(key, IUCore.ModuleTab));
        IUItem.doublecompressIridiumplate = new DataSimpleItem<>(Identifier.tryBuild("", "quantumitems4"), IUItemBase::new);
        IUItem.nanoBox = new DataSimpleItem<>(Identifier.tryBuild("", "nanobox"), IUItemBase::new);
        IUItem.module_schedule = new DataSimpleItem<>(Identifier.tryBuild("", "module_schedule"), IUItemBase::new);
        IUItem.quantumtool = new DataSimpleItem<>(Identifier.tryBuild("", "quantumitems6"), IUItemBase::new);
        IUItem.advnanobox = new DataSimpleItem<>(Identifier.tryBuild("", "quantumitems7"), IUItemBase::new);
        IUItem.neutronium = new DataSimpleItem<>(Identifier.tryBuild("", "neutronium"), IUItemBase::new);
        IUItem.plast = new DataSimpleItem<>(Identifier.tryBuild("", "plast"), IUItemBase::new);
        IUItem.module_stack = new DataSimpleItem<>(Identifier.tryBuild("", "module_stack"), key -> new IUItemBase(key, IUCore.ModuleTab));
        IUItem.module_quickly = new DataSimpleItem<>(Identifier.tryBuild("", "module_quickly"), key -> new IUItemBase(key, IUCore.ModuleTab));
        IUItem.module_storage = new DataSimpleItem<>(Identifier.tryBuild("", "module_storage"), key -> new IUItemBase(key, IUCore.ModuleTab));
        IUItem.module_infinity_water = new DataSimpleItem<>(Identifier.tryBuild("", "module_infinity_water"), key -> new IUItemBase(key, IUCore.ModuleTab));
        IUItem.module_separate = new DataSimpleItem<>(Identifier.tryBuild("", "module_separate"), key -> new IUItemBase(key, IUCore.ModuleTab));
        IUItem.plastic_plate = new DataSimpleItem<>(Identifier.tryBuild("", "plastic_plate"), IUItemBase::new);

        IUItem.doublescrapBox = new DataSimpleItem<>(Identifier.tryBuild("", "doublescrapbox"), IUItemBase::new);
        IUItem.quarrymodule = new DataSimpleItem<>(Identifier.tryBuild("", "quarrymodule"), key -> new IUItemBase(key, IUCore.ModuleTab));
        IUItem.analyzermodule = new DataSimpleItem<>(Identifier.tryBuild("", "analyzermodule"), key -> new IUItemBase(key, IUCore.ModuleTab));


        IUItem.componentVent = new DataSimpleItem<>(Identifier.tryBuild("reactors", "component_vent"), key -> new ItemComponentVent(key, 1, 3));
        IUItem.adv_componentVent = new DataSimpleItem<>(Identifier.tryBuild("reactors", "adv_component_vent"), key -> new ItemComponentVent(key, 2, 4));
        IUItem.imp_componentVent = new DataSimpleItem<>(Identifier.tryBuild("reactors", "imp_component_vent"), key -> new ItemComponentVent(key, 3, 5));
        IUItem.per_componentVent = new DataSimpleItem<>(Identifier.tryBuild("reactors", "per_component_vent"), key -> new ItemComponentVent(key, 4, 6));

        IUItem.proton_energy_coupler = new DataSimpleItem<>(Identifier.tryBuild("reactors", "proton_energy_coupler"), key -> new ItemEnergyCoupler(key, 3600 * 4, 1, 0.10));
        IUItem.adv_proton_energy_coupler = new DataSimpleItem<>(Identifier.tryBuild("reactors", "adv_proton_energy_coupler"), key -> new ItemEnergyCoupler(key, 3600 * 8, 2, 0.20));
        IUItem.imp_proton_energy_coupler = new DataSimpleItem<>(Identifier.tryBuild("reactors", "imp_proton_energy_coupler"), key -> new ItemEnergyCoupler(key, 3600 * 14, 3, 0.30));
        IUItem.per_proton_energy_coupler = new DataSimpleItem<>(Identifier.tryBuild("reactors", "per_proton_energy_coupler"), key -> new ItemEnergyCoupler(key, 3600 * 22, 4, 0.40));

        IUItem.neutron_protector = new DataSimpleItem<>(Identifier.tryBuild("reactors", "neutron_protector"), key -> new ItemNeutronProtector(key, 3600 * 16, 1));
        IUItem.adv_neutron_protector = new DataSimpleItem<>(Identifier.tryBuild("reactors", "adv_neutron_protector"), key -> new ItemNeutronProtector(key, 3600 * 48, 2));
        IUItem.imp_neutron_protector = new DataSimpleItem<>(Identifier.tryBuild("reactors", "imp_neutron_protector"), key -> new ItemNeutronProtector(key, 3600 * 72, 3));
        IUItem.per_neutron_protector = new DataSimpleItem<>(Identifier.tryBuild("reactors", "per_neutron_protector"), key -> new ItemNeutronProtector(key, 3600 * 96, 4));

        IUItem.simple_capacitor_item = new DataSimpleItem<>(Identifier.tryBuild("capacitor", "simple_capacitor"), key -> new ItemCapacitor(key, 0, 0.02, 10000));
        IUItem.adv_capacitor_item = new DataSimpleItem<>(Identifier.tryBuild("capacitor", "adv_capacitor"), key -> new ItemCapacitor(key, 1, 0.04, 15000));
        IUItem.imp_capacitor_item = new DataSimpleItem<>(Identifier.tryBuild("capacitor", "imp_capacitor"), key -> new ItemCapacitor(key, 2, 0.08, 20000));
        IUItem.per_capacitor_item = new DataSimpleItem<>(Identifier.tryBuild("capacitor", "per_capacitor"), key -> new ItemCapacitor(key, 3, 0.12, 30000));

        IUItem.simple_exchanger_item = new DataSimpleItem<>(Identifier.tryBuild("exchanger", "simple_exchanger"), key -> new ItemExchanger(key, 0, 0.05, 10000));
        IUItem.adv_exchanger_item = new DataSimpleItem<>(Identifier.tryBuild("exchanger", "adv_exchanger"), key -> new ItemExchanger(key, 1, 0.1, 15000));
        IUItem.imp_exchanger_item = new DataSimpleItem<>(Identifier.tryBuild("exchanger", "imp_exchanger"), key -> new ItemExchanger(key, 2, 0.15, 20000));
        IUItem.per_exchanger_item = new DataSimpleItem<>(Identifier.tryBuild("exchanger", "per_exchanger"), key -> new ItemExchanger(key, 3, 0.2, 30000));

        IUItem.protonshard = new DataSimpleItem<>(Identifier.tryBuild("reactors", "protonshard"), ItemRadioactive::new);
        IUItem.proton = new DataSimpleItem<>(Identifier.tryBuild("reactors", "proton"), ItemRadioactive::new);
        IUItem.toriy = new DataSimpleItem<>(Identifier.tryBuild("reactors", "toriy"), ItemRadioactive::new);

        IUItem.capacitor = new DataSimpleItem<>(Identifier.tryBuild("reactors", "capacitor"), key -> new ItemReactorCapacitor(key, 25000, 1, 4));
        IUItem.adv_capacitor = new DataSimpleItem<>(Identifier.tryBuild("reactors", "adv_capacitor"), key -> new ItemReactorCapacitor(key, 50000, 2, 6));
        IUItem.imp_capacitor = new DataSimpleItem<>(Identifier.tryBuild("reactors", "imp_capacitor"), key -> new ItemReactorCapacitor(key, 100000, 3, 8));
        IUItem.per_capacitor = new DataSimpleItem<>(Identifier.tryBuild("reactors", "per_capacitor"), key -> new ItemReactorCapacitor(key, 200000, 4, 12));
        IUItem.coolant = new DataSimpleItem<>(Identifier.tryBuild("reactors", "coolant"), key -> new ItemReactorCoolant(key, 1, 100000, 2));
        IUItem.adv_coolant = new DataSimpleItem<>(Identifier.tryBuild("reactors", "adv_coolant"), key -> new ItemReactorCoolant(key, 2, 250000, 4));
        IUItem.imp_coolant = new DataSimpleItem<>(Identifier.tryBuild("reactors", "imp_coolant"), key -> new ItemReactorCoolant(key, 3, 500000, 7));


        IUItem.heat_exchange = new DataSimpleItem<>(Identifier.tryBuild("reactors", "heat_exchange"), key -> new ItemReactorHeatExchanger(key, 2500, 1, 10, 0.8));
        IUItem.adv_heat_exchange = new DataSimpleItem<>(Identifier.tryBuild("reactors", "adv_heat_exchange"), key -> new ItemReactorHeatExchanger(key, 5000, 2, 12, 0.75));
        IUItem.imp_heat_exchange = new DataSimpleItem<>(Identifier.tryBuild("reactors", "imp_heat_exchange"), key -> new ItemReactorHeatExchanger(key, 7500, 3, 15, 0.6));
        IUItem.per_heat_exchange = new DataSimpleItem<>(Identifier.tryBuild("reactors", "per_heat_exchange"), key -> new ItemReactorHeatExchanger(key, 10000, 4, 20, 0.45));


        IUItem.reactor_plate = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactor_plate"), key -> new ItemReactorPlate(key, 1, 2));
        IUItem.adv_reactor_plate = new DataSimpleItem<>(Identifier.tryBuild("reactors", "adv_reactor_plate"), key -> new ItemReactorPlate(key, 2, 1.5));
        IUItem.imp_reactor_plate = new DataSimpleItem<>(Identifier.tryBuild("reactors", "imp_reactor_plate"), key -> new ItemReactorPlate(key, 3, 1.25));
        IUItem.per_reactor_plate = new DataSimpleItem<>(Identifier.tryBuild("reactors", "per_reactor_plate"), key -> new ItemReactorPlate(key, 4, 1));


        IUItem.vent = new DataSimpleItem<>(Identifier.tryBuild("reactors", "vent"), key -> new ItemReactorVent(key, 2500, 1, 8, 0.9, 4));
        IUItem.adv_Vent = new DataSimpleItem<>(Identifier.tryBuild("reactors", "adv_vent"), key -> new ItemReactorVent(key, 4000, 2, 10, 0.85, 7));
        IUItem.imp_Vent = new DataSimpleItem<>(Identifier.tryBuild("reactors", "imp_vent"), key -> new ItemReactorVent(key, 5000, 3, 14, 0.8, 11));
        IUItem.per_Vent = new DataSimpleItem<>(Identifier.tryBuild("reactors", "per_vent"), key -> new ItemReactorVent(key, 6000, 4, 20, 0.75, 15));


        IUItem.fan = new DataSimpleItem<>(Identifier.tryBuild("fan", "fan"), key -> new ItemsFan(key, 2000, 0, 1, 2));
        IUItem.adv_fan = new DataSimpleItem<>(Identifier.tryBuild("fan", "adv_fan"), key -> new ItemsFan(key, 5000, 1, 2, 4));
        IUItem.imp_fan = new DataSimpleItem<>(Identifier.tryBuild("fan", "imp_fan"), key -> new ItemsFan(key, 7500, 2, 4, 9));
        IUItem.per_fan = new DataSimpleItem<>(Identifier.tryBuild("fan", "per_fan"), key -> new ItemsFan(key, 10000, 3, 6, 15));


        IUItem.impBatChargeCrystal = new DataSimpleItem<>(Identifier.tryBuild("battery", "itemadvbatchargecrystal"), key -> new ItemBattery(key, 100000000, 32368D, 5, true));
        IUItem.perBatChargeCrystal = new DataSimpleItem<>(Identifier.tryBuild("battery", "itembatchargecrystal"), key -> new ItemBattery(key, 100000000 * 4, 129472D, 6, true));
        IUItem.AdvlapotronCrystal = new DataSimpleItem<>(Identifier.tryBuild("battery", "itembatlamacrystal"), key -> new ItemBattery(key, 100000000, 8092.0D, 4, false));

        IUItem.reBattery = new DataSimpleItem<>(Identifier.tryBuild("battery", "re_battery"), key -> new ItemBattery(key, 100000.0, 256.0, 2));
        IUItem.energy_crystal = new DataSimpleItem<>(Identifier.tryBuild("battery", "energy_crystal"), key -> new ItemBattery(key, 1000000.0, 2048.0, 3));
        IUItem.lapotron_crystal = new DataSimpleItem<>(Identifier.tryBuild("battery", "lapotron_crystal"), key -> new ItemBattery(key, 1.0E7, 8092.0, 4));
        IUItem.charging_re_battery = new DataSimpleItem<>(Identifier.tryBuild("battery", "charging_re_battery"), key -> new ItemBattery(key, 40000.0, 128.0, 1, true));
        IUItem.advanced_charging_re_battery = new DataSimpleItem<>(Identifier.tryBuild("battery", "advanced_charging_re_battery"), key -> new ItemBattery(key, 400000.0, 1024.0, 2, true));
        IUItem.charging_energy_crystal = new DataSimpleItem<>(Identifier.tryBuild("battery", "charging_energy_crystal"), key -> new ItemBattery(key, 4000000.0, 8192.0, 3, true));
        IUItem.charging_lapotron_crystal = new DataSimpleItem<>(Identifier.tryBuild("battery", "charging_lapotron_crystal"), key -> new ItemBattery(key, 4.0E7, 32768.0, 4, true));
        IUItem.advBattery = new DataSimpleItem<>(Identifier.tryBuild("battery", "advanced_re_battery"), key -> new ItemBattery(key, 10000.0, 100.0, 1));


        IUItem.pump = new DataSimpleItem<>(Identifier.tryBuild("pumps", "pump"), key -> new ItemsPumps(key, 2000, 0, 1, 2));
        IUItem.adv_pump = new DataSimpleItem<>(Identifier.tryBuild("pumps", "adv_pump"), key -> new ItemsPumps(key, 5000, 1, 2, 4));
        IUItem.imp_pump = new DataSimpleItem<>(Identifier.tryBuild("pumps", "imp_pump"), key -> new ItemsPumps(key, 7500, 2, 4, 9));
        IUItem.per_pump = new DataSimpleItem<>(Identifier.tryBuild("pumps", "per_pump"), key -> new ItemsPumps(key, 10000, 3, 6, 15));

        IUItem.anode = new DataSimpleItem<>(Identifier.tryBuild("chemistry", "anode"), key -> new ItemChemistry(key, 40000));
        IUItem.cathode = new DataSimpleItem<>(Identifier.tryBuild("chemistry", "cathode"), key -> new ItemChemistry(key, 40000));
        IUItem.adv_anode = new DataSimpleItem<>(Identifier.tryBuild("chemistry", "adv_anode"), key -> new ItemChemistry(key, 350000));
        IUItem.adv_cathode = new DataSimpleItem<>(Identifier.tryBuild("chemistry", "adv_cathode"), key -> new ItemChemistry(key, 350000));

        IUItem.reactorprotonSimple = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorprotonsimple"), key -> new ItemBaseRod(key, 1,
                95, 6, 3
        ));
        IUItem.reactorprotonDual = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorprotondual"), key -> new ItemBaseRod(key, 2,
                190, 6, 3
        ));
        IUItem.reactorprotonQuad = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorprotonquad"), key -> new ItemBaseRod(key, 4,
                380, 6, 3
        ));



        IUItem.reactortoriySimple = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactortoriysimple"), key -> new ItemBaseRod(key, 1,
                50, 3, 2
        ));
        IUItem.reactortoriyDual = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactortoriydual"), key -> new ItemBaseRod(key, 2,
                100, 3, 2
        ));
        IUItem.reactortoriyQuad = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactortoriyquad"), key -> new ItemBaseRod(key, 4,
                200, 3, 2
        ));



        IUItem.reactoramericiumSimple = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactoramericiumsimple"), key -> new ItemBaseRod(key, 1,
                80, (float) 4.5D, 2
        ));
        IUItem.reactoramericiumDual = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactoramericiumdual"), key -> new ItemBaseRod(key, 2,
                160, (float) 4.5D, 2
        ));
        IUItem.reactoramericiumQuad = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactoramericiumquad"), key -> new ItemBaseRod(key, 4,
                320, (float) 4.5D, 2
        ));



        IUItem.reactorneptuniumSimple = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorneptuniumsimple"), key -> new ItemBaseRod(key, 1,
                65, (float) 3.5D, 2
        ));
        IUItem.reactorneptuniumDual = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorneptuniumdual"), key -> new ItemBaseRod(key, 2,
                130, (float) 3.5D, 2
        ));
        IUItem.reactorneptuniumQuad = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorneptuniumquad"), key -> new ItemBaseRod(key, 4,
                260, (float) 3.5D, 2
        ));


        IUItem.reactorcuriumSimple = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorcuriumsimple"), key -> new ItemBaseRod(key, 1,
                100, (float) 9.5D, 3
        ));
        IUItem.reactorcuriumDual = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorcuriumdual"), key -> new ItemBaseRod(key, 2,
                200, (float) 9.5D, 3
        ));
        IUItem.reactorcuriumQuad = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorcuriumquad"), key -> new ItemBaseRod(key, 4,
                400, (float) 9.5D, 3
        ));



        IUItem.reactorcaliforniaSimple = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorcaliforniasimple"), key -> new ItemBaseRod(key, 1,
                120, (float) 18D, 3
        ));
        IUItem.reactorcaliforniaDual = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorcaliforniadual"), key -> new ItemBaseRod(key, 2,
                240, (float) 18D, 3
        ));
        IUItem.reactorcaliforniaQuad = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorcaliforniaquad"), key -> new ItemBaseRod(key, 4,
                480, (float) 18D, 3
        ));



        IUItem.reactorfermiumSimple = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorfermiumsimple"), key -> new ItemBaseRod(key, 1,
                230, (float) 26D, 4
        ));
        IUItem.reactorfermiumDual = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorfermiumdual"), key -> new ItemBaseRod(key, 2,
                460, (float) 26D, 4
        ));
        IUItem.reactorfermiumQuad = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorfermiumquad"), key -> new ItemBaseRod(key, 4,
                920, (float) 26D, 4
        ));



        IUItem.reactormendeleviumSimple = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactormendeleviumsimple"), key -> new ItemBaseRod(key, 1,
                260, (float) 36, 4
        ));
        IUItem.reactormendeleviumDual = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactormendeleviumdual"), key -> new ItemBaseRod(key, 2,
                520, (float) 36, 4
        ));
        IUItem.reactormendeleviumQuad = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactormendeleviumquad"), key -> new ItemBaseRod(key, 4,
                1050, (float) 36, 4
        ));

        IUItem.reactornobeliumSimple = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactornobeliumsimple"), key -> new ItemBaseRod(key, 1,
                285, (float) 49, 4
        ));
        IUItem.reactornobeliumDual = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactornobeliumdual"), key -> new ItemBaseRod(key, 2,
                590, (float) 49, 4
        ));
        IUItem.reactornobeliumQuad = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactornobeliumquad"), key -> new ItemBaseRod(key, 4,
                1200, (float) 49, 4
        ));



        IUItem.reactorlawrenciumSimple = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorlawrenciumsimple"), key -> new ItemBaseRod(key, 1,
                300, (float) 60, 4
        ));
        IUItem.reactorlawrenciumDual = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorlawrenciumdual"), key -> new ItemBaseRod(key, 2,
                620, (float) 60, 4
        ));
        IUItem.reactorlawrenciumQuad = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorlawrenciumquad"), key -> new ItemBaseRod(key, 4,
                1300, (float) 60, 4
        ));

        IUItem.reactorberkeliumSimple = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorberkeliumsimple"), key -> new ItemBaseRod(key, 1,
                150, (float) 20D, 4
        ));
        IUItem.reactorberkeliumDual = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorberkeliumdual"), key -> new ItemBaseRod(key, 2,
                300, (float) 20D, 4
        ));
        IUItem.reactorberkeliumQuad = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactorberkeliumquad"), key -> new ItemBaseRod(key, 4,
                600, (float) 20D, 4
        ));



        IUItem.reactoreinsteiniumSimple = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactoreinsteiniumsimple"), key -> new ItemBaseRod(key, 1,
                180, (float) 23D, 4
        ));
        IUItem.reactoreinsteiniumDual = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactoreinsteiniumdual"), key -> new ItemBaseRod(key, 2,
                360, (float) 23D, 4
        ));
        IUItem.reactoreinsteiniumQuad = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactoreinsteiniumquad"), key -> new ItemBaseRod(key, 4,
                720, (float) 23D, 4
        ));



        IUItem.reactoruran233Simple = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactoruran233simple"), key -> new ItemBaseRod(key, 1,
                35, (float) 3D, 1
        ));
        IUItem.reactoruran233Dual = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactoruran233dual"), key -> new ItemBaseRod(key, 2,
                70, (float) 3D, 1
        ));
        IUItem.reactoruran233Quad = new DataSimpleItem<>(Identifier.tryBuild("reactors", "reactoruran233quad"), key -> new ItemBaseRod(key, 4,
                140, (float) 3D, 1
        ));

        IUItem.uranium_fuel_rod = new DataSimpleItem<>(Identifier.tryBuild("reactors", "uranium_fuel_rod"), key -> new ItemBaseRod(key, 1,
                25, (float) 1.5, 1
        ));
        IUItem.dual_uranium_fuel_rod = new DataSimpleItem<>(Identifier.tryBuild("reactors", "dual_uranium_fuel_rod"), key -> new ItemBaseRod(key, 2,
                50, (float) 1.5, 1
        ));
        IUItem.quad_uranium_fuel_rod = new DataSimpleItem<>(Identifier.tryBuild("reactors", "quad_uranium_fuel_rod"), key -> new ItemBaseRod(key, 4,
                100, (float) 1.5, 1
        ));
        IUItem.mox_fuel_rod = new DataSimpleItem<>(Identifier.tryBuild("reactors", "mox_fuel_rod"), key -> new ItemBaseRod(key, 1,
                40, (float) 3.5, 1
        ));
        IUItem.dual_mox_fuel_rod = new DataSimpleItem<>(Identifier.tryBuild("reactors", "dual_mox_fuel_rod"), key -> new ItemBaseRod(key, 2,
                80, (float) 3.5, 1
        ));
        IUItem.quad_mox_fuel_rod = new DataSimpleItem<>(Identifier.tryBuild("reactors", "quad_mox_fuel_rod"), key -> new ItemBaseRod(key, 4,
                160, (float) 3.5, 1
        ));

        IUItem.frequency_transmitter = new DataSimpleItem<>(Identifier.tryBuild("tools", "frequency_transmitter"), ItemFrequencyTransmitter::new);

        IUItem.neutroniumingot = new DataSimpleItem<>(Identifier.tryBuild("", "neutroniumingot"), IUItemBase::new);
        IUItem.connect_item = new DataSimpleItem<>(Identifier.tryBuild("", "connect_item"), IUItemBase::new);
        IUItem.upgrademodule = new DataItem<>(ItemUpgradeModule.Types.class, ItemUpgradeModule.class);
        IUItem.module = new DataItem<>(com.denfop.items.ItemUpgradeModule.Types.class, com.denfop.items.ItemUpgradeModule.class);
        IUItem.module9 = new DataItem<>(ItemQuarryModule.CraftingTypes.class, ItemQuarryModule.class);
        IUItem.fluidCell = new DataSimpleItem<>(Identifier.tryBuild("itemcell", "itemcell"), ItemFluidCell::new);
        IUItem.smallFluidCell = new DataSimpleItem<>(Identifier.tryBuild("itemcell", "smallfluidcell"), ItemSmallFluidCell::new);
        IUItem.reinforcedFluidCell = new DataSimpleItem<>(Identifier.tryBuild("itemcell", "reinforcedfluidcell"), ItemReinforcedFluidCell::new);
        IUItem.latexPipette = new DataSimpleItem<>(Identifier.tryBuild("tools", "latex_pipette"), ItemLatexPipette::new);
        IUItem.itemCell1000 = new DataSimpleItem<>(Identifier.tryBuild("storage", "item_1000"), key -> new ItemCell(key, CellInfo.ITEM_1000));
        IUItem.itemCell4000 = new DataSimpleItem<>(Identifier.tryBuild("storage", "item_4000"), key -> new ItemCell(key, CellInfo.ITEM_4000));
        IUItem.itemCell16000 = new DataSimpleItem<>(Identifier.tryBuild("storage", "item_16000"), key -> new ItemCell(key, CellInfo.ITEM_16000));
        IUItem.itemCell64000 = new DataSimpleItem<>(Identifier.tryBuild("storage", "item_64000"), key -> new ItemCell(key, CellInfo.ITEM_64000));
        IUItem.itemCell256000 = new DataSimpleItem<>(Identifier.tryBuild("storage", "item_256000"), key -> new ItemCell(key, CellInfo.ITEM_256000));
        IUItem.itemCell1024000 = new DataSimpleItem<>(Identifier.tryBuild("storage", "item_1024000"), key -> new ItemCell(key, CellInfo.ITEM_1024000));
        IUItem.itemCell4096000 = new DataSimpleItem<>(Identifier.tryBuild("storage", "item_4096000"), key -> new ItemCell(key, CellInfo.ITEM_4096000));
        IUItem.itemCell16384000 = new DataSimpleItem<>(Identifier.tryBuild("storage", "item_16384000"), key -> new ItemCell(key, CellInfo.ITEM_16384000));
        IUItem.itemCell65536000 = new DataSimpleItem<>(Identifier.tryBuild("storage", "item_65536000"), key -> new ItemCell(key, CellInfo.ITEM_65536000));
        IUItem.itemCell262144000 = new DataSimpleItem<>(Identifier.tryBuild("storage", "item_262144000"), key -> new ItemCell(key, CellInfo.ITEM_262144000));
        IUItem.itemCell1048576000 = new DataSimpleItem<>(Identifier.tryBuild("storage", "item_1048576000"), key -> new ItemCell(key, CellInfo.ITEM_1048576000));
        IUItem.itemCell2097152000 = new DataSimpleItem<>(Identifier.tryBuild("storage", "item_2097152000"), key -> new ItemCell(key, CellInfo.ITEM_2097152000));

        IUItem.fluidCell1000 = new DataSimpleItem<>(Identifier.tryBuild("storage", "fluid_1000"), key -> new ItemCell(key, CellInfo.FLUID_1000));
        IUItem.fluidCell4000 = new DataSimpleItem<>(Identifier.tryBuild("storage", "fluid_4000"), key -> new ItemCell(key, CellInfo.FLUID_4000));
        IUItem.fluidCell16000 = new DataSimpleItem<>(Identifier.tryBuild("storage", "fluid_16000"), key -> new ItemCell(key, CellInfo.FLUID_16000));
        IUItem.fluidCell64000 = new DataSimpleItem<>(Identifier.tryBuild("storage", "fluid_64000"), key -> new ItemCell(key, CellInfo.FLUID_64000));
        IUItem.fluidCell256000 = new DataSimpleItem<>(Identifier.tryBuild("storage", "fluid_256000"), key -> new ItemCell(key, CellInfo.FLUID_256000));
        IUItem.fluidCell1024000 = new DataSimpleItem<>(Identifier.tryBuild("storage", "fluid_1024000"), key -> new ItemCell(key, CellInfo.FLUID_1024000));
        IUItem.patternStack = new DataSimpleItem<>(Identifier.tryBuild("storage", "pattern"), ItemPattern::new);
        IUItem.terminalWireless = new DataSimpleItem<>(Identifier.tryBuild("storage", "wireless_terminal"), ItemWirelessTerminal::new);
        IUItem.planetary_translocator =
                new DataSimpleItem<>(Identifier.tryBuild("space", "planetary_translocator"), ItemPlanetaryTranslocator::new);
        IUItem.nitrate_mud = new DataBlock<>(BlockNitrateMud.Type.class, BlockNitrateMud.class, ItemBlockNitrateMud.class);
        IUItem.raw_saltpeter = new DataBlock<>(BlockRawSaltpeter.Type.class, BlockRawSaltpeter.class, ItemBlockRawSaltpeter.class);
    }

    private static void registerBlockEntity() {
        IUItem.combinersolidmatter = new DataBlockEntity<>(BlockCombinerSolidEntity.class);
        IUItem.oiladvrefiner = new DataBlockEntity<>(BlockAdvRefinerEntity.class);
        IUItem.adv_se_generator = new DataBlockEntity<>(BlockAdvSolarEnergyEntity.class);
        IUItem.machines = new DataBlockEntity<>(BlockBaseMachineEntity.class);
        IUItem.basemachine = new DataBlockEntity<>(BlockBaseMachine1Entity.class);
        IUItem.basemachine1 = new DataBlockEntity<>(BlockBaseMachine2Entity.class);
        IUItem.basemachine2 = new DataBlockEntity<>(BlockBaseMachine3Entity.class);

        IUItem.anvil = new DataBlockEntity<>(BlockAnvilEntity.class);
        IUItem.blockmolecular = new DataBlockEntity<>(BlockMolecularEntity.class);
        IUItem.chargepadelectricblock = new DataBlockEntity<>(BlockChargepadStorageEntity.class);
        IUItem.electricblock = new DataBlockEntity<>(BlockEnergyStorageEntity.class);
        IUItem.blockpanel = new DataBlockEntity<>(BlockSolarPanelsEntity.class);
        IUItem.machines_base = new DataBlockEntity<>(BlockMoreMachineEntity.class);
        IUItem.simplemachine = new DataBlockEntity<>(BlockSimpleMachineEntity.class);
        IUItem.machines_base1 = new DataBlockEntity<>(BlockMoreMachine1Entity.class);
        IUItem.machines_base2 = new DataBlockEntity<>(BlockMoreMachine2Entity.class);
        IUItem.machines_base3 = new DataBlockEntity<>(BlockMoreMachine3Entity.class);
        IUItem.pho_machine = new DataBlockEntity<>(BlocksPhotonicMachine.class);
        IUItem.blastfurnace = new DataBlockEntity<>(BlockBlastFurnaceEntity.class);
        IUItem.mini_smeltery = new DataBlockEntity<>(BlockMiniSmelteryEntity.class);
        IUItem.oilgetter = new DataBlockEntity<>(BlockPetrolQuarryEntity.class);
        IUItem.primalFluidHeater = new DataBlockEntity<>(BlockPrimalFluidHeaterEntity.class);
        IUItem.electronics_assembler = new DataBlockEntity<>(BlockElectronicsAssemblerEntity.class);
        IUItem.gasChamber = new DataBlockEntity<>(BlockGasChamberEntity.class);
        IUItem.imp_se_generator = new DataBlockEntity<>(BlockImpSolarEnergyEntity.class);
        IUItem.blockSE = new DataBlockEntity<>(BlockSolarEnergyEntity.class);
        IUItem.squeezer = new DataBlockEntity<>(BlockSqueezerEntity.class);
        IUItem.solderingMechanism = new DataBlockEntity<>(BlockSolderingMechanismEntity.class);
        IUItem.solidmatter = new DataBlockEntity<>(BlockSolidMatterEntity.class);
        IUItem.programming_table = new DataBlockEntity<>(BlockPrimalProgrammingTableEntity.class);
        IUItem.primalPolisher = new DataBlockEntity<>(BlockPrimalLaserPolisherEntity.class);
        IUItem.tank = new DataBlockEntity<>(BlockTankEntity.class);
        IUItem.dryer = new DataBlockEntity<>(BlockDryerEntity.class);
        IUItem.primalSiliconCrystal = new DataBlockEntity<>(BlockPrimalSiliconCrystalHandlerEntity.class);
        IUItem.blockCompressor = new DataBlockEntity<>(BlockCompressorEntity.class);
        IUItem.cable = new DataBlockEntity<>(BlockCableEntity.class);
        IUItem.coolpipes = new DataBlockEntity<>(BlockCoolPipeEntity.class);
        IUItem.pipes = new DataBlockEntity<>(BlockPipeEntity.class);
        IUItem.heatcold_pipes = new DataBlockEntity<>(BlockHeatColdPipeEntity.class);

        IUItem.pressure_pipes = new DataBlockEntity<>(BlockPressurePipeEntity.class);
        IUItem.scable = new DataBlockEntity<>(BlockSolariumCableEntity.class);
        IUItem.qcable = new DataBlockEntity<>(BlockQuantumCableEntity.class);
        IUItem.amperepipes = new DataBlockEntity<>(BlockAmpereCableEntity.class);
        IUItem.steamPipe = new DataBlockEntity<>(BlockSteamPipeEntity.class);
        IUItem.biopipes = new DataBlockEntity<>(BlockBioPipeEntity.class);
        IUItem.nightpipes = new DataBlockEntity<>(BlockNightCableEntity.class);
        IUItem.radcable_item = new DataBlockEntity<>(BlockRadPipeEntity.class);
        IUItem.expcable = new DataBlockEntity<>(BlockExpCableEntity.class);
        IUItem.universal_cable = new DataBlockEntity<>(BlockUniversalCableEntity.class);
        IUItem.item_pipes = new DataBlockEntity<>(BlockTransportPipeEntity.class);
        IUItem.barrel = new DataBlockEntity<>(BlockBarrelEntity.class);
        IUItem.convertersolidmatter = new DataBlockEntity<>(BlockConverterMatterEntity.class);
        IUItem.fluidIntegrator = new DataBlockEntity<>(BlockPrimalFluidIntegratorEntity.class);
        IUItem.sunnariummaker = new DataBlockEntity<>(BlockSunnariumMakerEntity.class);
        IUItem.sunnariumpanelmaker = new DataBlockEntity<>(BlockSunnariumPanelMakerEntity.class);
        IUItem.primal_pump = new DataBlockEntity<>(BlockPrimalPumpEntity.class);
        IUItem.oilquarry = new DataBlockEntity<>(BlockQuarryVeinEntity.class);
        IUItem.refractoryFurnace = new DataBlockEntity<>(BlockRefractoryFurnaceEntity.class);
        IUItem.upgradeblock = new DataBlockEntity<>(BlockUpgradeBlockEntity.class);
        IUItem.oilrefiner = new DataBlockEntity<>(BlockRefinerEntity.class);
        IUItem.blockdoublemolecular = new DataBlockEntity<>(BlockDoubleMolecularTransfomerEntity.class);
        IUItem.crop = new DataBlockEntity<>(BlockCropEntity.class);
        IUItem.apiary = new DataBlockEntity<>(BlockApiaryEntity.class);
        IUItem.hive = new DataBlockEntity<>(BlockHiveEntity.class);
        IUItem.tranformer = new DataBlockEntity<>(BlockTransformerEntity.class);
        IUItem.blockMacerator = new DataBlockEntity<>(BlockMaceratorEntity.class);
        IUItem.blockadmin = new DataBlockEntity<>(BlockAdminPanelEntity.class);
        IUItem.chemicalPlant = new DataBlockEntity<>(BlockChemicalPlantEntity.class);
        IUItem.blockwireinsulator = new DataBlockEntity<>(BlockPrimalWireInsulatorEntity.class);
        IUItem.cokeoven = new DataBlockEntity<>(BlockCokeOvenEntity.class);
        IUItem.adv_cokeoven = new DataBlockEntity<>(BlockAdvCokeOvenEntity.class);
        IUItem.cyclotron = new DataBlockEntity<>(BlockCyclotronEntity.class);
        IUItem.strong_anvil = new DataBlockEntity<>(BlockStrongAnvilEntity.class);
        IUItem.blocksintezator = new DataBlockEntity<>(BlockSintezatorEntity.class);
        IUItem.earthQuarry = new DataBlockEntity<>(BlockEarthQuarryEntity.class);
        IUItem.geothermalpump = new DataBlockEntity<>(BlockGeothermalPumpEntity.class);
        IUItem.gasTurbine = new DataBlockEntity<>(BlockGasTurbineEntity.class);
        IUItem.gas_well = new DataBlockEntity<>(BlockGasWellEntity.class);
        IUItem.smeltery = new DataBlockEntity<>(BlockSmelteryEntity.class);
        IUItem.lightning_rod = new DataBlockEntity<>(BlockLightningRodEntity.class);
        IUItem.steam_boiler = new DataBlockEntity<>(BlockSteamBoilerEntity.class);
        IUItem.windTurbine = new DataBlockEntity<>(BlockWindTurbineEntity.class);
        IUItem.hydroTurbine = new DataBlockEntity<>(BlockHydroTurbineEntity.class);
        IUItem.steam_turbine = new DataBlockEntity<>(BlockSteamTurbineEntity.class);
        IUItem.water_reactors_component = new DataBlockEntity<>(BlockWaterReactorsEntity.class);
        IUItem.gas_reactor = new DataBlockEntity<>(BlockGasReactorEntity.class);
        IUItem.graphite_reactor = new DataBlockEntity<>(BlocksGraphiteReactors.class);
        IUItem.heat_reactor = new DataBlockEntity<>(BlockHeatReactorEntity.class);
        IUItem.creativeBlock = new DataBlockEntity<>(BlockCreativeBlocksEntity.class);
        IUItem.volcanoChest = new DataBlockEntity<>(BlockVolcanoChest.class);
        IUItem.storageSystem = new DataBlockEntity<>(BlockStorageSystemEntity.class);
        IUItem.storagepipes = new DataBlockEntity<>(BlockStorageSystemCableEntity.class);
    }

    private static void registerEntity() {
        IUItem.entity_nuclear_bomb = ENTITIES.register("nuclear_bomb", id ->
                EntityType.Builder.<EntityNuclearBombPrimed>of(EntityNuclearBombPrimed::new, MobCategory.MISC)
                        .sized(0.98F, 0.98F)
                        .clientTrackingRange(10)
                        .updateInterval(10)
                        .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));
        IUItem.entity_bee = ENTITIES.register("bee", id ->
                EntityType.Builder.of(SmallBee::new, MobCategory.CREATURE)
                        .sized(0.7F * 0.2f, 0.6F * 0.2f)
                        .clientTrackingRange(8)
                        .build(ResourceKey.create(Registries.ENTITY_TYPE, id)));

    }

    private static void registerSounds() {
        Sounds.registerSounds(SOUND_EVENTS);
    }

    private static void registerDataComponents() {
        DataComponentsInit.init(DATA_COMPONENT_TYPE);
    }

    private static void registerContainerMenu() {
        containerBase = MENU_TYPE.register("containerbase", () -> IMenuTypeExtension.create((windowId, inv, data) -> {
            CustomPacketBuffer packetBuffer = new CustomPacketBuffer(data);
            try {
                BlockEntity blockEntity = (BlockEntity) DecoderHandler.decode(packetBuffer);
                if (blockEntity instanceof BlockEntityInventory)
                    return ((ContainerMenuBase<?>) ((BlockEntityInventory) blockEntity).createMenu(windowId, inv, inv.player));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            return null;
        }));
        inventory_container = MENU_TYPE.register("inventory_container", () -> IMenuTypeExtension.create((windowId, inv, data) -> {
            CustomPacketBuffer packetBuffer = new CustomPacketBuffer(data);
            try {
                byte id = packetBuffer.readByte();
                if (id == 6) {
                    int slot = packetBuffer.readInt();
                    int tab = packetBuffer.readInt();
                    int quest = packetBuffer.readInt();
                    if (slot < 0 || slot >= inv.getContainerSize()) return null;
                    ItemStack stack = inv.getItem(slot);
                    if (!(stack.getItem() instanceof com.denfop.items.book.ItemBook book)) return null;
                    invent = (ItemStackInventory) book.getInventory(inv.player, stack);
                    com.denfop.items.book.ContainerMenuBook menu = (com.denfop.items.book.ContainerMenuBook) invent.createMenu(windowId, inv, inv.player);
                    menu.hudTab = tab;
                    menu.hudQuest = quest;
                    return (ContainerMenuBase<? extends CustomWorldContainer>) menu;
                } else if (id == 1) {

                    ItemStack stack = inv.player.getItemInHand(InteractionHand.MAIN_HAND);
                    if (stack.getItem() instanceof IItemStackInventory inventory) {
                        Player player = inv.player;
                        invent = (ItemStackInventory) inventory.getInventory(player, stack);
                        return ((ContainerMenuBase<?>) invent.createMenu(windowId, inv, inv.player));
                    }
                    stack = inv.player.getItemBySlot(EquipmentSlot.OFFHAND);
                    if (stack.getItem() instanceof IItemStackInventory inventory) {
                        Player player = inv.player;
                        invent = (ItemStackInventory) inventory.getInventory(player, stack);
                        return ((ContainerMenuBase<?>) invent.createMenu(windowId, inv, inv.player));
                    }
                } else if (id == 4 || id == 5) {
                    ItemStack stack = inv.player.getItemInHand(id == 4 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND);
                    if (stack.getItem() instanceof com.denfop.items.ItemUpgradeModule<?> upgrade) {
                        invent = (ItemStackInventory) upgrade.getInventory(inv.player, stack);
                        if (invent != null) return (ContainerMenuBase<?>) invent.createMenu(windowId, inv, inv.player);
                    }
                } else if (id == 2) {
                    final ItemStack stack = inv.player.getItemBySlot(EquipmentSlot.LEGS);
                    if (stack.getItem() instanceof IItemStackInventory inventory) {
                        Player player = inv.player;
                        invent = (ItemStackInventory) inventory.getInventory(player, stack);
                        return ((ContainerMenuBase<?>) invent.createMenu(windowId, inv, inv.player));
                    }
                } else if (id == 3) {
                    final ItemStack stack = inv.player.getItemBySlot(EquipmentSlot.CHEST);
                    if (stack.getItem() instanceof IItemStackInventory inventory) {
                        Player player = inv.player;
                        invent = (ItemStackInventory) inventory.getInventory(player, stack);
                        return ((ContainerMenuBase<?>) invent.createMenu(windowId, inv, inv.player));
                    }
                }
            } catch (Exception e) {
                System.out.println(e.getMessage());
            }

            return null;
        }));
    }

    private static void registerArmorMaterials() {
        RUBY = armorMaterial(Map.of(
                    ArmorType.HELMET, 2,
                    ArmorType.CHESTPLATE, 7,
                    ArmorType.LEGGINGS, 3,
                    ArmorType.BOOTS, 1
            ), armorRepairTag("ruby"));
        SAPPHIRE = armorMaterial(Map.of(
                    ArmorType.HELMET, 3,
                    ArmorType.CHESTPLATE, 5,
                    ArmorType.LEGGINGS, 3,
                    ArmorType.BOOTS, 2
            ), armorRepairTag("sapphire"));
        TOPAZ = armorMaterial(Map.of(
                    ArmorType.HELMET, 3,
                    ArmorType.CHESTPLATE, 5,
                    ArmorType.LEGGINGS, 4,
                    ArmorType.BOOTS, 1
            ), armorRepairTag("topaz"));
        HAZMAT = armorMaterial(Map.of(
                    ArmorType.HELMET, 1,
                    ArmorType.CHESTPLATE, 4,
                    ArmorType.LEGGINGS, 5,
                    ArmorType.BOOTS, 1
            ), null);
        ENERGY_ITEM = armorMaterial(Map.of(
                    ArmorType.HELMET, 3,
                    ArmorType.CHESTPLATE, 6,
                    ArmorType.LEGGINGS, 8,
                    ArmorType.BOOTS, 3
            ), null);
        BRONZE = armorMaterial(Map.of(
                    ArmorType.HELMET, 2,
                    ArmorType.CHESTPLATE, 5,
                    ArmorType.LEGGINGS, 6,
                    ArmorType.BOOTS, 2
            ), null);

    }

    private static TagKey<Item> armorRepairTag(String material) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "repairs_" + material + "_armor"));
    }

    private static ArmorMaterial armorMaterial(Map<ArmorType, Integer> defense, TagKey<Item> repairItems) {
        return new ArmorMaterial(0, defense, 9, SoundEvents.ARMOR_EQUIP_GENERIC, 0F, 0F, repairItems,
                ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "armor")));
    }

    private static void registerTabs() {
        TABS.register("iutab",
                () -> IUCore.IUTab);
        TABS.register("moduletab",
                () -> IUCore.ModuleTab);
        TABS.register("itemtab",
                () -> IUCore.ItemTab);
        TABS.register("oretab",
                () -> IUCore.OreTab);
        TABS.register("energytab",
                () -> IUCore.EnergyTab);
        TABS.register("resourcetab",
                () -> IUCore.RecourseTab);
        TABS.register("reactorstab",
                () -> IUCore.ReactorsTab);
        TABS.register("upgradetab",
                () -> IUCore.UpgradeTab);
        TABS.register("elementstab",
                () -> IUCore.ElementsTab);
        TABS.register("reactorsblocktab",
                () -> IUCore.ReactorsBlockTab);
        TABS.register("croptab",
                () -> IUCore.CropsTab);
        TABS.register("beetab",
                () -> IUCore.BeesTab);
        TABS.register("genometab",
                () -> IUCore.GenomeTab);
        TABS.register("spacetab",
                () -> IUCore.SpaceTab);
        TABS.register("fluidcelltab",
                () -> IUCore.fluidCellTab);
    }

    private static void registerRecipes() {
       RECIPE_SERIALIZER_SHAPED = RECIPE_SERIALIZER.register("shaped_recipe", IndustrialShapedRecipeSerializer::create);
        RECIPE_SERIALIZER_SHAPELESS = RECIPE_SERIALIZER.register("shapeless_recipe", IndustrialShapelessRecipeSerializer::create);

      BODY_RECIPE = RECIPE_TYPE.register("body_resource", () -> new RecipeType<>() {
        });
        RECIPE_SERIALIZER_BODY_RECIPE = RECIPE_SERIALIZER.register("body_resource", SpaceBodySerializer::create);
        SATELLITE_RECIPE = RECIPE_TYPE.register("satellite_add", () -> new RecipeType<>() {
        });
        RECIPE_SERIALIZER_SATELLITE_RECIPE = RECIPE_SERIALIZER.register("satellite_add", SatelliteSerializer::create);
        PLANET_RECIPE = RECIPE_TYPE.register("planet_add", () -> new RecipeType<>() {
        });
        RECIPE_SERIALIZER_PLANET_RECIPE = RECIPE_SERIALIZER.register("planet_add", PlanetSerializer::create);
        STAR_RECIPE = RECIPE_TYPE.register("star_add", () -> new RecipeType<>() {
        });
        RECIPE_SERIALIZER_STAR_RECIPE = RECIPE_SERIALIZER.register("star_add", StarSerializer::create);
        SYSTEM_RECIPE = RECIPE_TYPE.register("system_add", () -> new RecipeType<>() {
        });
        RECIPE_SERIALIZER_SYSTEM_RECIPE = RECIPE_SERIALIZER.register("system_add", SystemSerializer::create);
        ASTEROID_RECIPE = RECIPE_TYPE.register("asteroid_add", () -> new RecipeType<>() {
        });
        RECIPE_SERIALIZER_ASTEROID_RECIPE = RECIPE_SERIALIZER.register("asteroid_add", AsteroidSerializer::create);
        COLONY_RECIPE = RECIPE_TYPE.register("colony_resource_add", () -> new RecipeType<>() {
        });
        RECIPE_SERIALIZER_COLONY_RECIPE = RECIPE_SERIALIZER.register("colony_resource_add", ColonySerializer::create);

    }

    private static void registerParticles() {
        EffectsRegister.register(PARTICLE_TYPE);
    }

    private static void registerRegistries() {
        ITEMS.register(IUCore.context);
        BLOCKS.register(IUCore.context);
        SOUND_EVENTS.register(IUCore.context);
        RECIPE_SERIALIZER.register(IUCore.context);
        FLUIDS.register(IUCore.context);
        FLUID_TYPES.register(IUCore.context);
        MOB_EFFECT.register(IUCore.context);
        FEATURES.register(IUCore.context);
        CONFIGURED_FEATURES.register(IUCore.context);
        PLACED_FEATURES.register(IUCore.context);
        BLOCK_ENTITIES.register(IUCore.context);
        MENU_TYPE.register(IUCore.context);
        ENTITIES.register(IUCore.context);
        DAMAGE_TYPE.register(IUCore.context);
        TABS.register(IUCore.context);
        DATA_COMPONENT_TYPE.register(IUCore.context);
        PARTICLE_TYPE.register(IUCore.context);
        POI_TYPE.register(IUCore.context);
        VILLAGER_PROFESSIONS.register(IUCore.context);
        RECIPE_TYPE.register(IUCore.context);
        GLOBAL_LOOT_MODIFIER_SERIALIZERS.register(IUCore.context);
    }

    public static void registerFluids() {
        registerfluid(FluidName.fluidiron, 1000, 3000, false);
        registerfluid(FluidName.fluidquartz, 1000, 3000, false);
        registerfluid(FluidName.fluidchromium, 1000, 3000, false);
        registerfluid(FluidName.fluidnichrome, 1000, 3000, false);
        registerfluid(FluidName.fluidmagnesium, 1000, 3000, false);
        registerfluid(FluidName.fluidobsidian, 1000, 3000, false);
        registerfluid(FluidName.fluidduralumin, 1000, 3000, false);
        registerfluid(FluidName.fluidnickel, 1000, 3000, false);
        registerfluid(FluidName.fluidcarbon, 1000, 3000, false);
        registerfluid(FluidName.fluidsteel, 1000, 3000, false);
        registerfluid(FluidName.fluidtitaniumsteel, 1000, 3000, false);
        registerfluid(FluidName.fluidsodiumhydroxide, 1000, 3000, false);
        registerfluid(FluidName.fluidsodium_hypochlorite, 1000, 3000, false);
        registerfluid(FluidName.fluidgold, 1000, 3000, false);
        registerfluid(FluidName.fluidsilver, 1000, 3000, false);
        registerfluid(FluidName.fluidelectrum, 1000, 3000, false);
        registerfluid(FluidName.fluidinvar, 1000, 3000, false);
        registerfluid(FluidName.fluidcopper, 1000, 3000, false);
        registerfluid(FluidName.fluidtin, 1000, 3000, false);
        registerfluid(FluidName.fluidtungsten, 1000, 3000, false);
        registerfluid(FluidName.fluidwolframite, 1000, 3000, false);
        registerfluid(FluidName.fluidtemperedglass, 1000, 3000, false);
        registerfluid(FluidName.fluidbronze, 1000, 3000, false);
        registerfluid(FluidName.fluidgallium, 1000, 3000, false);
        registerfluid(FluidName.fluidarsenicum, 1000, 3000, false);
        registerfluid(FluidName.fluidaluminium, 1000, 3000, false);
        registerfluid(FluidName.fluidmanganese, 1000, 3000, false);
        registerfluid(FluidName.fluidferromanganese, 1000, 3000, false);
        registerfluid(FluidName.fluidaluminiumbronze, 1000, 3000, false);
        registerfluid(FluidName.fluidirontitanium, 1000, 3000, false);
        registerfluid(FluidName.fluidtitanium, 1000, 3000, false);
        registerfluid(FluidName.fluidarsenicum_gallium, 1000, 3000, false);


        registerfluid(FluidName.fluidneutron, 3000, 300, false);
        registerfluid(FluidName.fluidhelium, -1000, 300, true);
        registerfluid(FluidName.fluidcryogen, -1000, 300, true);
        registerfluid(FluidName.fluidazurebrilliant, 1000, 300, false);
        registerfluid(FluidName.fluidglowstone, 1000, 300, false);
        registerfluid(FluidName.fluidrawlatex, 1000, 300, false);
        registerfluid(FluidName.fluidgasoline, 3000, 500, false);
        registerfluid(FluidName.fluidpetrol90, 3000, 500, false);
        registerfluid(FluidName.fluidpetrol95, 3000, 500, false);
        registerfluid(FluidName.fluidpetrol100, 3000, 500, false);
        registerfluid(FluidName.fluidpetrol105, 3000, 500, false);
        registerfluid(FluidName.fluiddiesel, 3000, 500, false);
        registerfluid(FluidName.fluida_diesel, 3000, 500, false);
        registerfluid(FluidName.fluidaa_diesel, 3000, 500, false);
        registerfluid(FluidName.fluidaaa_diesel, 3000, 500, false);
        registerfluid(FluidName.fluidaaaa_diesel, 3000, 500, false);
        registerfluid(FluidName.fluidpetroleum, 3000, 500, false);


        registerfluid(FluidName.fluidsweet_medium_oil, 3000, 500, false);
        registerfluid(FluidName.fluidsweet_heavy_oil, 3000, 500, false);
        registerfluid(FluidName.fluidsour_light_oil, 3000, 500, false);
        registerfluid(FluidName.fluidsour_medium_oil, 3000, 500, false);
        registerfluid(FluidName.fluidsour_heavy_oil, 3000, 500, false);


        registerfluid(FluidName.fluidmotoroil, 3000, 500, false);
        registerfluid(FluidName.fluidsteam_oil, 3000, 500, false);

        registerfluid(FluidName.fluidblackoil, 3000, 500, false);
        registerfluid(FluidName.fluidcreosote, 3000, 500, false);
        registerfluid(FluidName.fluidindustrialoil, 3000, 500, false);
        registerfluid(FluidName.fluidpolyeth, -3000, 2000, true);
        registerfluid(FluidName.fluidpolyprop, -3000, 2000, true);
        registerfluid(FluidName.fluidacetylene, -3000, 2000, true);
        registerfluid(FluidName.fluidoxygen, -3000, 500, true);
        registerfluid(FluidName.fluidnitricoxide, -3000, 500, true);

        registerfluid(FluidName.fluidnitrogenoxy, -3000, 500, true);
        registerfluid(FluidName.fluidmethane, -3000, 500, true);
        registerfluid(FluidName.fluiddibromopropane, -3000, 500, true);
        registerfluid(FluidName.fluidpropane, -3000, 500, true);
        registerfluid(FluidName.fluidethylene, -3000, 500, true);
        registerfluid(FluidName.fluidpropylene, -3000, 500, true);
        registerfluid(FluidName.fluidethane, -3000, 500, true);
        registerfluid(FluidName.fluidbutadiene, -3000, 500, true);
        registerfluid(FluidName.fluidpolybutadiene, -3000, 500, true);
        registerfluid(FluidName.fluidhydrogen, -3000, 500, true);
        registerfluid(FluidName.fluidnitrogenhydride, -3000, 500, true);
        registerfluid(FluidName.fluidnitrogendioxide, -3000, 500, true);
        registerfluid(FluidName.fluidfluorhyd, -3000, 500, true);
        registerfluid(FluidName.fluidnitrogen, -3000, 500, true);
        registerfluid(FluidName.fluidcarbondioxide, -3000, 500, true);
        registerfluid(FluidName.fluidgas, -3000, 500, true);
        registerfluid(FluidName.fluidchlorum, -3000, 500, true);
        registerfluid(FluidName.fluidfluor, -3000, 500, true);
        registerfluid(FluidName.fluidbromine, -3000, 500, true);
        registerfluid(FluidName.fluidiodine, 3000, 500, false);
        registerfluid(FluidName.fluidsulfuricacid, 3000, 500, false);
        registerfluid(FluidName.fluidnitricacid, 3000, 500, false);
        registerfluid(FluidName.fluidorthophosphoricacid, 3000, 500, false);

        registerfluid(FluidName.fluidbenzene, 3000, 500, false);
        registerfluid(FluidName.fluidethanol, 3000, 500, false);
        registerfluid(FluidName.fluidacrylonitrile, 3000, 500, false);
        registerfluid(FluidName.fluidpolyacrylonitrile, 3000, 500, false);
        registerfluid(FluidName.fluidbutadiene_nitrile, 3000, 500, false);
        registerfluid(FluidName.fluidtoluene, 3000, 500, false);
        registerfluid(FluidName.fluidmethylbromide, 3000, 500, false);
        registerfluid(FluidName.fluidmethylchloride, 3000, 500, false);
        registerfluid(FluidName.fluidhydrogenbromide, 3000, 500, false);
        registerfluid(FluidName.fluidtrinitrotoluene, 3000, 500, false);


        registerfluid(FluidName.fluidhydrogenchloride, 3000, 500, false);
        registerfluid(FluidName.fluidchloroethane, -3000, 500, true);
        registerfluid(FluidName.fluidtetraethyllead, 3000, 500, false);
        registerfluid(FluidName.fluidcarbonmonoxide, -3000, 500, true);
        registerfluid(FluidName.fluidmethanol, 3000, 500, false);
        registerfluid(FluidName.fluidbutene, -3000, 500, true);
        registerfluid(FluidName.fluidmethylpentane, -3000, 500, true);
        registerfluid(FluidName.fluidcyclohexane, -3000, 500, true);
        registerfluid(FluidName.fluidmethylcyclohexane, -3000, 500, true);
        registerfluid(FluidName.fluidmethylpentanal, -3000, 500, true);
        registerfluid(FluidName.fluidethylhexanol, 3000, 500, false);
        registerfluid(FluidName.fluidethylhexylnitrate, 3000, 500, false);
        registerfluid(FluidName.fluidmethylcyclohexylnitrate, 3000, 500, false);
        registerfluid(FluidName.fluidtertbutylsulfuricacid, 3000, 500, false);
        registerfluid(FluidName.fluidtertbutylalcohol, 3000, 500, false);
        registerfluid(FluidName.fluidisobutylene, -3000, 500, true);
        registerfluid(FluidName.fluidtertbutylmethylether, 3000, 500, false);
        registerfluid(FluidName.fluidmonochlorobenzene, 3000, 500, false);
        registerfluid(FluidName.fluidaniline, 3000, 500, false);
        registerfluid(FluidName.fluidmethyltrichloroaniline, 3000, 500, false);
        registerfluid(FluidName.fluidtrichloroaniline, 3000, 500, false);
        registerfluid(FluidName.fluidmethylsulfate, 3000, 500, false);
        registerfluid(FluidName.fluidpropionic_acid, 3000, 500, false);
        registerfluid(FluidName.fluidacetic_acid, 3000, 500, false);
        registerfluid(FluidName.fluidglucose, 3000, 500, false);


        registerfluid(FluidName.fluidwastesulfuricacid, 3000, 500, false);
        registerfluid(FluidName.fluidsulfuroxide, -3000, 500, false);
        registerfluid(FluidName.fluidsulfurtrioxide, -3000, 500, false);
        registerfluid(FluidName.fluidhydrogensulfide, -3000, 500, false);
        registerfluid(FluidName.fluidcoppersulfate, -3000, 500, false);

        registerfluid(FluidName.fluiduu_matter, 3000, 3000, false);
        registerfluid(FluidName.fluidconstruction_foam, 10000, 50000, false);
        registerfluid(FluidName.fluidcoolant, 1000, 3000, false);

        registerfluid(FluidName.fluidapianroyaljelly, 1000, 100, false);
        registerfluid(FluidName.fluidprotein, 1000, 100, false);
        registerfluid(FluidName.fluidbeeswax, 1000, 100, false);
        registerfluid(FluidName.fluidseedoil, 1000, 100, false);
        registerfluid(FluidName.fluidbacteria, 1000, 100, false);
        registerfluid(FluidName.fluidplantmixture, 1000, 100, false);
        registerfluid(FluidName.fluidbeerna, 1000, 100, false);
        registerfluid(FluidName.fluidcroprna, 1000, 100, false);
        registerfluid(FluidName.fluidbeedna, 1000, 100, false);
        registerfluid(FluidName.fluidcropdna, 1000, 100, false);
        registerfluid(FluidName.fluidunstablemutagen, 1000, 100, false);
        registerfluid(FluidName.fluidmutagen, 1000, 100, false);
        registerfluid(FluidName.fluidbeegenetic, 1000, 100, false);
        registerfluid(FluidName.fluidcropgenetic, 1000, 100, false);


        registerfluid(FluidName.fluidhot_coolant, 1000, 3000, false);
        registerfluid(FluidName.fluidpahoehoe_lava, 50000, 250000, false);
        registerfluid(FluidName.fluidbiomass, 1000, 3000, false);
        registerfluid(FluidName.fluidbiogas, 1000, 3000, true);
        registerfluid(FluidName.fluiddistilled_water, 1000, 1000, false);
        registerfluid(FluidName.fluidweed_ex, 1000, 1000, false);
        registerfluid(FluidName.fluidsuperheated_steam, -3000, 100, true);
        registerfluid(FluidName.fluidsteam, -800, 300, true);
        registerfluid(FluidName.fluidhot_water, 1000, 1000, false);
        registerfluid(FluidName.fluidair, 0, 500, true);


        registerfluid(FluidName.fluidroyaljelly, 1000, 50, false);
        registerfluid(FluidName.fluidhoney, 1000, 50, false);

        registerfluid(FluidName.fluidmoltenmikhail, 1000, 1200, false);
        registerfluid(FluidName.fluidmoltenaluminium, 2200, 660, false);
        registerfluid(FluidName.fluidmoltenvanadium, 6000, 1910, false);
        registerfluid(FluidName.fluidmoltentungsten, 19250, 3422, false);
        registerfluid(FluidName.fluidmoltencobalt, 8000, 1495, false);
        registerfluid(FluidName.fluidmoltenmagnesium, 1700, 650, false);
        registerfluid(FluidName.fluidmoltennickel, 8900, 1455, false);
        registerfluid(FluidName.fluidmoltenplatinum, 21400, 1768, false);
        registerfluid(FluidName.fluidmoltentitanium, 4500, 1668, false);
        registerfluid(FluidName.fluidmoltenchromium, 7180, 1907, false);
        registerfluid(FluidName.fluidmoltenspinel, 5500, 2150, false);
        registerfluid(FluidName.fluidmoltensilver, 10500, 962, false);
        registerfluid(FluidName.fluidmoltenzinc, 7100, 419, false);
        registerfluid(FluidName.fluidmoltenmanganese, 7300, 1244, false);
        registerfluid(FluidName.fluidmolteniridium, 22500, 2446, false);
        registerfluid(FluidName.fluidmoltengermanium, 5320, 938, false);
        registerfluid(FluidName.fluidmoltencopper, 8900, 1085, false);
        registerfluid(FluidName.fluidmoltengold, 19300, 1064, false);
        registerfluid(FluidName.fluidmolteniron, 7850, 1538, false);
        registerfluid(FluidName.fluidmoltenlead, 11340, 327, false);
        registerfluid(FluidName.fluidmoltentin, 7300, 231, false);
        registerfluid(FluidName.fluidmoltenuranium, 18800, 1135, false);
        registerfluid(FluidName.fluidmoltenosmium, 22600, 3033, false);
        registerfluid(FluidName.fluidmoltentantalum, 16600, 3017, false);
        registerfluid(FluidName.fluidmoltencadmium, 8650, 321, false);
        registerfluid(FluidName.fluidmoltenarsenic, 5720, 613, false);
        registerfluid(FluidName.fluidmoltenbarium, 3590, 1000, false);
        registerfluid(FluidName.fluidmoltenbismuth, 9800, 271, false);
        registerfluid(FluidName.fluidmoltengadolinium, 7800, 1312, false);
        registerfluid(FluidName.fluidmoltengallium, 5900, 2204, false);
        registerfluid(FluidName.fluidmoltenhafnium, 13400, 2233, false);
        registerfluid(FluidName.fluidmoltenyttrium, 4450, 1526, false);
        registerfluid(FluidName.fluidmoltenmolybdenum, 10100, 2623, false);
        registerfluid(FluidName.fluidmoltenneodymium, 7200, 1021, false);
        registerfluid(FluidName.fluidmoltenniobium, 8600, 2477, false);
        registerfluid(FluidName.fluidmoltenpalladium, 12250, 1554, false);
        registerfluid(FluidName.fluidmoltenpolonium, 10000, 254, false);
        registerfluid(FluidName.fluidmoltenstrontium, 2600, 1373, false);
        registerfluid(FluidName.fluidmoltenthallium, 11800, 304, false);
        registerfluid(FluidName.fluidmoltenzirconium, 6500, 1855, false);


        registerfluid(FluidName.fluiddimethylhydrazine, 6500, 50, false);
        registerfluid(FluidName.fluidhydrazine, 6500, 50, false);
        registerfluid(FluidName.fluiddecane, 6500, 50, false);
        registerfluid(FluidName.fluidxenon, 6500, -50, true);
    }

    private static void registerPotions() {

        IUPotion.rad = MOB_EFFECT.register("radiation", () -> {
            if (IUPotion.radiation == null)
                IUPotion.radiation = new IUPotion(MobEffectCategory.HARMFUL, 5149489);
            return IUPotion.radiation;
        });
        IUPotion.frost = MOB_EFFECT.register("frostbite", () -> {
            if (IUPotion.frostbite == null)
                IUPotion.frostbite = new IUPotion(MobEffectCategory.HARMFUL, 5149489);
            return IUPotion.frostbite;
        });
        IUPotion.poison = MOB_EFFECT.register("poison_gas", () -> {
            if (IUPotion.poison_gas == null)
                IUPotion.poison_gas = new IUPotion(MobEffectCategory.HARMFUL, 5149489);
            return IUPotion.poison_gas;
        });

    }

    private static void registerfluid(
            FluidName name, int density,
            int temperature, boolean isGaseous
    ) {
        IUFluidType fluidType = new IUFluidType(name, FluidType.Properties.create().density(density).sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL).sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY).canDrown(!isGaseous).temperature(temperature).descriptionId("fluid." + name.getName()));
        FLUID_TYPES.register(name.name().toLowerCase() + "_types", () -> fluidType);
        properties = new BaseFlowingFluid.Properties(() -> fluidType, () -> new BaseFlowingFluid.Source(properties), () -> new BaseFlowingFluid.Flowing(properties));
        FluidHandler handler = new FluidHandler(fluidType, name);
        name.setInstance(handler.source);
        name.setInstanceHandler(handler);
    }

    public static void writeItems() {
        IUItem.reinforcedStone = IUItem.blockResource.getStack(BlockResource.Type.reinforced_stone.getId());
        IUItem.reinforcedGlass = new ItemStack(IUItem.glass.getItem(0));
        IUItem.bronzeBlock = IUItem.blockResource.getStack(BlockResource.Type.bronze_block.getId());
        IUItem.copperBlock = new ItemStack(Blocks.COPPER_BLOCK);
        IUItem.tinBlock = IUItem.blockResource.getStack(BlockResource.Type.tin_block.getId());
        IUItem.uraniumBlock = IUItem.blockResource.getStack(BlockResource.Type.uranium_block.getId());
        IUItem.leadBlock = IUItem.blockResource.getStack(BlockResource.Type.lead_block.getId());
        IUItem.advironblock = IUItem.blockResource.getStack(BlockResource.Type.steel_block.getId());
        IUItem.machine = IUItem.blockResource.getStack(BlockResource.Type.machine.getId());
        IUItem.advancedMachine = IUItem.blockResource.getStack(BlockResource.Type.advanced_machine.getId());


        IUItem.UranFuel = IUItem.nuclear_res.getStack(ItemNuclearResource.Types.uranium);
        IUItem.Plutonium = IUItem.nuclear_res.getStack(ItemNuclearResource.Types.plutonium);
        IUItem.smallPlutonium = IUItem.nuclear_res.getStack(ItemNuclearResource.Types.small_plutonium);
        IUItem.Uran235 = IUItem.nuclear_res.getStack(ItemNuclearResource.Types.uranium_235);
        IUItem.smallUran235 = IUItem.nuclear_res.getStack(ItemNuclearResource.Types.small_uranium_235);
        IUItem.Uran238 = IUItem.nuclear_res.getStack(ItemNuclearResource.Types.uranium_238);
        IUItem.mox = IUItem.nuclear_res.getStack(ItemNuclearResource.Types.mox);
        IUItem.latex = new ItemStack(IUItem.crafting_elements.getItemFromMeta(290), 1);
        IUItem.rubber = new ItemStack(IUItem.crafting_elements.getItemFromMeta(271), 1);
        IUItem.elemotor = new ItemStack(IUItem.crafting_elements.getItemFromMeta(276), 1);
        IUItem.powerunit = new ItemStack(IUItem.crafting_elements.getItemFromMeta(279), 1);
        IUItem.powerunitsmall = new ItemStack(IUItem.crafting_elements.getItemFromMeta(278), 1);
        IUItem.heatconducto = new ItemStack(IUItem.crafting_elements.getItemFromMeta(277), 1);
        IUItem.cfPowder = new ItemStack(IUItem.crafting_elements.getItemFromMeta(289), 1);
        IUItem.electronicCircuit = new ItemStack(IUItem.crafting_elements.getItemFromMeta(272), 1);
        IUItem.advancedCircuit = new ItemStack(IUItem.crafting_elements.getItemFromMeta(273), 1);
        IUItem.circuitSpectral = new ItemStack(IUItem.basecircuit.getItemFromMeta(11));
        IUItem.circuitPhotonic = new ItemStack(IUItem.basecircuit.getItemFromMeta(21));
        IUItem.cirsuitQuantum = new ItemStack(IUItem.basecircuit.getItemFromMeta(10));
        IUItem.circuitNano = new ItemStack(IUItem.basecircuit.getItemFromMeta(9));
        IUItem.advancedAlloy = new ItemStack(IUItem.crafting_elements.getItemFromMeta(274), 1);
        IUItem.iridiumOre = new ItemStack(IUItem.crafting_elements.getItemFromMeta(275), 1);
        IUItem.iridiumShard = new ItemStack(IUItem.crafting_elements.getItemFromMeta(291), 1);
        IUItem.scrap = new ItemStack(IUItem.crafting_elements.getItemFromMeta(287), 1);
        IUItem.coalBall = new ItemStack(IUItem.crafting_elements.getItemFromMeta(283), 1);
        IUItem.carbonPlate = new ItemStack(IUItem.crafting_elements.getItemFromMeta(282), 1);
        IUItem.carbonMesh = new ItemStack(IUItem.crafting_elements.getItemFromMeta(281), 1);
        IUItem.carbonFiber = new ItemStack(IUItem.crafting_elements.getItemFromMeta(280), 1);
        IUItem.scrapBox = new ItemStack(IUItem.crafting_elements.getItemFromMeta(288), 1);
        IUItem.iridiumPlate = new ItemStack(IUItem.crafting_elements.getItemFromMeta(285), 1);
        IUItem.coal_chunk = new ItemStack(IUItem.crafting_elements.getItemFromMeta(286), 1);
        IUItem.rawcrystalmemory = new ItemStack(IUItem.crafting_elements.getItemFromMeta(292), 1);
        IUItem.biochaff = new ItemStack(IUItem.crafting_elements.getItemFromMeta(293), 1);
        IUItem.casingadviron = new ItemStack(IUItem.casing.getItemFromMeta(24), 1);
        IUItem.casingcopper = new ItemStack(IUItem.casing.getItemFromMeta(20), 1);
        IUItem.casingtin = new ItemStack(IUItem.casing.getItemFromMeta(25), 1);
        IUItem.casingbronze = new ItemStack(IUItem.casing.getItemFromMeta(19), 1);
        IUItem.casinggold = new ItemStack(IUItem.casing.getItemFromMeta(21), 1);
        IUItem.casingiron = new ItemStack(IUItem.casing.getItemFromMeta(22), 1);
        IUItem.casinglead = new ItemStack(IUItem.casing.getItemFromMeta(23), 1);
        IUItem.crushedIronOre = new ItemStack(IUItem.crushed.getItemFromMeta(21), 1);
        IUItem.crushedCopperOre = new ItemStack(IUItem.crushed.getItemFromMeta(19), 1);
        IUItem.crushedGoldOre = new ItemStack(IUItem.crushed.getItemFromMeta(20), 1);
        IUItem.crushedTinOre = new ItemStack(IUItem.crushed.getItemFromMeta(23), 1);
        IUItem.crushedUraniumOre = new ItemStack(IUItem.crushed.getItemFromMeta(24), 1);
        IUItem.crushedLeadOre = new ItemStack(IUItem.crushed.getItemFromMeta(22), 1);
        IUItem.purifiedCrushedIronOre = new ItemStack(IUItem.purifiedcrushed.getItemFromMeta(21), 1);
        IUItem.purifiedCrushedCopperOre = new ItemStack(IUItem.purifiedcrushed.getItemFromMeta(19), 1);
        IUItem.purifiedCrushedGoldOre = new ItemStack(IUItem.purifiedcrushed.getItemFromMeta(20), 1);
        IUItem.purifiedCrushedTinOre = new ItemStack(IUItem.purifiedcrushed.getItemFromMeta(23), 1);
        IUItem.purifiedCrushedUraniumOre = new ItemStack(IUItem.purifiedcrushed.getItemFromMeta(24), 1);
        IUItem.purifiedCrushedLeadOre = new ItemStack(IUItem.purifiedcrushed.getItemFromMeta(22), 1);
        IUItem.smallIronDust = new ItemStack(IUItem.smalldust.getItemFromMeta(22), 1);
        IUItem.smallCopperDust = new ItemStack(IUItem.smalldust.getItemFromMeta(20), 1);
        IUItem.smallGoldDust = new ItemStack(IUItem.smalldust.getItemFromMeta(21), 1);
        IUItem.smallTinDust = new ItemStack(IUItem.smalldust.getItemFromMeta(27), 1);
        IUItem.smallLeadDust = new ItemStack(IUItem.smalldust.getItemFromMeta(24), 1);
        IUItem.smallSulfurDust = new ItemStack(IUItem.smalldust.getItemFromMeta(26), 1);
        IUItem.smallObsidian = new ItemStack(IUItem.smalldust.getItemFromMeta(25), 1);
        IUItem.stoneDust = new ItemStack(IUItem.iudust.getItemFromMeta(30), 1);
        IUItem.energiumDust = new ItemStack(IUItem.iudust.getItemFromMeta(24), 1);
        IUItem.bronzeDust = new ItemStack(IUItem.iudust.getItemFromMeta(19), 1);
        IUItem.clayDust = new ItemStack(IUItem.iudust.getItemFromMeta(20), 1);
        IUItem.coalDust = new ItemStack(IUItem.iudust.getItemFromMeta(21), 1);
        IUItem.copperDust = new ItemStack(IUItem.iudust.getItemFromMeta(22), 1);
        IUItem.goldDust = new ItemStack(IUItem.iudust.getItemFromMeta(25), 1);
        IUItem.ironDust = new ItemStack(IUItem.iudust.getItemFromMeta(26), 1);
        IUItem.tinDust = new ItemStack(IUItem.iudust.getItemFromMeta(32), 1);
        IUItem.leadDust = new ItemStack(IUItem.iudust.getItemFromMeta(28), 1);
        IUItem.obsidianDust = new ItemStack(IUItem.iudust.getItemFromMeta(29), 1);
        IUItem.lapiDust = new ItemStack(IUItem.iudust.getItemFromMeta(27), 1);
        IUItem.sulfurDust = new ItemStack(IUItem.iudust.getItemFromMeta(31), 1);
        IUItem.silicondioxideDust = new ItemStack(IUItem.iudust.getItemFromMeta(33), 1);
        IUItem.diamondDust = new ItemStack(IUItem.iudust.getItemFromMeta(23), 1);
        IUItem.tinOre = IUItem.classic_ore.getItemStack(BlockClassicOre.Type.tin);
        IUItem.uraniumOre = IUItem.classic_ore.getItemStack(BlockClassicOre.Type.uranium);
        IUItem.leadOre = IUItem.classic_ore.getItemStack(BlockClassicOre.Type.lead);
        IUItem.denseplateadviron = new ItemStack(IUItem.doubleplate.getItemFromMeta(26), 1);
        IUItem.platecopper = new ItemStack(IUItem.plate.getItemFromMeta(20), 1);
        IUItem.platetin = new ItemStack(IUItem.plate.getItemFromMeta(27), 1);
        IUItem.platebronze = new ItemStack(IUItem.plate.getItemFromMeta(19), 1);
        IUItem.plategold = new ItemStack(IUItem.plate.getItemFromMeta(21), 1);
        IUItem.plateiron = new ItemStack(IUItem.plate.getItemFromMeta(22), 1);
        IUItem.platelead = new ItemStack(IUItem.plate.getItemFromMeta(24), 1);
        IUItem.platelapis = new ItemStack(IUItem.plate.getItemFromMeta(23), 1);
        IUItem.plateobsidian = new ItemStack(IUItem.plate.getItemFromMeta(25), 1);
        IUItem.plateadviron = new ItemStack(IUItem.plate.getItemFromMeta(26), 1);
        IUItem.denseplatecopper = new ItemStack(IUItem.doubleplate.getItemFromMeta(20), 1);
        IUItem.denseplatetin = new ItemStack(IUItem.doubleplate.getItemFromMeta(27), 1);
        IUItem.denseplatebronze = new ItemStack(IUItem.doubleplate.getItemFromMeta(19), 1);
        IUItem.denseplategold = new ItemStack(IUItem.doubleplate.getItemFromMeta(21), 1);
        IUItem.denseplateiron = new ItemStack(IUItem.doubleplate.getItemFromMeta(22), 1);
        IUItem.denseplatelead = new ItemStack(IUItem.doubleplate.getItemFromMeta(24), 1);
        IUItem.denseplatelapi = new ItemStack(IUItem.doubleplate.getItemFromMeta(23), 1);
        IUItem.denseplateobsidian = new ItemStack(IUItem.doubleplate.getItemFromMeta(25), 1);

        IUItem.mixedMetalIngot = new ItemStack(IUItem.iuingot.getItemFromMeta(19), 1);
        IUItem.copperIngot = new ItemStack(Items.COPPER_INGOT);
        IUItem.tinIngot = new ItemStack(IUItem.iuingot.getItemFromMeta(24), 1);
        IUItem.bronzeIngot = new ItemStack(IUItem.iuingot.getItemFromMeta(20), 1);
        IUItem.leadIngot = new ItemStack(IUItem.iuingot.getItemFromMeta(22), 1);
        IUItem.advIronIngot = new ItemStack(IUItem.iuingot.getItemFromMeta(23), 1);
        IUItem.coil = new ItemStack(IUItem.crafting_elements.getItemFromMeta(294), 1);
        IUItem.plantBall = new ItemStack(IUItem.crafting_elements.getItemFromMeta(295), 1);
        IUItem.tinCan = new ItemStack(IUItem.crafting_elements.getItemFromMeta(296), 1);
        IUItem.compressedCoalBall = new ItemStack(IUItem.crafting_elements.getItemFromMeta(297), 1);
        IUItem.copperboiler = new ItemStack(IUItem.crafting_elements.getItemFromMeta(284), 1);
        IUItem.reactorCoolantSimple = new ItemStack(IUItem.crafting_elements.getItemFromMeta(298), 1);
        IUItem.reactorCoolantTriple = new ItemStack(IUItem.crafting_elements.getItemFromMeta(299), 1);
        IUItem.reactorCoolantSix = new ItemStack(IUItem.crafting_elements.getItemFromMeta(300), 1);

        IUItem.overclockerUpgrade_1 = UpgradeRegistry.register(new ItemStack(IUItem.module.getStack(com.denfop.items.ItemUpgradeModule.Type.Overclocker1.ordinal())));
        IUItem.overclockerUpgrade1 = UpgradeRegistry.register(new ItemStack(IUItem.module.getStack(com.denfop.items.ItemUpgradeModule.Type.Overclocker2.ordinal())));
        IUItem.tranformerUpgrade = UpgradeRegistry.register(new ItemStack(IUItem.module.getStack(com.denfop.items.ItemUpgradeModule.Type.transformer.ordinal())));
        IUItem.tranformerUpgrade1 = UpgradeRegistry.register(new ItemStack(IUItem.module.getStack(com.denfop.items.ItemUpgradeModule.Type.transformer1.ordinal())));
        IUItem.lap_energystorage_upgrade = UpgradeRegistry.register(new ItemStack(IUItem.module.getStack(com.denfop.items.ItemUpgradeModule.Type.storage.ordinal())));
        IUItem.adv_lap_energystorage_upgrade = UpgradeRegistry.register(new ItemStack(IUItem.module.getStack(com.denfop.items.ItemUpgradeModule.Type.adv_storage.ordinal())));
        IUItem.imp_lap_energystorage_upgrade = UpgradeRegistry.register(new ItemStack(IUItem.module.getStack(com.denfop.items.ItemUpgradeModule.Type.imp_storage.ordinal())));
        IUItem.pullingUpgrade = UpgradeRegistry.register(new ItemStack(IUItem.module.getStack(com.denfop.items.ItemUpgradeModule.Type.pulling.ordinal())));
        IUItem.per_lap_energystorage_upgrade = UpgradeRegistry.register(new ItemStack(IUItem.module.getStack(com.denfop.items.ItemUpgradeModule.Type.per_storage.ordinal())));
        IUItem.fluidpullingUpgrade = UpgradeRegistry.register(new ItemStack(IUItem.module.getStack(com.denfop.items.ItemUpgradeModule.Type.fluid_pulling.ordinal())));
        IUItem.overclockerUpgrade = UpgradeRegistry.register(new ItemStack(IUItem.module.getStack(com.denfop.items.ItemUpgradeModule.Type.overclocker.ordinal())));
        IUItem.transformerUpgrade = UpgradeRegistry.register(new ItemStack(IUItem.module.getStack(com.denfop.items.ItemUpgradeModule.Type.transformer_simple.ordinal())));
        IUItem.energyStorageUpgrade = UpgradeRegistry.register(new ItemStack(IUItem.module.getStack(com.denfop.items.ItemUpgradeModule.Type.energy_storage.ordinal())));
        IUItem.ejectorUpgrade = UpgradeRegistry.register(new ItemStack(IUItem.module.getStack(com.denfop.items.ItemUpgradeModule.Type.ejector.ordinal())));
        IUItem.fluidEjectorUpgrade = UpgradeRegistry.register(new ItemStack(IUItem.module.getStack(com.denfop.items.ItemUpgradeModule.Type.fluid_ejector.ordinal())));
        IUItem.copperCableItem = new ItemStack(IUItem.cable.getItem(11), 1);
        IUItem.insulatedCopperCableItem = new ItemStack(IUItem.cable.getItem(12), 1);
        IUItem.glassFiberCableItem = new ItemStack(IUItem.cable.getItem(13), 1);
        IUItem.goldCableItem = new ItemStack(IUItem.cable.getItem(14), 1);
        IUItem.insulatedGoldCableItem = new ItemStack(IUItem.cable.getItem(15), 1);
        IUItem.ironCableItem = new ItemStack(IUItem.cable.getItem(16), 1);
        IUItem.insulatedIronCableItem = new ItemStack(IUItem.cable.getItem(17), 1);
        IUItem.tinCableItem = new ItemStack(IUItem.cable.getItem(18), 1);
        IUItem.insulatedTinCableItem = new ItemStack(IUItem.cable.getItem(19), 1);
        IUItem.module1 = new ItemStack(IUItem.basemodules.getStack(0));
        IUItem.module2 = new ItemStack(IUItem.basemodules.getStack(3));
        IUItem.module3 = new ItemStack(IUItem.basemodules.getStack(6));
        IUItem.module4 = new ItemStack(IUItem.basemodules.getStack(9));
        IUItem.genmodule = new ItemStack(IUItem.basemodules.getStack(1));
        IUItem.genmodule1 = new ItemStack(IUItem.basemodules.getStack(2));
        IUItem.gennightmodule = new ItemStack(IUItem.basemodules.getStack(4));
        IUItem.gennightmodule1 = new ItemStack(IUItem.basemodules.getStack(5));
        IUItem.storagemodule = new ItemStack(IUItem.basemodules.getStack(7));
        IUItem.storagemodule1 = new ItemStack(IUItem.basemodules.getStack(8));
        IUItem.outputmodule = new ItemStack(IUItem.basemodules.getStack(10));
        IUItem.outputmodule1 = new ItemStack(IUItem.basemodules.getStack(11));
        IUItem.phase_module = new ItemStack(IUItem.basemodules.getStack(12));
        IUItem.phase_module1 = new ItemStack(IUItem.basemodules.getStack(13));
        IUItem.phase_module2 = new ItemStack(IUItem.basemodules.getStack(14));
        IUItem.moonlinse_module = new ItemStack(IUItem.basemodules.getStack(15));
        IUItem.moonlinse_module1 = new ItemStack(IUItem.basemodules.getStack(16));
        IUItem.moonlinse_module2 = new ItemStack(IUItem.basemodules.getStack(17));
        IUItem.module8 = new ItemStack(IUItem.module7.getStack(10), 1);
        IUItem.FluidCell = new ItemStack(IUItem.fluidCell.getItem());
    }


    public static void registerCommonRecipe(RecipeManager recipeManager) {

        recipeManager.setRecipeType(RECIPE_TYPE.register(recipeManager.getName().toLowerCase(), () -> new RecipeType<>() {
        }));
        recipeManager.setSerializer(RECIPE_SERIALIZER.register(recipeManager.getName().toLowerCase(), CommonSerializer::create));
    }

    public static void registerFluidRecipe(RecipeManager recipeManager) {
        if (Recipes.recipes.getRecipe(recipeManager.getName()) == null) {
            recipeManager.setRecipeType(RECIPE_TYPE.register(recipeManager.getName().toLowerCase(), () -> new RecipeType<>() {
            }));
            recipeManager.setSerializer(RECIPE_SERIALIZER.register(recipeManager.getName().toLowerCase(), CommonSerializer::create));
        } else {
            IBaseRecipe recipe = Recipes.recipes.getRecipe(recipeManager.getName());
            recipeManager.setRecipeType(recipe.getRecipeType());
            recipeManager.setSerializer(recipe.getSerializerType());
        }
    }
}
