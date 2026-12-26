package com.denfop;

import com.denfop.api.Recipes;
import com.denfop.api.bee.BeeAI;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.crop.CropInit;
import com.denfop.api.crop.ICrop;
import com.denfop.api.energy.networking.EnergyNetGlobal;
import com.denfop.api.guidebook.GuideBookCore;
import com.denfop.api.guidebook.QuestProgress;
import com.denfop.api.item.upgrade.BaseUpgradeBaseSystem;
import com.denfop.api.item.upgrade.UpgradeSystem;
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
import com.denfop.api.reactors.IReactorItem;
import com.denfop.api.recipe.*;
import com.denfop.api.solar.SolarEnergySystem;
import com.denfop.api.space.dimension.SpaceBootstrap;
import com.denfop.api.space.BaseSpaceSystem;
import com.denfop.api.space.SpaceInit;
import com.denfop.api.space.SpaceNet;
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
import com.denfop.blockentity.collision.BlockEntityCollisionProxy;
import com.denfop.blockentity.mechanism.EnumTypeMachines;
import com.denfop.blockentity.mechanism.quarry.QuarryItem;
import com.denfop.blockentity.panels.entity.EnumSolarPanels;
import com.denfop.blockentity.smeltery.BlockEntitySmelteryController;
import com.denfop.blocks.BlockCollisionProxy;
import com.denfop.blocks.FluidName;
import com.denfop.blocks.TileBlockCreator;
import com.denfop.config.ModConfig;
import com.denfop.datagen.DatagenComponentBootstrap;
import com.denfop.datagen.*;
import com.denfop.datagen.blocktags.BlockTagsProvider;
import com.denfop.datagen.itemtag.IItemTag;
import com.denfop.datagen.itemtag.ItemTagProvider;
import com.denfop.datagen.recipe.ColonyProvider;
import com.denfop.datagen.recipe.SpeciesDefinitionProvider;
import com.denfop.datagen.recipe.VeinDataProvider;
import com.denfop.datagen.recipe.SpaceBodyResourceProvider;
import com.denfop.datagen.recipe.SpaceSystemProvider;
import com.denfop.dataregistry.DataBlock;
import com.denfop.dataregistry.DataBlockEntity;
import com.denfop.dataregistry.DataItem;
import com.denfop.entity.SmallBee;
import com.denfop.events.EventUpdate;
import com.denfop.events.IUEventHandler;
import com.denfop.events.TickHandlerIU;
import com.denfop.events.WorldSavedDataIU;
import com.denfop.items.EnumInfoUpgradeModules;
import com.denfop.items.ItemFluidCapabilities;
import com.denfop.items.energy.EntityAdvArrow;
import com.denfop.items.energy.ItemNanoSaber;
import com.denfop.items.energy.ItemQuantumSaber;
import com.denfop.items.energy.ItemSpectralSaber;
import com.denfop.items.relocator.RelocatorNetwork;
import com.denfop.items.upgradekit.ItemUpgradePanelKit;
import com.denfop.network.DistExecutor;
import com.denfop.network.NetworkManager;
import com.denfop.network.Sides;
import com.denfop.network.packet.PacketUpdateInformationAboutQuestsPlayer;
import com.denfop.network.packet.PacketUpdateRelocator;
import com.denfop.network.packet.PacketUpdateVeinData;
import com.denfop.proxy.ClientProxy;
import com.denfop.proxy.CommonProxy;
import com.denfop.recipe.IInputHandler;
import com.denfop.recipe.RecipeStacks;
import com.denfop.recipes.ScrapboxRecipeManager;
import com.denfop.register.InitMultiBlockSystem;
import com.denfop.register.Register;
import com.denfop.render.streak.PlayerStreakInfo;
import com.denfop.tabs.IItemTab;
import com.denfop.tabs.TabCore;
import com.denfop.utils.*;
import com.denfop.villager.TradingSystem;
import com.denfop.world.WorldBaseGen;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.DefaultDataComponentsBoundEvent;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.slf4j.Logger;

import java.util.*;
import java.util.concurrent.ExecutionException;

import static com.denfop.api.Recipes.inputFactory;
import static com.denfop.api.space.BaseSpaceSystem.fluidToLevel;
import static com.denfop.api.space.dimension.SpaceDatagenRegistryBuilder.createBuiltinBuilder;
import static com.denfop.utils.ListInformationUtils.mechanism_info;
import static com.denfop.utils.ListInformationUtils.mechanism_info1;


@Mod(IUCore.MODID)
public class IUCore {
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final List<RecipeInputStack> get_all_list = new ArrayList<>();
    public static final List<QuarryItem> list_quarry = new ArrayList<>();
    public static final List<QuarryItem> get_ingot_quarry = new ArrayList<>();
    public static final List<QuarryItem> get_crushed_quarry = new ArrayList<>();
    public static final List<QuarryItem> get_polisher_quarry = new ArrayList<>();
    public static final List<QuarryItem> get_separator_quarry = new ArrayList<>();
    public static final List<QuarryItem> get_comb_crushed_quarry = new ArrayList<>();


    public static final String MODID = Constants.MOD_ID;
    public static final Map<String, PlayerStreakInfo> mapStreakInfo = new HashMap<>();
    public static final Map<String, LootTable> lootTables = new HashMap<>();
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
    public static Random random = new Random();
    public static IUCore instance;
    public static IEventBus context;
    public static CommonProxy proxy;
    public static Sides<NetworkManager> network;
    public static KeyboardIU keyboard;
    public static List<Runnable> runnableListAfterRegisterItem = new ArrayList<>();
    public static Map<Item, ICrop> cropMap = new HashMap<>();
    public static LootTable VOLCANO_TABLE;
    public static List<String> players = new LinkedList<>();
    public static long seed_level;
    public final ModContainer modContainer;
    private boolean stackContentInitialized;
    List<DeferredHolder<Item, ?>> objects = new ArrayList<>();
    Map<Integer, List<IReactorItem>> levelsReactorItem = new HashMap<>();

    public IUCore(ModContainer container, IEventBus modEventBus) {
        context = modEventBus;
        modContainer = container;
        IUCore.instance = this;
        proxy = DistExecutor.unsafeRunForDist(() -> ClientProxy::new, () -> CommonProxy::new);
        IUCore.network = new Sides<>("com.denfop.network.NetworkManager", "com.denfop.network.NetworkManagerClient");
        keyboard = DistExecutor.unsafeRunForDist(() -> KeyboardClient::new, () -> KeyboardIU::new);
        Keys.instance = IUCore.keyboard;
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.COMMON, ModConfig.COMMON_SPEC);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT, ModConfig.CLIENT_SPEC);

        new TileBlockCreator();
        ElectricItem.manager = new ElectricItemManager();
        EnergyNetGlobal.instance = new EnergyNetGlobal();
        Recipes.registerRecipes();

        TradingSystem.init();
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(new TickHandlerIU());
        NeoForge.EVENT_BUS.register(new EventUpdate());
        new Register();
        IUEventHandler events = new IUEventHandler();
        NeoForge.EVENT_BUS.register(events);
        if (FMLEnvironment.getDist().isClient()) {
            NeoForge.EVENT_BUS.addListener(events::addInformItem);
            NeoForge.EVENT_BUS.addListener(events::addInfo);
        }
        Register.register();
        new WorldBaseGen();
        new SpaceWorldgenContent();
        modEventBus.addListener(this::registerItemTab);
        modEventBus.addListener(Register::registerItemNames);


        modEventBus.addListener(GatherDataEvent.Server.class, this::gatherData);
        modEventBus.addListener(GatherDataEvent.Client.class, this::gatherData);
        modEventBus.addListener(this::preInit);
        modEventBus.addListener(this::init);
        modEventBus.addListener(this::registerCapabilities);
        modEventBus.addListener(this::onAttributeCreate);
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
            ModUtils.SetDoubleWithoutItem(nbt, ("quantitysolid_" + i), quantitysolid[i]);
        }
        final IInputHandler input = inputFactory;
        if (stack.isEmpty()) {
            return;
        }
        List<TagKey<Item>> list1 = stack.getItem().builtInRegistryHolder().tags().toList();
        if (list1.isEmpty()) {
            Recipes.recipes.addRecipe("converter", new BaseMachineRecipe(new Input(input.getInput(stack)), new RecipeOutput(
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

    public void onAttributeCreate(EntityAttributeCreationEvent event) {
        event.put(IUItem.entity_bee.get(), SmallBee.createAttributes().build());
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        BlockEntityBase.setServerStopping(false);
        IUCore.seed_level = event.getServer()
                .getWorldGenSettings()
                .options()
                .seed();
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        BlockEntityBase.setServerStopping(true);
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        BlockEntityBase.clearLifecycleUnloadState();
    }

    public void registerCapabilities(RegisterCapabilitiesEvent event) {
        for (DeferredHolder<Item, ? extends Item> itemDeferredHolder : DataItem.objects) {
            Item item = itemDeferredHolder.value();
            if (item instanceof ItemFluidCapabilities capabilities) {
                event.registerItem(Capabilities.Fluid.ITEM, (stack, access) -> capabilities.initTransferCapabilities(access),
                        itemDeferredHolder.value());

            }
        }
        event.registerBlock(
                Capabilities.Item.BLOCK,
                (level, pos, state, be, side) -> be instanceof BlockEntityCollisionProxy block
                        ? block.getCapability(Capabilities.Item.BLOCK, side) : null,
                IUItem.COLLISION_PROXY.get()
        );
        event.registerBlock(
                Capabilities.Fluid.BLOCK,
                (level, pos, state, be, side) -> be instanceof BlockEntityCollisionProxy block
                        ? block.getCapability(Capabilities.Fluid.BLOCK, side) : null,
                IUItem.COLLISION_PROXY.get()
        );

        Block[] machines = DataBlockEntity.objectsBlock1.stream().map(DeferredHolder::value).toArray(Block[]::new);
        event.registerBlock(Capabilities.Item.BLOCK,
                (level, pos, state, be, side) -> be instanceof BlockEntityBase machine
                        ? machine.getCapability(Capabilities.Item.BLOCK, side) : null, machines);
        event.registerBlock(Capabilities.Fluid.BLOCK,
                (level, pos, state, be, side) -> be instanceof BlockEntityBase machine
                        ? machine.getCapability(Capabilities.Fluid.BLOCK, side) : null, machines);
        event.registerBlock(Capabilities.Energy.BLOCK,
                (level, pos, state, be, side) -> be instanceof BlockEntityBase machine
                        ? machine.getCapability(Capabilities.Energy.BLOCK, side) : null, machines);
    }

    public void gatherData(GatherDataEvent event) {
        DatagenComponentBootstrap.bindDefaults();
        Register.writeItems();
        CropInit.init();
        event.createDatapackRegistryObjects(createBuiltinBuilder());

        PackOutput packOutput = event.getGenerator().getPackOutput();
        var lookupProvider = event.getLookupProvider();
        event.addProvider(new IUPoiTypeTagsProvider(packOutput, lookupProvider));
        event.addProvider(new BlockTagsProvider(packOutput, lookupProvider));
        event.addProvider(new ItemTagProvider(packOutput, lookupProvider));
        event.addProvider(new RecipeProvider.Runner(packOutput, lookupProvider));
        event.addProvider(new IULootTableProvider(packOutput, lookupProvider));
        event.addProvider(new PaintingVariantTagsProvider(packOutput, lookupProvider));
        event.addProvider(new IULootModifierProvider(packOutput, lookupProvider));
        event.addProvider(new DamageTypeTags(packOutput, lookupProvider));
        try {
            event.addProvider(new IndustrialRecipeDataProvider(lookupProvider.get(), packOutput));
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while loading datagen registries", failure);
        } catch (ExecutionException failure) {
            throw new IllegalStateException("Cannot load datagen registries", failure.getCause());
        }
        event.createProvider(SpeciesDefinitionProvider::new);
        event.createProvider(VeinDataProvider::new);
        event.createProvider(SpaceSystemProvider::new);
        event.createProvider(SpaceBodyResourceProvider::new);
        event.createProvider(ColonyProvider::new);

    }

    @SubscribeEvent
    public void blindness(LivingDamageEvent.Post event) {
        Level world = event.getEntity().level();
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
        Identifier name = event.getName();
        if (name.equals(IULootTables.VOLCANO.identifier())) {
            VOLCANO_TABLE = event.getTable();
        }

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
    public void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof Level level) {
            BlockEntityBase.markLevelUnloading(level);
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            IUCore.keyboard.removePlayerReferences(event.getEntity());
            players.remove(event.getEntity().getName().getString());
        }

    }

    public void init(InterModEnqueueEvent setup) {
        proxy.init();
        DataItem.objects.forEach(item -> {
            if (item != null && item.get() instanceof IReactorItem) {
                levelsReactorItem
                        .computeIfAbsent(((IReactorItem) item.get()).getLevel(), k -> new LinkedList<>())
                        .add(((IReactorItem) item.get()));
            }
        });

        EnumTypeMachines.writeSound();
    }

    @SubscribeEvent
    public synchronized void onDefaultComponentsBound(DefaultDataComponentsBoundEvent event) {
        if (!event.shouldUpdateStaticData() || stackContentInitialized) {
            return;
        }

        Register.writeItems();
        CropInit.init();
        proxy.initializeStackContent();
        InitMultiBlockSystem.init();
        EnumSolarPanels.registerTile();
        initializeStackCatalogs();
        stackContentInitialized = true;
    }

    private void initializeStackCatalogs() {
        ((RecipesCore) Recipes.recipes).setCanAdd(false);
        BlockEntityApiary.beeAI = BeeAI.beeAI;
        cropMap.putAll(CropInit.defaultPlantingItems());
        proxy.postInit();
        new GuideBookCore();
        GuideBookCore.init();
        for (IItemTag iItemTag : ItemTagProvider.list) {
            Item item = iItemTag.getItem();
            String[] stringTags = iItemTag.getTags();
            for (String stringTag : stringTags) {
                ItemTagProvider.mapItems.computeIfAbsent(Identifier.parse(stringTag), k -> new ArrayList<>()).add(new ItemStack(item));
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
        addGem("quarts", Items.QUARTZ);
        addGem("lapis", Items.LAPIS_LAZULI);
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

    public void addCustom(String tag, Item item) {
        String[] stringTags = new String[]{"c:" + tag};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(Identifier.parse(stringTag.toLowerCase()), k -> new ArrayList<>()).add(new ItemStack(item));

        }
    }

    public void addPlate(String tag, Item item) {
        String[] stringTags = new String[]{"c:plates/" + tag, "c:plates"};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(Identifier.parse(stringTag.toLowerCase()), k -> new ArrayList<>()).add(new ItemStack(item));

        }
    }

    public void addPlateDense(String tag, Item item) {
        String[] stringTags = new String[]{"c:platedense/" + tag, "c:platedense"};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(Identifier.parse(stringTag.toLowerCase()), k -> new ArrayList<>()).add(new ItemStack(item));

        }
    }

    public void addIngot(String tag, Item item) {
        String[] stringTags = new String[]{"c:ingots/" + tag, "c:ingots"};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(Identifier.parse(stringTag.toLowerCase()), k -> new ArrayList<>()).add(new ItemStack(item));

        }
    }

    public void addDust(String tag, Item item) {
        String[] stringTags = new String[]{"c:dusts/" + tag, "c:dusts"};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(Identifier.parse(stringTag.toLowerCase()), k -> new ArrayList<>()).add(new ItemStack(item));

        }
    }

    public void addCasing(String tag, Item item) {
        String[] stringTags = new String[]{"c:casings/" + tag, "c:casings"};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(Identifier.parse(stringTag.toLowerCase()), k -> new ArrayList<>()).add(new ItemStack(item));

        }
    }

    public void addGem(String tag, Item item) {
        String[] stringTags = new String[]{"c:gems/" + tag, "c:gems"};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(Identifier.parse(stringTag.toLowerCase()), k -> new ArrayList<>()).add(new ItemStack(item));

        }
    }


    public void preInit(FMLCommonSetupEvent setup) {

        new VeinSystem();
        new GasVeinSystem();
        HeatNet.instance = HeatNetGlobal.initialize();
        CoolNet.instance = CoolNetGlobal.initialize();
        PressureNet.instance = PressureNetGlobal.initialize();
        SolarEnergySystem.system = new SolarEnergySystem();
        new RadiationSystem();
        new WindSystem();
        EnergyBase.init();
        TransportNetGlobal.initialize();
        TesseractSystem.init();
        PollutionManager.pollutionManager = new PollutionManager();
        SpaceNet.instance = new BaseSpaceSystem();
        SpaceUpgradeSystem.system = new BaseSpaceUpgradeSystem();
        RelocatorNetwork.init();
        UpgradeSystem.system = new BaseUpgradeBaseSystem();
        new RotorUpgradeSystem();
        new com.denfop.api.water.upgrade.RotorUpgradeSystem();
        EnergyNetGlobal.initialize();
        proxy.preInit();
        IUItem.register_mineral();
        ItemUpgradePanelKit.EnumSolarPanelsKit.registerkit();


    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        var server = event.getServer();
        ServerLevel world = server.overworld();
        if (world != null) {
            EventHandlerPlanet.data = WorldSavedDataIU.open(world);
            EventHandlerPlanet.data.setWorld(world);
            EventHandlerPlanet.data.setDirty(true);
            registerData(world);
        }
        reloadRecipe(server.getRecipeManager(), server.registryAccess());
    }

    public void registerItemTab(BuildCreativeModeTabContentsEvent event) {
        if (objects.isEmpty()) {
            objects.addAll(DataItem.objects);
            objects.addAll(DataBlockEntity.objects);
            objects.addAll(DataBlock.objects);
        }
        NonNullList<ItemStack> stackNonNullList = NonNullList.create();
        for (DeferredHolder<Item, ?> object : objects) {
            if (object.get() instanceof IItemTab) {
                IItemTab iItemTab = (IItemTab) object.get();
                iItemTab.fillItemCategory(event.getTab(), stackNonNullList);

            }
        }
        stackNonNullList.forEach(stack -> {
            if (stack != null)
                event.accept(stack);
        });
    }

    @SubscribeEvent
    public void registerData(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            QuestProgress.tick(player);
        }
        if (event.getEntity().level() != null) {
            if (mechanism_info.isEmpty()) {
                ListInformationUtils.init();
                List<MultiBlockEntity> tiles = TileBlockCreator.instance.getAllTiles();
                for (MultiBlockEntity tileBlock : tiles)

                    if (tileBlock.getDummyTe() instanceof IManufacturerBlock) {
                        if (!mechanism_info1.containsKey(tileBlock)) {
                            mechanism_info1.put(tileBlock, tileBlock.getDummyTe().getPickBlock(null, null).getDisplayName());
                        }
                    }

            }
        }
        CropInit.initBiomes(event.getEntity().level().registryAccess().lookupOrThrow(Registries.BIOME));
    }

    @SubscribeEvent
    public void loginPlayer(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        if (!GuideBookCore.uuidGuideMap.containsKey(event.getEntity().getUUID())) {
            GuideBookCore.instance.load(event.getEntity().getUUID(), event.getEntity());
            event.getEntity().addItem(new ItemStack(IUItem.book.getItem()));
            event.getEntity().addItem(new ItemStack(IUItem.veinsencor.getStack(0)));
        } else {
            GuideBookCore.instance.loadOrThrow(event.getEntity().getUUID());
            new PacketUpdateInformationAboutQuestsPlayer(GuideBookCore.uuidGuideMap.get(event.getEntity().getUUID()), event.getEntity());
        }
        new PacketUpdateVeinData((ServerPlayer) event.getEntity());
        new PacketUpdateRelocator(event.getEntity());

    }


    @SubscribeEvent
    public void datapackSync(OnDatapackSyncEvent event) {
        Set<RecipeType<?>> types = new HashSet<>();
        types.addAll(List.of(RecipeType.CRAFTING, RecipeType.SMELTING,
                Register.SYSTEM_RECIPE.get(), Register.STAR_RECIPE.get(), Register.PLANET_RECIPE.get(),
                Register.SATELLITE_RECIPE.get(), Register.ASTEROID_RECIPE.get(),
                Register.BODY_RECIPE.get(), Register.COLONY_RECIPE.get()));
        for (IBaseRecipe baseRecipe : Recipes.recipes.getAllBaseRecipe()) {
            types.add(baseRecipe.getType());
        }
        event.sendRecipes(types);

        if (event.getPlayer() == null) {
            var server = event.getPlayerList().getServer();
            reloadRecipe(server.getRecipeManager(), server.registryAccess());
        }
    }

    public void registerData(Level level) {

        ListInformationUtils.init();
        List<MultiBlockEntity> tiles = TileBlockCreator.instance.getAllTiles();
        if (!mechanism_info1.isEmpty())
            for (MultiBlockEntity tileBlock : tiles)

                if (tileBlock.getDummyTe() instanceof IManufacturerBlock) {
                    if (!mechanism_info1.containsKey(tileBlock)) {
                        mechanism_info1.put(tileBlock, tileBlock.getDummyTe().getPickBlock(null, null).getDisplayName());
                    }
                }

        CropInit.initBiomes(level.registryAccess().lookupOrThrow(Registries.BIOME));

    }

    public void reloadRecipe(RecipeManager recipeManager, RegistryAccess registryAccess) {
        reloadRecipe(recipeManager.recipeMap(), registryAccess);
    }

    public void reloadRecipe(RecipeMap recipes, RegistryAccess registryAccess) {
        Recipes.recipes.reset();
        new ScrapboxRecipeManager();
        for (IBaseRecipe baseRecipe : Recipes.recipes.getAllBaseRecipe()) {
            for (RecipeHolder<IndustrialRecipe> recipe : recipes.byType(baseRecipe.getType())) {

                if (recipe.value() instanceof IndustrialRecipe industrialRecipe) {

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

        updateRecipe(recipes, registryAccess);
        updateRecipeQuarry();
        BlockEntitySmelteryController.mapRecipes.clear();
        BlockEntitySmelteryController.mapRecipes1.clear();
        List<BaseFluidMachineRecipe> smelteryMix =
                Recipes.recipes.getRecipeFluid()
                        .getRecipeList("smeltery_mix");
        for (BaseFluidMachineRecipe baseMachineRecipe : smelteryMix) {
            BlockEntitySmelteryController.mapRecipes.put(baseMachineRecipe.input.getInputs(), baseMachineRecipe.getOutput_fluid().get(0));

        }
        List<BaseFluidMachineRecipe> smelterySeparate =
                Recipes.recipes.getRecipeFluid()
                        .getRecipeList("smeltery_separate");
        for (BaseFluidMachineRecipe baseMachineRecipe : smelterySeparate) {
            BlockEntitySmelteryController.mapRecipes1.put(baseMachineRecipe.input.getInputs().get(0), baseMachineRecipe.getOutput_fluid());

        }
        var context = RecipeStacks.context(registryAccess);
        for (RecipeHolder<SmeltingRecipe> recipeHolder : recipes.byType(RecipeType.SMELTING)) {
            SmeltingRecipe recipe = recipeHolder.value();
            List<ItemStack> inputs = RecipeStacks.choices(recipe.input(), context);
            if (inputs.isEmpty()) {
                continue;
            }

            ItemStack input = inputs.getFirst();
            ItemStack output = recipe.assemble(new SingleRecipeInput(input));
            if (output.isEmpty()) {
                continue;
            }

            CompoundTag metadata = new CompoundTag();
            metadata.putFloat("experience", recipe.experience());
            Recipes.recipes.addRecipe("furnace",
                    new BaseMachineRecipe(new Input(inputFactory.getInput(input)), new RecipeOutput(metadata, output)));
        }
        SpaceInit.reset();
        SpaceInit.jsonInit(recipes);
        SpaceInit.initFromSpaceNet();
        SpaceBootstrap.refreshCatalog();
    }

    public void updateRecipe(RecipeManager manager, RegistryAccess registryAccess) {
        updateRecipe(manager.recipeMap(), registryAccess);
    }

    private void updateRecipe(RecipeMap recipes, RegistryAccess registryAccess) {
        var context = RecipeStacks.context(registryAccess);
        Map<List<List<ItemStack>>, MatterRecipe> itemStackMap1 = new HashMap<>();
        long startTime = System.nanoTime();
        var listRecipes = recipes.byType(RecipeType.CRAFTING);
        List<MatterRecipe> matterRecipeList = new ArrayList<>();
        IUCore.LOGGER.debug("Checking recipes {} ", listRecipes.size());


        for (RecipeHolder<CraftingRecipe> rec : listRecipes) {
            CraftingRecipe r = rec.value();
            List<ItemStack> results = RecipeStacks.results(r, context);
            if (results.isEmpty()) {
                continue;
            }
            ItemStack output = results.getFirst();
            List<List<ItemStack>> itemStackList = new ArrayList<>();
            for (Ingredient ingredient : r.placementInfo().ingredients()) {
                List<ItemStack> choices = RecipeStacks.choices(ingredient, context);
                if (!choices.isEmpty()) {
                    itemStackList.add(choices);
                }
            }
            final CompoundTag nbt = ModUtils.nbtOrNull(output);

            if ((nbt != null && nbt.contains("RSControl"))) {
                continue;
            }
            if (Recipes.recipes.getRecipeOutput("converter", false, output) != null) {
                continue;
            }
            MatterRecipe matterRecipe = new MatterRecipe(output);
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
                        matterRecipe.addMatter(stack.getCount() * recipe.output.metadata.getDoubleOr("quantitysolid_0", 0.0D) / output.getCount());
                        matterRecipe.addSun(stack.getCount() * recipe.output.metadata.getDoubleOr("quantitysolid_1", 0.0D) / output.getCount());
                        matterRecipe.addAqua(stack.getCount() * recipe.output.metadata.getDoubleOr("quantitysolid_2", 0.0D) / output.getCount());
                        matterRecipe.addNether(stack.getCount() * recipe.output.metadata.getDoubleOr("quantitysolid_3", 0.0D) / output.getCount());
                        matterRecipe.addNight(stack.getCount() * recipe.output.metadata.getDoubleOr("quantitysolid_4", 0.0D) / output.getCount());
                        matterRecipe.addEarth(stack.getCount() * recipe.output.metadata.getDoubleOr("quantitysolid_5", 0.0D) / output.getCount());
                        matterRecipe.addEnd(stack.getCount() * recipe.output.metadata.getDoubleOr("quantitysolid_6", 0.0D) / output.getCount());
                        matterRecipe.addAer(stack.getCount() * recipe.output.metadata.getDoubleOr("quantitysolid_7", 0.0D) / output.getCount());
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

        IUCore.LOGGER.debug("Finished adding recipes for converter matter after {} ms.", (System.nanoTime() - startTime1) / 1000000L
        );
        matterRecipeList.clear();
        itemStackMap1.clear();
        IUItem.machineRecipe = Recipes.recipes.getRecipeStack("converter");
        IUItem.fluidMatterRecipe = Recipes.recipes.getRecipeStack("replicator");

    }

    private void updateRecipeQuarry() {

        List<List<QuarryItem>> list_for_quarry = List.of(list_quarry, get_ingot_quarry, get_crushed_quarry, get_polisher_quarry, get_separator_quarry, get_comb_crushed_quarry);
        list_for_quarry.forEach(List::clear);
        get_all_list.clear();
        List<String> list_recipes = List.of("quantum_quarry", "quantum_quarry_furnace", "quantum_quarry_macerator", "quantum_quarry_polisher", "quantum_quarry_separator", "quantum_quarry_comb_macerator");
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

    public void addRawMaterials(String tag, Item item) {
        String[] stringTags = new String[]{"c:raw_materials/" + tag};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(Identifier.parse(stringTag.toLowerCase()), k -> new ArrayList<>()).add(new ItemStack(item));

        }
    }

    public void addStorageBlocks(String tag, Item item) {
        String[] stringTags = new String[]{"c:storage_blocks/" + tag};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(Identifier.parse(stringTag.toLowerCase()), k -> new ArrayList<>()).add(new ItemStack(item));

        }
    }

    public void addCustomMinecraft(String tag, Item item) {
        String[] stringTags = new String[]{"minecraft:" + tag};
        for (String stringTag : stringTags) {
            ItemTagProvider.mapItems.computeIfAbsent(Identifier.parse(stringTag.toLowerCase()), k -> new ArrayList<>()).add(new ItemStack(item));

        }
    }


    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Pre event) {

        ++ItemQuantumSaber.ticker;
        ++ItemSpectralSaber.ticker;
        ++ItemNanoSaber.ticker;


    }

}
