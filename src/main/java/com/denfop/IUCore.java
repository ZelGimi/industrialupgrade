package com.denfop;

import com.denfop.api.Recipes;
import com.denfop.api.bee.BeeAI;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.crop.Crop;
import com.denfop.api.crop.CropInit;
import com.denfop.api.crop.CropRegistryData;
import com.denfop.datagen.recipe.CropDefinitionProvider;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import com.denfop.api.energy.networking.EnergyNetGlobal;
import com.denfop.api.guidebook.GuideBookCore;
import com.denfop.api.item.upgrade.BaseUpgradeSystem;
import com.denfop.api.item.upgrade.UpgradeSystem;
import com.denfop.api.multiblock.MultiBlockSystem;
import com.denfop.api.otherenergies.common.EnergyBase;
import com.denfop.api.otherenergies.cool.CoolNet;
import com.denfop.api.otherenergies.cool.CoolNetGlobal;
import com.denfop.api.otherenergies.heat.HeatNet;
import com.denfop.api.otherenergies.heat.HeatNetGlobal;
import com.denfop.api.otherenergies.pressure.PressureNet;
import com.denfop.api.otherenergies.pressure.PressureNetGlobal;
import com.denfop.api.otherenergies.transport.TransportNetGlobal;
import com.denfop.api.pollution.PollutionManager;
import com.denfop.api.pollution.radiation.RadiationSystem;
import com.denfop.api.recipe.*;
import com.denfop.api.solar.SolarEnergySystem;
import com.denfop.api.space.BaseSpaceSystem;
import com.denfop.api.space.SpaceInit;
import com.denfop.api.space.SpaceNet;
import com.denfop.api.space.dimension.SpaceDatagenRegistryBuilder;
import com.denfop.api.space.dimension.worldgen.SpaceWorldgenContent;
import com.denfop.api.space.fakebody.EventHandlerPlanet;
import com.denfop.api.space.upgrades.BaseSpaceUpgradeSystem;
import com.denfop.api.space.upgrades.SpaceUpgradeSystem;
import com.denfop.api.tesseract.TesseractSystem;
import com.denfop.api.vein.common.VeinSystem;
import com.denfop.api.vein.gas.GasVeinSystem;
import com.denfop.api.windsystem.WindSystem;
import com.denfop.api.windsystem.upgrade.RotorUpgradeSystem;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.blockentity.base.IManufacturerBlock;
import com.denfop.blockentity.bee.BlockEntityApiary;
import com.denfop.blockentity.mechanism.EnumTypeMachines;
import com.denfop.blockentity.mechanism.quarry.QuarryItem;
import com.denfop.blockentity.panels.entity.EnumSolarPanels;
import com.denfop.blockentity.smeltery.BlockEntitySmelteryController;
import com.denfop.blocks.FluidName;
import com.denfop.blocks.TileBlockCreator;
import com.denfop.config.ModConfig;
import com.denfop.datagen.*;
import com.denfop.datagen.blocktags.BlockTagsProvider;
import com.denfop.datagen.furnace.FurnaceProvider;
import com.denfop.datagen.itemtag.IItemTag;
import com.denfop.datagen.itemtag.ItemTagProvider;
import com.denfop.datagen.recipe.ColonyProvider;
import com.denfop.datagen.recipe.SpaceBodyResourceProvider;
import com.denfop.datagen.recipe.SpaceSystemProvider;
import com.denfop.entity.SmallBee;
import com.denfop.events.*;
import com.denfop.integration.one_probe.RegisterProvider;
import com.denfop.items.EnumInfoUpgradeModules;
import com.denfop.items.energy.EntityAdvArrow;
import com.denfop.items.energy.ItemNanoSaber;
import com.denfop.items.energy.ItemQuantumSaber;
import com.denfop.items.energy.ItemSpectralSaber;
import com.denfop.items.relocator.RelocatorNetwork;
import com.denfop.items.upgradekit.ItemUpgradePanelKit;
import com.denfop.network.NetworkManager;
import com.denfop.network.Sides;
import com.denfop.network.packet.PacketUpdateInformationAboutQuestsPlayer;
import com.denfop.network.packet.PacketUpdateRelocator;
import com.denfop.network.packet.PacketUpdateVeinData;
import com.denfop.proxy.ClientProxy;
import com.denfop.proxy.CommonProxy;
import com.denfop.recipe.IInputHandler;
import com.denfop.recipes.ScrapboxRecipeManager;
import com.denfop.register.InitMultiBlockSystem;
import com.denfop.register.Register;
import com.denfop.render.streak.PlayerStreakInfo;
import com.denfop.tabs.TabCore;
import com.denfop.utils.*;
import com.denfop.villager.TradingSystem;
import com.denfop.world.WorldBaseGen;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.data.DataGenerator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RecipesUpdatedEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.event.*;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import org.slf4j.Logger;

import java.util.*;

import static com.denfop.api.Recipes.inputFactory;
import static com.denfop.api.space.BaseSpaceSystem.fluidToLevel;
import static com.denfop.utils.ListInformationUtils.mechanism_info;
import static com.denfop.utils.ListInformationUtils.mechanism_info1;

@Mod(IUCore.MODID)
public class IUCore {
    public static final CreativeModeTab IUTab = new TabCore(0, "IUTab");
    public static final CreativeModeTab ModuleTab = new TabCore(1, "ModuleTab");
    public static final CreativeModeTab ItemTab = new TabCore(2, "ItemTab");
    public static final CreativeModeTab OreTab = new TabCore(3, "OreTab");
    public static final CreativeModeTab EnergyTab = new TabCore(4, "EnergyTab");
    public static final CreativeModeTab RecourseTab = new TabCore(5, "ResourceTab");
    public static final CreativeModeTab ReactorsTab = new TabCore(6, "ReactorsTab");
    public static final CreativeModeTab UpgradeTab = new TabCore(7, "UpgradeTab");
    public static final CreativeModeTab ElementsTab = new TabCore(9, "CraftingElementsTab");
    public static final CreativeModeTab ReactorsBlockTab = new TabCore(10, "ReactorsBlockTab");
    public static final CreativeModeTab CropsTab = new TabCore(11, "CropsTab");
    public static final CreativeModeTab BeesTab = new TabCore(12, "BeesTab");
    public static final CreativeModeTab GenomeTab = new TabCore(13, "GenomeTab");
    public static final CreativeModeTab SpaceTab = new TabCore(14, "SpaceTab");
    public static final CreativeModeTab fluidCellTab = new TabCore(15, "fluidCellTab");

    public static final String MODID = Constants.MOD_ID;
    public static final CommonProxy proxy;
    public static final Logger LOGGER = LogUtils.getLogger();
    public static final List<RecipeInputStack> get_all_list = new ArrayList<>();
    public static final List<QuarryItem> list_quarry = new ArrayList<>();
    public static final List<QuarryItem> get_ingot_quarry = new ArrayList<>();
    public static final List<QuarryItem> get_crushed_quarry = new ArrayList<>();
    public static final List<QuarryItem> get_polisher_quarry = new ArrayList<>();
    public static final List<QuarryItem> get_separator_quarry = new ArrayList<>();
    public static final List<QuarryItem> get_comb_crushed_quarry = new ArrayList<>();
    public static final Map<String, PlayerStreakInfo> mapStreakInfo = new HashMap<>();
    public static final Map<String, LootTable> lootTables = new HashMap<>();
    public static Sides<NetworkManager> network;
    public static Random random = new Random();
    public static RandomSource randomSource = new LegacyRandomSource(random.nextLong());
    public static KeyboardIU keyboard;
    public static FMLJavaModLoadingContext context;
    public static List<Runnable> runnableListAfterRegisterItem = new ArrayList<>();
    public static IUCore instance;
    public static Map<Item, Crop> cropMap = new HashMap<>();
    public static LootTable VOLCANO_TABLE;

    static {
        proxy = DistExecutor.unsafeRunForDist(() -> ClientProxy::new,() -> CommonProxy::new);
        IUCore.network = new Sides<>("com.denfop.network.NetworkManager", "com.denfop.network.NetworkManagerClient");
        keyboard = DistExecutor.unsafeRunForDist(() -> KeyboardClient::new,() -> KeyboardIU::new);
        Keys.instance = IUCore.keyboard;
    }

    public IUCore() {
        this.context = FMLJavaModLoadingContext.get();
        ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON, ModConfig.COMMON_SPEC);
        ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.CLIENT, ModConfig.CLIENT_SPEC);

        IUCore.instance = this;
        new TileBlockCreator();
        ElectricItem.manager = new ElectricItemManager();
        EnergyNetGlobal.instance = new EnergyNetGlobal();
        Recipes.registerRecipes();
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new TickHandlerIU());
        MinecraftForge.EVENT_BUS.register(new EventSaveData());
        MinecraftForge.EVENT_BUS.register(new Register());
        MinecraftForge.EVENT_BUS.register(new IUEventHandler());
        MinecraftForge.EVENT_BUS.register(new EventUpdate());

        Register.register();

        SpaceWorldgenContent.init();
        new WorldBaseGen();
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        modEventBus.addListener(this::registerContent);

        modEventBus.addListener(this::preInit);
        modEventBus.addListener(this::init);
        modEventBus.addListener(this::postInit);
        modEventBus.addListener(this::onAttributeCreate);
        modEventBus.addListener(this::gatherData);

        TradingSystem.init();
    }

    @SubscribeEvent
    public void gatherData(GatherDataEvent event) {
        DataGenerator gen = event.getGenerator();
        gen.addProvider(event.includeServer(), new com.denfop.datagen.recipe.CropDefinitionProvider(gen));
        gen.addProvider(event.includeServer(), new com.denfop.datagen.recipe.BeeDefinitionProvider(gen));
        gen.addProvider(event.includeServer(), new com.denfop.datagen.recipe.VeinDataProvider(gen));

        gen.addProvider(event.includeClient(), new RecipeProvider(gen));
        gen.addProvider(event.includeClient(), new FurnaceProvider(gen));
        BlockTagsProvider blockTags = new BlockTagsProvider(gen, event.getExistingFileHelper());
        gen.addProvider(event.includeClient(), blockTags);
        gen.addProvider(event.includeClient(), new ItemTagProvider(gen, blockTags, event.getExistingFileHelper()));

        gen.addProvider(event.includeClient(), new IUPoiTypeTagsProvider(gen, event.getExistingFileHelper()));
        gen.addProvider(event.includeClient(), new IULootTableProvider(gen));
        gen.addProvider(event.includeClient(), new IULootModifierProvider(gen));
        gen.addProvider(event.includeClient(), new PaintingVariantTagsProvider(gen, event.getExistingFileHelper()));

        SpaceDatagenRegistryBuilder.addDataProviders(event);
        gen.addProvider(event.includeClient(), new IndustrialRecipeDataProvider(gen));
        gen.addProvider(
                event.includeClient(),
                new SpaceSystemProvider(
                gen
        )
        );
        gen.addProvider(
                event.includeServer(),
                new SpaceBodyResourceProvider(gen)
        );
        gen.addProvider(
                event.includeServer(),
                new ColonyProvider(
                gen
        )
        );
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        BlockEntityBase.setServerStopping(true);
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        BlockEntityBase.clearLifecycleUnloadState();
    }

    @SubscribeEvent
    public void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof Level level) {
            BlockEntityBase.markLevelUnloading(level);
        }
    }

    public static void addrecipe(
            ItemStack stack,
            double matter,
            double sunmatter,
            double aquamatter,
            double nethermatter,
            double nightmatter,
            double earthmatter,
            double endmatter,
            double aermatter
    ) {
        CompoundTag nbt = new CompoundTag();
        double[] quantitysolid = {Precision.round(matter, 2),
                    Precision.round(sunmatter, 2), Precision.round(aquamatter, 2),
                    Precision.round(nethermatter, 2), Precision.round(nightmatter, 2),
                    Precision.round(earthmatter, 2),
                    Precision.round(endmatter, 2), Precision.round(aermatter, 2)};
        for (int i = 0; i < quantitysolid.length; i++) {
            ModUtils.SetDoubleWithoutItem(nbt,("quantitysolid_" + i), quantitysolid[i]);
        }
        final IInputHandler input = inputFactory;
        if (stack.isEmpty()) {
            return;
        }
        List<TagKey<Item>> list1 = stack.getItem().builtInRegistryHolder().tags().toList();
        if (list1.isEmpty()) {
            Recipes.recipes.addRecipe("converter", new BaseMachineRecipe(new Input(input.getInput(stack)),
                    new RecipeOutput(
                    nbt,
                    stack
            )));
        } else {
            Recipes.recipes.addRecipe(
                    "converter",
                    new BaseMachineRecipe(new Input(input.getInput(list1)), new RecipeOutput(
                    nbt,
                    stack
            ))
            );
        }
    }

    @SubscribeEvent
    public void onAttributeCreate(EntityAttributeCreationEvent event) {
        event.put(IUItem.entity_bee.get(), SmallBee.createAttributes().build());
    }

    @SubscribeEvent
    @OnlyIn(Dist.CLIENT)
    public void registerData(TickEvent.PlayerTickEvent event) {
        if (event.player.level != null) {
            if (mechanism_info.isEmpty()) {
                ListInformationUtils.init();
                List<MultiBlockEntity> tiles = TileBlockCreator.instance.getAllTiles();
                for (MultiBlockEntity tileBlock : tiles)

                    if (tileBlock.getDummyTe() instanceof IManufacturerBlock) {
                        if (!mechanism_info1.containsKey(tileBlock)) {
                            mechanism_info1.put(tileBlock, tileBlock.getDummyTe().getPickBlock(null, null).getHoverName());
                        }
                    }
            }
        }
    }

    public void registerData(Level level) {
        ListInformationUtils.init();
        List<MultiBlockEntity> tiles = TileBlockCreator.instance.getAllTiles();
        if (!mechanism_info1.isEmpty())
            for (MultiBlockEntity tileBlock : tiles)

                if (tileBlock.getDummyTe() instanceof IManufacturerBlock) {
                    if (!mechanism_info1.containsKey(tileBlock)) {
                        mechanism_info1.put(tileBlock, tileBlock.getDummyTe().getPickBlock(null, null).getHoverName());
                    }
                }
    }

    @SubscribeEvent
    public void blindness(LivingHurtEvent event) {
        Level world = event.getEntity().level;
        if (world.isClientSide()) {
            return;
        }

        Entity sourceEntity = event.getSource().getDirectEntity();
        if (!(sourceEntity instanceof EntityAdvArrow tippedArrow)) {
            return;
        }

        try {
            ItemStack stack = tippedArrow.getStack();
            boolean blindness = UpgradeSystem.system.hasModules(EnumInfoUpgradeModules.BLINDNESS, stack);
            if (!blindness) {
                return;
            }

            event.getEntity().addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60));
            tippedArrow.discard();
        } catch (Exception e) {
            tippedArrow.discard();
        }
    }

    @SubscribeEvent
    public void onLootTableLoad(LootTableLoadEvent event) {
        ResourceLocation name = event.getName();

        if (name.getPath().startsWith("entities/")) {
            String id = name.toString();

            int colonIndex = id.indexOf(':');
            int slashIndex = id.indexOf('/');
            if (colonIndex >= 0 && slashIndex > colonIndex) {
                StringBuilder builder = new StringBuilder(id);
                builder.delete(colonIndex + 1, slashIndex + 1);

                if (builder.toString().contains("sheep")) {
                    int index = builder.indexOf("/");
                    if (index >= 0) {
                        builder.replace(index, index + 1, "_");
                    }
                }

                String key = builder.toString();
                lootTables.put(key, event.getTable());

                if (key.equals("minecraft:iron_golem")) {
                    lootTables.put("minecraft:villager_golem", event.getTable());
                }
            }
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!event.getEntity().getLevel().isClientSide())
            IUCore.keyboard.removePlayerReferences(event.getEntity());
    }

    private void registerContent(RegisterEvent event) {
        if (Objects.equals(event.getForgeRegistry(), ForgeRegistries.ITEMS)) {
            Register.writeItems();
        }
    }

    public void init(InterModEnqueueEvent setup) {
        proxy.init();
        com.denfop.api.crop.CropNetwork.init();
        com.denfop.api.bee.BeeNetwork.init();
        com.denfop.api.bee.BeeInit.initAI();
        if (ModList.get().isLoaded("theoneprobe")) {
            RegisterProvider registerProvider = new RegisterProvider();
            registerProvider.registerIMC(setup);
        }

        EnumTypeMachines.writeSound();
    }

    public void postInit(FMLLoadCompleteEvent setup) {
        ((RecipesCore) Recipes.recipes).setCanAdd(false);
        BlockEntityApiary.beeAI = BeeAI.beeAI;
        proxy.postInit();
        new GuideBookCore();
        GuideBookCore.init();
        for (IItemTag iItemTag : ItemTagProvider.list) {
            Item item = iItemTag.getItem();
            String[] stringTags = iItemTag.getTags();
            for (String stringTag : stringTags) {
                ItemTagProvider.mapItems.computeIfAbsent(new ResourceLocation(stringTag), k -> new ArrayList<>()).add(new ItemStack(item));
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
        if (IUItem.machine == null)
            Register.writeItems();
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
        fluidToLevel.put(FluidName.fluidhydrazine.getInstance().get(), 1);
        fluidToLevel.put(FluidName.fluiddimethylhydrazine.getInstance().get(), 2);
        fluidToLevel.put(FluidName.fluiddecane.getInstance().get(), 3);
        fluidToLevel.put(FluidName.fluidxenon.getInstance().get(), 4);
    }

    public void addRawMaterials(String tag, Item item) {
        String[] stringTags = new String[]{"forge:raw_materials/" + tag};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(new ResourceLocation(stringTag.toLowerCase()), k -> new ArrayList<>())
                    .add(new ItemStack(item));
        }
    }

    public void addStorageBlocks(String tag, Item item) {
        String[] stringTags = new String[]{"forge:storage_blocks/" + tag};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(new ResourceLocation(stringTag.toLowerCase()), k -> new ArrayList<>())
                    .add(new ItemStack(item));
        }
    }

    public void addCustomMinecraft(String tag, Item item) {
        String[] stringTags = new String[]{"minecraft:" + tag};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(new ResourceLocation(stringTag.toLowerCase()), k -> new ArrayList<>())
                    .add(new ItemStack(item));
        }
    }

    public void addCustom(String tag, Item item) {
        String[] stringTags = new String[]{"forge:" + tag};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(new ResourceLocation(stringTag.toLowerCase()), k -> new ArrayList<>())
                    .add(new ItemStack(item));
        }
    }

    public void addPlate(String tag, Item item) {
        String[] stringTags = new String[]{"forge:plates/" + tag, "forge:plates"};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(new ResourceLocation(stringTag.toLowerCase()), k -> new ArrayList<>())
                    .add(new ItemStack(item));
        }
    }

    public void addPlateDense(String tag, Item item) {
        String[] stringTags = new String[]{"forge:platedense/" + tag, "forge:platedense"};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(new ResourceLocation(stringTag.toLowerCase()), k -> new ArrayList<>())
                    .add(new ItemStack(item));
        }
    }

    public void addIngot(String tag, Item item) {
        String[] stringTags = new String[]{"forge:ingots/" + tag, "forge:ingots"};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(new ResourceLocation(stringTag.toLowerCase()), k -> new ArrayList<>())
                    .add(new ItemStack(item));
        }
    }

    public void addDust(String tag, Item item) {
        String[] stringTags = new String[]{"forge:dusts/" + tag, "forge:dusts"};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(new ResourceLocation(stringTag.toLowerCase()), k -> new ArrayList<>())
                    .add(new ItemStack(item));
        }
    }

    public void addCasing(String tag, Item item) {
        String[] stringTags = new String[]{"forge:casings/" + tag, "forge:casings"};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(new ResourceLocation(stringTag.toLowerCase()), k -> new ArrayList<>())
                    .add(new ItemStack(item));
        }
    }

    public void addGem(String tag, Item item) {
        String[] stringTags = new String[]{"forge:gems/" + tag, "forge:gems"};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(new ResourceLocation(stringTag.toLowerCase()), k -> new ArrayList<>())
                    .add(new ItemStack(item));
        }
    }

    public void preInit(FMLCommonSetupEvent setup) {
        new VeinSystem();
        new GasVeinSystem();
        HeatNet.instance = HeatNetGlobal.initialize();
        CoolNet.instance = CoolNetGlobal.initialize();
        PressureNet.instance = PressureNetGlobal.initialize();

        SolarEnergySystem.system = new SolarEnergySystem();
        new MultiBlockSystem();
        new RadiationSystem();
        new WindSystem();
        EnergyBase.init();
        TransportNetGlobal.initialize();
        TesseractSystem.init();
        PollutionManager.pollutionManager = new PollutionManager();
        SpaceNet.instance = new BaseSpaceSystem();
        SpaceUpgradeSystem.system = new BaseSpaceUpgradeSystem();
        RelocatorNetwork.init();
        UpgradeSystem.system = new BaseUpgradeSystem();
        new RotorUpgradeSystem();
        new com.denfop.api.water.upgrade.RotorUpgradeSystem();
        EnergyNetGlobal.initialize();
        proxy.preInit();
        InitMultiBlockSystem.init();
        IUItem.register_mineral();
        EnumSolarPanels.registerTile();
        ItemUpgradePanelKit.EnumSolarPanelsKit.registerkit();
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        BlockEntityBase.setServerStopping(false);
        ServerLevel world = event.getServer().overworld();

        if (!world.isClientSide) {
            EventHandlerPlanet.data = world.getDataStorage().computeIfAbsent(WorldSavedDataIU::new, WorldSavedDataIU::new,
                    Constants.MOD_ID);

            EventHandlerPlanet.data.setWorld((Level) world);
            EventHandlerPlanet.data.setDirty(true);
        }
    }

    @SubscribeEvent
    public void tickQuestBook(net.minecraftforge.event.TickEvent.PlayerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END)
            return;
        if (event.player instanceof ServerPlayer player)
            com.denfop.api.guidebook.QuestProgress.tick(player);
    }

    @SubscribeEvent
    public void loginPlayer(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity().getLevel().isClientSide) {
            return;
        }
        if (!GuideBookCore.uuidGuideMap.containsKey(event.getEntity().getUUID())) {
            GuideBookCore.instance.load(event.getEntity().getUUID(), event.getEntity());
            event.getEntity().addItem(new ItemStack(IUItem.book.getItem()));
            event.getEntity().addItem(new ItemStack(IUItem.veinsencor.getStack(0)));
        } else {
            GuideBookCore.instance.loadOrThrow(event.getEntity().getUUID());
            new PacketUpdateInformationAboutQuestsPlayer(GuideBookCore.uuidGuideMap.get(event.getEntity().getUUID()),
                    event.getEntity());
        }

        new PacketUpdateRelocator(event.getEntity());
    }

    @SubscribeEvent
    public void datapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null)
            return;
        var server = event.getPlayerList().getServer();
        reloadRecipe(server.getRecipeManager());
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartedEvent event) {
        registerData(event.getServer().overworld());
        reloadRecipe(event.getServer().getRecipeManager());
    }

    @SubscribeEvent
    @OnlyIn(Dist.CLIENT)
    public void onRecipesUpdated(
            RecipesUpdatedEvent event
    ) {
        var minecraft = Minecraft.getInstance();

        if (minecraft.getSingleplayerServer() != null)
            return;
        reloadRecipe(event.getRecipeManager());
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            ++ItemQuantumSaber.ticker;
            ++ItemSpectralSaber.ticker;
            ++ItemNanoSaber.ticker;
        }
    }

    public void reloadRecipe(RecipeManager recipeManager) {
        Recipes.recipes.reset();
        new ScrapboxRecipeManager();
        for (IBaseRecipe baseRecipe : Recipes.recipes.getAllBaseRecipe()) {
            for (Recipe<?> recipe : recipeManager.getAllRecipesFor(baseRecipe.getType())) {
                if (recipe instanceof IndustrialRecipe industrialRecipe) {
                    if (industrialRecipe.getRecipe() != null)
                        Recipes.recipes.addRecipe(industrialRecipe.getName(),
                                industrialRecipe.getRecipe().reload()
                        );
                    if (industrialRecipe.getFluidRecipe() != null)
                        Recipes.recipes.getRecipeFluid().addRecipe(industrialRecipe.getName(),
                                industrialRecipe.getFluidRecipe().reload()
                        );
                }
            }
        }

        updateRecipe(recipeManager);
        updateRecipeQuarry();
        BlockEntitySmelteryController.mapRecipes.clear();
        BlockEntitySmelteryController.mapRecipes1.clear();
        List<BaseFluidMachineRecipe> smelteryMix =
                Recipes.recipes.getRecipeFluid()
                .getRecipeList("smeltery_mix");
        for (BaseFluidMachineRecipe baseMachineRecipe : smelteryMix) {
            BlockEntitySmelteryController.mapRecipes.put(baseMachineRecipe.input.getInputs(), baseMachineRecipe.getOutput_fluid()
                    .get(0));
        }
        List<BaseFluidMachineRecipe> smelterySeparate =
                Recipes.recipes.getRecipeFluid()
                .getRecipeList("smeltery_separate");
        for (BaseFluidMachineRecipe baseMachineRecipe : smelterySeparate) {
            BlockEntitySmelteryController.mapRecipes1.put(baseMachineRecipe.input.getInputs().get(0), baseMachineRecipe
                    .getOutput_fluid());
        }
        Collection<SmeltingRecipe> furnaceRecipes = recipeManager.getAllRecipesFor(RecipeType.SMELTING);

        for (SmeltingRecipe recipe : furnaceRecipes) {
            try {
                ItemStack input = recipe.getIngredients().get(0).getItems()[0];
                ItemStack output = recipe.getResultItem();
                if (input.isEmpty()) {
                    continue;
                }
                CompoundTag nbt = new CompoundTag();
                try {
                    nbt.putFloat("experience", recipe.getExperience());
                } catch (Exception e) {
                    nbt.putFloat("experience", 0.1F);
                }
                Recipes.recipes.addRecipe(
                        "furnace",
                        new BaseMachineRecipe(
                        new Input(
                        inputFactory.getInput(input)
                ),
                        new RecipeOutput(nbt, output)
                )
                );
            } catch (Exception ignored) {
            }
        }
        SpaceInit.reset();
        SpaceInit.jsonInit(recipeManager);
        SpaceInit.initFromSpaceNet();
    }

    private void updateRecipeQuarry() {
        List<List<QuarryItem>> list_for_quarry = List.of(list_quarry, get_ingot_quarry, get_crushed_quarry,
                get_polisher_quarry, get_separator_quarry, get_comb_crushed_quarry);
        list_for_quarry.forEach(List::clear);
        get_all_list.clear();
        List<String> list_recipes = List.of("quantum_quarry", "quantum_quarry_furnace", "quantum_quarry_macerator",
                "quantum_quarry_polisher", "quantum_quarry_separator", "quantum_quarry_comb_macerator");
        for (int i = 0; i < list_for_quarry.size(); i++) {
            String recipe = list_recipes.get(i);
            List<BaseMachineRecipe> quarryRecipes =
                    Recipes.recipes
                    .getRecipeList(recipe);
            List<QuarryItem> quarryItems = list_for_quarry.get(i);
            for (BaseMachineRecipe baseMachineRecipe : quarryRecipes) {
                var inputKey = baseMachineRecipe.output.inputs.get(0);

                if (inputKey.hasTag()) {
                    quarryItems.add(new QuarryItem(inputKey.getTag(), inputKey.getAmount()));
                } else {
                    quarryItems.add(new QuarryItem(inputKey.getInputs().get(0)));
                }
                RecipeInputStack input = new RecipeInputStack(baseMachineRecipe.output.inputs.get(0));
                if (!get_all_list.contains(input))
                    get_all_list.add(input);
            }
        }
    }

    public void updateRecipe(RecipeManager manager) {
        Map<List<List<ItemStack>>, MatterRecipe> itemStackMap1 = new HashMap<>();
        long startTime = System.nanoTime();
        List<CraftingRecipe> listRecipes = manager.getAllRecipesFor(RecipeType.CRAFTING);
        List<MatterRecipe> matterRecipeList = new ArrayList<>();
        IUCore.LOGGER.debug("Checking recipes {} ", listRecipes.size());

        for (CraftingRecipe r : listRecipes) {
            List<List<ItemStack>> itemStackList = new ArrayList<>();
            for (Ingredient ingredient : r.getIngredients()) {
                List<ItemStack> itemStackList1;
                itemStackList1 = Arrays.asList(ingredient.getItems());
                if (!itemStackList1.isEmpty()) {
                    itemStackList.add(itemStackList1);
                }
            }
            ItemStack output = ItemStack.EMPTY;
            output = r.getResultItem();
            if (output == ItemStack.EMPTY)
                continue;
            final CompoundTag nbt = ModUtils.nbtOrNull(output);

            if ((nbt != null && nbt.contains("RSControl"))) {
                continue;
            }
            if (Recipes.recipes.getRecipeOutput("converter", false, output) != null) {
                continue;
            }
            MatterRecipe matterRecipe = new MatterRecipe(r.getResultItem());
            matterRecipeList.add(matterRecipe);
            itemStackMap1.put(itemStackList, matterRecipe);
        }
        IUCore.LOGGER.debug(
                "Finished checking recipes for converter matter after {} ms.",
                (System.nanoTime() - startTime) / 1000000L
        );
        startTime = System.nanoTime();
        Map<List<List<ItemStack>>, MatterRecipe> itemStackMap3 = new HashMap<>();
        final long startTime1 = System.nanoTime();
        for (int i = 0; i < 1; i++) {
            for (Map.Entry<List<List<ItemStack>>, MatterRecipe> entry : itemStackMap1.entrySet()) {
                List<List<ItemStack>> list = entry.getKey();
                final ItemStack output = entry.getValue().getStack();
                MatterRecipe matterRecipe = entry.getValue();
                if (matterRecipe.can()) {
                    continue;
                }
                List<List<ItemStack>> list2 = new ArrayList<>();
                for (List<ItemStack> list1 : list) {
                    boolean need_continue = false;
                    for (ItemStack stack : list1) {
                        BaseMachineRecipe recipe = Recipes.recipes.getRecipeOutput("converter", false, stack);
                        if (recipe == null) {
                            continue;
                        }
                        need_continue = true;
                        matterRecipe.addMatter(stack.getCount() * recipe.output.metadata.getDouble("quantitysolid_0") / output
                                .getCount());
                        matterRecipe.addSun(stack.getCount() * recipe.output.metadata.getDouble("quantitysolid_1") / output
                                .getCount());
                        matterRecipe.addAqua(stack.getCount() * recipe.output.metadata.getDouble("quantitysolid_2") / output
                                .getCount());
                        matterRecipe.addNether(stack.getCount() * recipe.output.metadata.getDouble("quantitysolid_3") / output
                                .getCount());
                        matterRecipe.addNight(stack.getCount() * recipe.output.metadata.getDouble("quantitysolid_4") / output
                                .getCount());
                        matterRecipe.addEarth(stack.getCount() * recipe.output.metadata.getDouble("quantitysolid_5") / output
                                .getCount());
                        matterRecipe.addEnd(stack.getCount() * recipe.output.metadata.getDouble("quantitysolid_6") / output
                                .getCount());
                        matterRecipe.addAer(stack.getCount() * recipe.output.metadata.getDouble("quantitysolid_7") / output
                                .getCount());
                        list2.add(list1);
                        break;
                    }
                    if (!need_continue) {
                        break;
                    }
                }
                list.removeIf(list2::contains);
                if (list.isEmpty()) {
                    matterRecipe.setCan(true);
                    itemStackMap3.put(list, matterRecipe);
                }
            }
            List<MatterRecipe> matterRecipeList1 = new ArrayList<>();
            matterRecipeList.forEach(matterRecipe1 -> {
                if (matterRecipe1.can()) {
                    try {
                        addrecipe(matterRecipe1.getStack(),
                                Precision.round(matterRecipe1.getMatter(), 2),
                                Precision.round(matterRecipe1.getSun(), 2)
                                ,
                                Precision.round(matterRecipe1.getAqua(), 2),
                                Precision.round(matterRecipe1.getNether(), 2),
                                Precision.round(matterRecipe1.getNight(), 2),
                                Precision.round(matterRecipe1.getEarth(), 2),
                                Precision.round(matterRecipe1.getEnd(), 2),
                                Precision.round(matterRecipe1.getAer(), 2)
                        );
                        matterRecipeList1.add(matterRecipe1);
                    } catch (Exception e) {
                    }
                    ;
                }
            });
            matterRecipeList.removeAll(matterRecipeList1);
            itemStackMap3.forEach((key, value) -> itemStackMap1.remove(key));
            IUCore.LOGGER.debug("Finished  %d stage recipes for converter matter after {} ms. ", i,
                    (System.nanoTime() - startTime) / 1000000L
            );
            startTime = System.nanoTime();
        }

        IUCore.LOGGER.debug("Finished adding recipes for converter matter after {} ms.",(System.nanoTime()
                - startTime1) / 1000000L
        );
        matterRecipeList.clear();
        itemStackMap1.clear();
        IUItem.machineRecipe = Recipes.recipes.getRecipeStack("converter");
        IUItem.fluidMatterRecipe = Recipes.recipes.getRecipeStack("replicator");
    }
}
