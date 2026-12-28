package com.denfop.proxy;

import com.denfop.blockentity.mechanism.BlockEntityPalletGenerator;
import com.denfop.blockentity.mechanism.BlockEntityReactorSafetyDoom;
import com.denfop.blockentity.storage.BlockEntityEntityStorageCells;
import com.denfop.blocks.mechanism.BlockStorageSystemEntity;
import com.denfop.render.storage.StorageDriveRenderer;
import com.denfop.blockentity.base.BlockEntityAntiMagnet;
import com.denfop.blockentity.mechanism.BlockEntityPurifierSoil;
import com.denfop.blockentity.mechanism.generator.things.fluid.BlockEntityAirCollector;
import com.denfop.render.animation.AirSeparationRenderer;
import com.denfop.render.animation.SoilPurifierRenderer;
import com.denfop.render.animation.AntiMagnetRenderer;
import com.denfop.render.animation.RadioisotopeGeneratorRenderer;
import com.denfop.render.animation.ReactorSafetyDomeRenderer;
import com.denfop.blocks.FluidName;
import com.denfop.register.FluidHandler;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.minecraft.client.resources.model.sprite.Material;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import org.jspecify.annotations.Nullable;
import com.denfop.Constants;
import com.denfop.datagen.ModItemModelProvider;
import com.denfop.register.Register;
import com.denfop.items.armour.IndustrialArmorItem;
import com.denfop.items.armour.ItemAdvJetpack;
import com.denfop.items.armour.special.ItemSpecialArmor;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import com.denfop.IUCore;
import com.denfop.IUItem;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.api.pollution.client.PollutionEnvironmentBlockColors;
import com.denfop.api.pollution.client.PollutionScreenOverlay;
import com.denfop.api.space.SpaceNet;
import com.denfop.api.space.dimension.worldgen.SpaceWorldgenContent;
import com.denfop.api.space.dimension.worldgen.block.SpaceGeyserBlockEntityRenderer;
import com.denfop.api.space.dimension.worldgen.block.SpaceGeyserClientBlockExtensions;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.blockentity.base.*;
import com.denfop.blockentity.bee.BlockEntityApiary;
import com.denfop.blockentity.creative.BlockEntityCreativeSteamStorage;
import com.denfop.blockentity.hydroturbine.BlockEntityHydroTurbineController;
import com.denfop.blockentity.windturbine.BlockEntityWindTurbineController;
import com.denfop.blockentity.mechanism.*;
import com.denfop.blockentity.mechanism.blastfurnace.block.BlockEntityBlastFurnaceMain;
import com.denfop.blocks.TileBlockCreator;
import com.denfop.blocks.mechanism.BlockBlastFurnaceEntity;
import com.denfop.render.blastfurnace.BlastFurnaceRenderer;
import com.denfop.blockentity.mechanism.steam.BlockEntitySteamStorage;
import com.denfop.blockentity.mechanism.steamboiler.BlockEntitySteamTankBoiler;
import com.denfop.blockentity.mechanism.steamturbine.tank.BlockEntityBaseSteamTurbineTank;
import com.denfop.blockentity.mechanism.steamturbine.controller.BlockEntityBaseSteamTurbineController;
import com.denfop.blockentity.mechanism.water.BlockEntityBaseWaterGenerator;
import com.denfop.blockentity.mechanism.wind.BlockEntityWindGenerator;
import com.denfop.blockentity.mechanism.worlcollector.BlockEntityCrystallize;
import com.denfop.blockentity.panels.entity.BlockEntityMiniPanels;
import com.denfop.blockentity.panels.entity.BlockEntitySolarPanel;
import com.denfop.blockentity.transport.tiles.BlockEntityMultiCable;
import com.denfop.blocks.mechanism.BlockSteamTurbineEntity;
import com.denfop.blocks.mechanism.BlockApiaryEntity;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.blocks.mechanism.BlockCreativeBlocksEntity;
import com.denfop.blocks.mechanism.BlockMiniSmelteryEntity;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.effects.EffectsRegister;
import com.denfop.effects.SteamAshParticle;
import com.denfop.events.ElectricItemTooltipHandler;
import com.denfop.events.TickHandler;
import com.denfop.events.client.EventAutoQuests;
import com.denfop.events.client.GlobalRenderManager;
import com.denfop.items.energy.ItemNanoSaber;
import com.denfop.items.energy.ItemQuantumSaber;
import com.denfop.items.energy.ItemSpectralSaber;
import com.denfop.items.IProperties;
import com.denfop.items.storage.ClientItemGridTooltipComponent;
import com.denfop.items.storage.ItemGridTooltipComponent;
import com.denfop.items.upgradekit.ItemUpgradeMachinesKit;
import com.denfop.mixin.access.RenderChunkRegionAccessor;
import com.denfop.render.ItemPreviewModel;
import com.denfop.api.crop.CropRegistryData;
import com.denfop.render.bee.BeeJarItemModel;
import com.denfop.render.crop.CropStageModel;
import com.denfop.render.aerospace.AerospaceAssemblyRenderer;
import com.denfop.render.animation.ElementalAssemblerRenderer;
import com.denfop.render.rotor.RotorAssemblyRenderer;
import com.denfop.render.gascombiner.GasCombinerRenderer;
import com.denfop.render.animation.EnergyMatterRenderer;
import com.denfop.render.animation.PrimalMachineAnimation;
import com.denfop.render.TileEntityRenderGasChamber;
import com.denfop.render.advoilrefiner.TileEntityAdvOilRefinerRender;
import com.denfop.render.anvil.RenderItemAnvil;
import com.denfop.render.apiary.TileEntityRenderApiary;
import com.denfop.render.autocollector.TileEntityRenderAutoLatexCollector;
import com.denfop.render.base.DynamicFluidContainerModel;
import com.denfop.render.base.NuclearBombRenderer;
import com.denfop.render.base.RenderCoreProcess;
import com.denfop.render.base.SmallBeeRenderer;
import com.denfop.render.compressor.TileEntityRenderCompressor;
import com.denfop.render.dryer.TileEntityRenderDryer;
import com.denfop.render.fluidheater.TileEntityRenderFluidHeater;
import com.denfop.render.fluidintegrator.PrimalFluidIntegratorRenderer;
import com.denfop.render.imp_refiner.TileEntityImpOilRefinerRender;
import com.denfop.render.macerator.TileEntityRenderMacerator;
import com.denfop.render.mini_smeltery.RenderMiniSmeltery;
import com.denfop.render.oilquarry.QuarryOilRenderer;
import com.denfop.render.oilquarry.MachineryRenderer;
import com.denfop.render.oilrefiner.TileEntityOilRefinerRender;
import com.denfop.render.panel.TileEntityMiniPanelRender;
import com.denfop.render.panel.TileEntitySolarPanelRender;
import com.denfop.render.primal_laser_polisher.PrimalLaserPolisherRender;
import com.denfop.render.primal_silicon_crystal_handler.PrimalSiliconCrystalHandlerRender;
import com.denfop.render.pump.TileEntityRenderPump;
import com.denfop.render.rocketpad.RocketPadRender;
import com.denfop.render.rolling.RenderItemRolling;
import com.denfop.render.sintezator.TileEntitySintezatorRenderer;
import com.denfop.render.squeezer.TileEntityRenderSqueezer;
import com.denfop.render.steam.SteamTankBoilerRenderer;
import com.denfop.render.steam.SteamTurbineRotorRenderer;
import com.denfop.render.steam.TileEntityRenderCreativeSteamStorage;
import com.denfop.render.steam.TileEntityRenderSteamStorage;
import com.denfop.render.steam_turbine_tank.TileEntityRenderSteamTurbineTank;
import com.denfop.render.streak.EventSpectralSuitEffect;
import com.denfop.render.stronganvil.RenderItemStrongAnvil;
import com.denfop.render.tank.TileEntityTankRender;
import com.denfop.render.transport.TileEntityCableRenderer;
import com.denfop.render.water.WaterGeneratorRenderer;
import com.denfop.render.windgenerator.KineticGeneratorRenderer;
import com.denfop.render.windgenerator.MultiblockTurbineRenderer;
import com.denfop.screen.ScreenIndustrialUpgrade;
import com.denfop.utils.ListInformationUtils;
import com.denfop.utils.ModUtils;
import com.denfop.utils.KeyboardClient;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import com.denfop.client.IndustrialItemProperty;
import com.denfop.render.base.ItemOverrideModel;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.denfop.register.Register.containerBase;
import static com.denfop.register.Register.inventory_container;

public class ClientProxy extends CommonProxy {

    private static final IClientFluidTypeExtensions FLUID_FOG = new IClientFluidTypeExtensions() {
        @Override
        public void modifyFogRender(Camera camera, @Nullable FogEnvironment environment,
                                    float renderDistance, float partialTick, FogData fog) {
            fog.environmentalStart = 1.0F;
            fog.environmentalEnd = 6.0F;
        }
    };

    List<IProperties> propertiesList = new ArrayList<>();

    public ClientProxy() {
        IEventBus modEventBus = IUCore.context;
        modEventBus.addListener(this::registerBlockColor);
        modEventBus.addListener(this::registerParticleFactories);
        modEventBus.addListener(this::registerRenderers);
        modEventBus.addListener(this::onClientSetup);
        modEventBus.addListener(this::registerKeys);
        modEventBus.addListener(GatherDataEvent.Client.class, event -> event.createProvider(ModItemModelProvider::new));
        modEventBus.addListener(this::registerMenu);

        modEventBus.addListener(this::registerItemModels);
        modEventBus.addListener(this::registerModelLoaders);
        modEventBus.addListener(this::registerItemProperties);
        modEventBus.addListener(this::onRegisterGuiOverlays);
        modEventBus.addListener(this::registerClientExtensions);
        modEventBus.addListener(this::registerTooltipFactories);
        modEventBus.addListener(this::registerStandaloneModels);
        modEventBus.addListener(this::installBakedModels);
        modEventBus.addListener(this::onRegisterCustomEnvironmentEffectRenderer);
        modEventBus.addListener(this::onRegisterFluidModels);
        modEventBus.addListener(this::onRegisterPictureInPictureRenderers);
        modEventBus.addListener(this::onRegisterRenderPipelines);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) -> {
            com.denfop.datagen.loader.SpeciesDataLoader.disconnectClient();
            com.denfop.api.gassensor.GasSensorClientCache.clear();
            com.denfop.client.vein.VeinSurveyClientCache.clear();
        });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Post event) -> com.denfop.api.gassensor.GasSensorOverlayRenderer.render(event.getGuiGraphics()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderLevelStageEvent.AfterTranslucentBlocks event) -> com.denfop.api.gassensor.GasSensorOverlayRenderer.renderWorld(event));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderGuiEvent.Post event) -> com.denfop.client.vein.VeinSurveyCompassOverlayRenderer.render(event.getGuiGraphics()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.RenderLevelStageEvent.AfterTranslucentBlocks event) -> com.denfop.client.vein.VeinSurveyCompassOverlayRenderer.renderWorld(event));
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(new EventAutoQuests());

        new GlobalRenderManager();
    }

    private void registerStandaloneModels(ModelEvent.RegisterStandalone event) {
        CropStageModel.registerTemplates(event);
        GasCombinerRenderer.registerModels(event);
        ElementalAssemblerRenderer.registerModels(event);
        RotorAssemblyRenderer.registerModels(event);
        AerospaceAssemblyRenderer.registerModels(event);
        EnergyMatterRenderer.registerModels(event);
        PrimalMachineAnimation.registerModels(event);
        MachineryRenderer.registerModels(event);
    }

    private void installBakedModels(ModelEvent.ModifyBakingResult event) {
        CropStageModel.install(event);
        GasCombinerRenderer.installModels(event);
        ElementalAssemblerRenderer.installModels(event);
        RotorAssemblyRenderer.installModels(event);
        AerospaceAssemblyRenderer.installModels(event);
        EnergyMatterRenderer.installModels(event);
        PrimalMachineAnimation.installModels(event);
        MachineryRenderer.installModels(event);
    }

    private void onRegisterCustomEnvironmentEffectRenderer(net.neoforged.neoforge.client.event.RegisterCustomEnvironmentEffectRendererEvent event) {
        event.registerSkyboxRenderer(com.denfop.api.space.dimension.SpaceDimensionProfile.SKYBOX_RENDERER,
                new com.denfop.api.space.dimension.client.SpaceSkyRenderer());
    }

    private void onRegisterFluidModels(net.neoforged.neoforge.client.event.RegisterFluidModelsEvent event) {
        for (FluidName name : FluidName.values()) {
            FluidHandler handler = name.getHandler();
            if (handler == null) {
                continue;
            }
            Material still = new Material(name.getTextureLocation(false));
            Material flowing = new Material(name.getTextureLocation(true));
            event.register(new FluidModel.Unbaked(still, flowing, still, null, null), handler.source, handler.flowing);
        }
    }

    private void onRegisterPictureInPictureRenderers(net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent event) {
        com.denfop.api.multiblock.preview.MultiblockPreviewPictureInPicture.register(event);
        com.denfop.screen.ScannerPreviewPictureInPicture.register(event);
        com.denfop.screen.VeinScannerPictureInPicture.register(event);
        com.denfop.screen.cable.CablePreviewPictureInPicture.register(event);
    }

    private void onRegisterRenderPipelines(net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent event) {
        com.denfop.render.streak.EventSpectralSuitEffect.Registration.registerPipeline(event);
        com.denfop.api.multiblock.preview.BrightMultiblockGeometry.registerPipelines(event);
        com.denfop.api.space.dimension.client.SpaceSkyRenderer.registerPipelines(event);
        com.denfop.client.gui.GuiColorMesh.registerPipeline(event);
        com.denfop.client.space.TeleportPostProcessor.register(event);
        com.denfop.render.base.SpacePreviewGeometry.registerPipelines(event);
        com.denfop.render.base.WorldOverlayRenderTypes.registerPipelines(event);
        com.denfop.render.heat.MachineHeatRenderType.registerPipeline(event);
        com.denfop.render.streak.PlayerStreakPreviewRenderer.registerPipeline(event);
    }

    public void registerTooltipFactories(RegisterClientTooltipComponentFactoriesEvent event) {
        event.register(ItemGridTooltipComponent.class, ClientItemGridTooltipComponent::new);
    }

    public void registerClientExtensions(RegisterClientExtensionsEvent event) {
        for (FluidName name : FluidName.values()) {
            FluidHandler handler = name.getHandler();
            if (handler != null) {
                event.registerFluidType(FLUID_FOG, handler.getFluidType());
            }
        }
        Item[] armorItems = BuiltInRegistries.ITEM.stream()
                .filter(IndustrialArmorItem.class::isInstance)
                .toArray(Item[]::new);
        event.registerItem(new IClientItemExtensions() {
            @Override
            public Identifier getArmorTexture(
                    ItemStack stack, EquipmentClientInfo.LayerType type, EquipmentClientInfo.Layer layer, Identifier fallback
            ) {
                return ((IndustrialArmorItem) stack.getItem()).getArmorTexture(stack);
            }
        }, armorItems);
        event.registerBlock(new SpaceGeyserClientBlockExtensions(), SpaceWorldgenContent.SPACE_GEYSER.get());

    }

    public void onRegisterGuiOverlays(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Identifier.tryBuild(Constants.MOD_ID, "ability_hud"), new com.denfop.client.ability.AbilityHudOverlay());
        com.denfop.client.space.SpaceTeleportClientOverlays.register(event);
        event.registerBelowAll(Identifier.fromNamespaceAndPath(Constants.MOD_ID, "pollution_visual_overlay"), PollutionScreenOverlay.INSTANCE);
    }


    private Map<String, CropRegistryData.StageVisual> lastCropStages = Map.of();

    @Override
    public void refreshCropModels() {
        var stages = CropRegistryData.stageVisuals();
        if (lastCropStages != stages) {
            lastCropStages = stages;
            var client = Minecraft.getInstance();
            if (client.level != null) {
                client.levelRenderer.allChanged();
            }
        }
    }

    public void registerModelLoaders(ModelEvent.RegisterLoaders event) {
        event.register(DynamicFluidContainerModel.ID, DynamicFluidContainerModel::readDisplayBase);
    }

    public void registerItemModels(RegisterItemModelsEvent event) {
        event.register(ItemPreviewModel.ID, ItemPreviewModel.Unbaked.CODEC);
        event.register(BeeJarItemModel.ID, BeeJarItemModel.Unbaked.CODEC);
        event.register(DynamicFluidContainerModel.ID, DynamicFluidContainerModel.WithDisplay.CODEC);
        event.register(ItemOverrideModel.ID, ItemOverrideModel.CODEC);
    }

    public void registerItemProperties(RegisterRangeSelectItemModelPropertyEvent event) {
        event.register(IndustrialItemProperty.ID, IndustrialItemProperty.CODEC);
    }

    public void setLevelIfNull(BlockEntityBase blockEntityBase) {
        if (blockEntityBase.getLevel() == null)
            blockEntityBase.setLevel(Minecraft.getInstance().level);
    }

    public void registerParticleFactories(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(EffectsRegister.STEAM_ASH.get(), SteamAshParticle.Factory::new);

    }

    public void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer((BlockEntityType<BlockEntityAirCollector>) (BlockEntityType<?>)
                BlockBaseMachine3Entity.aircollector.getBlockType(), AirSeparationRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<BlockEntityPurifierSoil>) (BlockEntityType<?>)
                BlockBaseMachine3Entity.purifier_soil.getBlockType(), SoilPurifierRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<BlockEntityAntiMagnet>) (BlockEntityType<?>)
                BlockBaseMachine3Entity.antimagnet.getBlockType(), AntiMagnetRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<BlockEntityPalletGenerator>) (BlockEntityType<?>)
                BlockBaseMachine3Entity.pallet_generator.getBlockType(), RadioisotopeGeneratorRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<BlockEntityReactorSafetyDoom>) (BlockEntityType<?>)
                BlockBaseMachine3Entity.reactor_safety_doom.getBlockType(), ReactorSafetyDomeRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<BlockEntityEntityStorageCells>) (BlockEntityType<?>)
                BlockStorageSystemEntity.storage_cells.getBlockType(), StorageDriveRenderer::new);
        com.denfop.render.storage.StorageDisplayRenderer.register(event);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityMiniSmeltery>)
                IUItem.mini_smeltery.getBlock(BlockMiniSmelteryEntity.mini_smeltery).getValue().getBlockType(), RenderMiniSmeltery::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityRocketLaunchPad>)
                IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.rocket_launch_pad).getValue().getBlockType(), RocketPadRender::new);
        event.registerEntityRenderer(IUItem.entity_nuclear_bomb.get(), NuclearBombRenderer::new);
        event.registerEntityRenderer(IUItem.entity_bee.get(), SmallBeeRenderer::new);
        event.registerBlockEntityRenderer(
                SpaceWorldgenContent.SPACE_GEYSER_BE.get(),
                SpaceGeyserBlockEntityRenderer::new
        );

        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityAnvil>) IUItem.anvil.getBlock(0).getValue().getBlockType(), RenderItemAnvil::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityPrimalFluidHeater>) IUItem.primalFluidHeater.getBlock(0).getValue().getBlockType(), TileEntityRenderFluidHeater::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityPrimalGasChamber>) IUItem.gasChamber.getBlock(0).getValue().getBlockType(), TileEntityRenderGasChamber::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntitySqueezer>) IUItem.squeezer.getBlock(0).getValue().getBlockType(), TileEntityRenderSqueezer::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityPrimalLaserPolisher>) IUItem.primalPolisher.getBlock(0).getValue().getBlockType(), PrimalLaserPolisherRender::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityLiquedTank>) IUItem.tank.getBlock(0).getValue().getBlockType(), TileEntityTankRender::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityLiquedTank>) IUItem.tank.getBlock(1).getValue().getBlockType(), TileEntityTankRender::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityLiquedTank>) IUItem.tank.getBlock(2).getValue().getBlockType(), TileEntityTankRender::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityLiquedTank>) IUItem.tank.getBlock(3).getValue().getBlockType(), TileEntityTankRender::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityLiquedTank>) IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.oak_tank).getValue().getBlockType(), TileEntityTankRender::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityLiquedTank>) IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.steel_tank).getValue().getBlockType(), TileEntityTankRender::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityDryer>) IUItem.dryer.getBlock().getValue().getBlockType(), TileEntityRenderDryer::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityPrimalSiliconCrystalHandler>) IUItem.primalSiliconCrystal.getBlock().getValue().getBlockType(), PrimalSiliconCrystalHandlerRender::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityMolecularTransformer>) IUItem.blockmolecular.getBlock().getValue().getBlockType(), RenderCoreProcess::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityCompressor>) IUItem.blockCompressor.getBlock().getValue().getBlockType(), TileEntityRenderCompressor::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityQuarryVein>) IUItem.oilquarry.getBlock().getValue().getBlockType(), QuarryOilRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityDoubleMolecular>) IUItem.blockdoublemolecular.getBlock().getValue().getBlockType(), RenderCoreProcess::new);

        event.registerBlockEntityRenderer(
                (BlockEntityType<? extends BlockEntityBlastFurnaceMain>) IUItem.blastfurnace
                        .getBlock(BlockBlastFurnaceEntity.blast_furnace_main).getValue().getBlockType(),
                BlastFurnaceRenderer::new);

        for (MultiBlockEntity definition : TileBlockCreator.instance.getAllTiles()) {
            if (BlockEntityMultiCable.class.isAssignableFrom(definition.getTeClass())) {
                event.registerBlockEntityRenderer(
                        (BlockEntityType<? extends BlockEntityMultiCable>) definition.getBlockType(),
                        TileEntityCableRenderer::new);
            } else if (BlockEntitySolarPanel.class.isAssignableFrom(definition.getTeClass())) {
                event.registerBlockEntityRenderer(
                        (BlockEntityType<? extends BlockEntitySolarPanel>) definition.getBlockType(),
                        TileEntitySolarPanelRender::new);
            }
        }

        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityPrimalFluidIntegrator>) IUItem.fluidIntegrator.getBlock().getValue().getBlockType(), PrimalFluidIntegratorRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityOilRefiner>) IUItem.oilrefiner.getBlock().getValue().getBlockType(), TileEntityOilRefinerRender::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityAdvOilRefiner>) IUItem.oiladvrefiner.getBlock().getValue().getBlockType(), TileEntityAdvOilRefinerRender::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityImpOilRefiner>) IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.imp_refiner).getValue().getBlockType(), TileEntityImpOilRefinerRender::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityRollingMachine>) IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.rolling_machine).getValue().getBlockType(), RenderItemRolling::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityMacerator>) IUItem.blockMacerator.getBlock().getValue().getBlockType(), TileEntityRenderMacerator::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityPrimalPump>) IUItem.primal_pump.getBlock().getValue().getBlockType(), TileEntityRenderPump::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityStrongAnvil>) IUItem.strong_anvil.getBlock(0).getValue().getBlockType(), RenderItemStrongAnvil::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntitySintezator>) IUItem.blocksintezator.getBlock(0).getValue().getBlockType(), TileEntitySintezatorRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntitySteamTankBoiler>) IUItem.steam_boiler.getBlock(2).getValue().getBlockType(), SteamTankBoilerRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityMiniPanels>) IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.minipanel).getValue().getBlockType(), TileEntityMiniPanelRender::new);


        for (BlockSteamTurbineEntity controller : new BlockSteamTurbineEntity[]{
                BlockSteamTurbineEntity.steam_turbine_controller, BlockSteamTurbineEntity.steam_turbine_adv_controller,
                BlockSteamTurbineEntity.steam_turbine_imp_controller, BlockSteamTurbineEntity.steam_turbine_per_controller}) {
            event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityBaseSteamTurbineController>)
                    IUItem.steam_turbine.getBlock(controller).getValue().getBlockType(), SteamTurbineRotorRenderer::new);
        }
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityBaseSteamTurbineTank>) IUItem.steam_turbine.getBlock(13).getValue().getBlockType(), TileEntityRenderSteamTurbineTank::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityBaseSteamTurbineTank>) IUItem.steam_turbine.getBlock(14).getValue().getBlockType(), TileEntityRenderSteamTurbineTank::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityBaseSteamTurbineTank>) IUItem.steam_turbine.getBlock(15).getValue().getBlockType(), TileEntityRenderSteamTurbineTank::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityBaseSteamTurbineTank>) IUItem.steam_turbine.getBlock(16).getValue().getBlockType(), TileEntityRenderSteamTurbineTank::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntitySteamStorage>) IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.steam_storage).getValue().getBlockType(), TileEntityRenderSteamStorage::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityCrystallize>) IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.crystallize).getValue().getBlockType(), RenderCoreProcess::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityQuantumMolecular>) IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.quantum_transformer).getValue().getBlockType(), RenderCoreProcess::new);

        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityWindTurbineController>)
                IUItem.windTurbine.getBlock(0).getValue().getBlockType(), MultiblockTurbineRenderer::wind);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityHydroTurbineController>)
                IUItem.hydroTurbine.getBlock(0).getValue().getBlockType(), MultiblockTurbineRenderer::hydro);

        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityWindGenerator>) IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.simple_wind_generator).getValue().getBlockType(), KineticGeneratorRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityWindGenerator>) IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.adv_wind_generator).getValue().getBlockType(), KineticGeneratorRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityWindGenerator>) IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.imp_wind_generator).getValue().getBlockType(), KineticGeneratorRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityWindGenerator>) IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.per_wind_generator).getValue().getBlockType(), KineticGeneratorRenderer::new);

        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityBaseWaterGenerator>) IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.simple_water_generator).getValue().getBlockType(), WaterGeneratorRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityBaseWaterGenerator>) IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.adv_water_generator).getValue().getBlockType(), WaterGeneratorRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityBaseWaterGenerator>) IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.imp_water_generator).getValue().getBlockType(), WaterGeneratorRenderer::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityBaseWaterGenerator>) IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.per_water_generator).getValue().getBlockType(), WaterGeneratorRenderer::new);

        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityCreativeSteamStorage>) IUItem.creativeBlock.getBlock(BlockCreativeBlocksEntity.creative_steam_storage).getValue().getBlockType(), TileEntityRenderCreativeSteamStorage::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityLiquedTank>) IUItem.creativeBlock.getBlock(BlockCreativeBlocksEntity.creative_tank_storage).getValue().getBlockType(), TileEntityTankRender::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityAutoLatexCollector>) IUItem.basemachine2.getBlock(BlockBaseMachine3Entity.auto_latex_collector).getValue().getBlockType(), TileEntityRenderAutoLatexCollector::new);
        event.registerBlockEntityRenderer((BlockEntityType<? extends BlockEntityApiary>) IUItem.apiary.getBlock(BlockApiaryEntity.apiary).getValue().getBlockType(), TileEntityRenderApiary::new);
        GasCombinerRenderer.registerRenderers(event);
        ElementalAssemblerRenderer.registerRenderers(event);
        RotorAssemblyRenderer.registerRenderers(event);
        AerospaceAssemblyRenderer.registerRenderers(event);
        EnergyMatterRenderer.registerRenderers(event);
        PrimalMachineAnimation.registerRenderers(event);
        MachineryRenderer.registerRenderers(event);
    }

    @SubscribeEvent
    public void onServerTick(ClientTickEvent.Pre event) {

        ++ItemUpgradeMachinesKit.tick;
        if (ItemUpgradeMachinesKit.tick % 40 == 0) {
            for (int i = 0; i < ItemUpgradeMachinesKit.inform.length; i++) {
                final List<ItemStack> list1 = IUItem.map_upgrades.get(i);
                if (list1 != null)
                    ItemUpgradeMachinesKit.inform[i] = ++ItemUpgradeMachinesKit.inform[i] % list1.size();
            }
        }
        ++ListInformationUtils.tick;
        if (ListInformationUtils.tick % 40 == 0) {
            if (ListInformationUtils.mechanism_info.size() > 0)
                ListInformationUtils.index = (ListInformationUtils.index + 1) % ListInformationUtils.mechanism_info.size();
            if (ListInformationUtils.mechanism_info1.size() > 0)
                ListInformationUtils.index1 = (ListInformationUtils.index1 + 1) % ListInformationUtils.mechanism_info1
                        .values()
                        .size();
            if (ListInformationUtils.mechanism_info2.size() > 0)
                ListInformationUtils.index2 = (ListInformationUtils.index2 + 1) % ListInformationUtils.mechanism_info2.size();

        }


    }

    @SubscribeEvent
    public void onServerTickPost(ClientTickEvent.Post event) {
        MachineryRenderer.tickClient();
        com.denfop.sound.MachineLoopSound.tickClient();
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.isPaused() && minecraft.player != null && minecraft.level != null) {
            if (minecraft.level.getGameTime() % 20 == 0) {
                playHeldSaberSounds(minecraft.player);
            }
            for (ItemStack stack : ModUtils.getArmorItems(minecraft.player)) {
                if (stack.getItem() instanceof ItemSpecialArmor armor) {
                    armor.onArmorTick(stack, minecraft.level, minecraft.player);
                } else if (stack.getItem() instanceof ItemAdvJetpack jetpack) {
                    jetpack.onArmorTick(stack, minecraft.level, minecraft.player);
                }
            }
        }
        if (SpaceNet.instance.isReloaded())
            SpaceNet.instance.resetReload();
    }

    @SubscribeEvent
    public void synchronizeKeysBeforeUse(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.isUseItem() && minecraft.level != null) {
            IUCore.keyboard.sendKeyUpdate(minecraft.level);
        }
    }

    private static void playHeldSaberSounds(Player player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            switch (stack.getItem()) {
                case ItemNanoSaber saber -> saber.playIdleInventorySound(player, stack);
                case ItemQuantumSaber saber -> saber.playIdleInventorySound(player, stack);
                case ItemSpectralSaber saber -> saber.playIdleInventorySound(player, stack);
                default -> {}
            }
        }
    }

    public void registerBlockColor(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(List.of(new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return 0xFF0A6008;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter world, BlockPos pos) {
                Level level = world instanceof RenderSectionRegion
                        ? ((RenderChunkRegionAccessor) world).getLevel()
                        : world instanceof Level loaded ? loaded : null;
                if (level == null) {
                    return color(state);
                }
                Holder<Biome> biome = level.getBiome(pos);
                if (biome.is(Tags.Biomes.IS_SWAMP)) {
                    return 0xFF697A5D;
                }
                return biome.is(BiomeTags.IS_JUNGLE) ? 0xFF0C5220 : color(state);
            }
        }), IUItem.leaves.getBlock().get());
        PollutionEnvironmentBlockColors.register(event);
    }

    public void registerMenu(RegisterMenuScreensEvent event) {
        MenuScreens.ScreenConstructor<
                ContainerMenuBase<? extends CustomWorldContainer>,
                ScreenIndustrialUpgrade<ContainerMenuBase<? extends CustomWorldContainer>>
                > safeFactory = ClientProxy::createSafeScreen;

        event.register(containerBase.get(), safeFactory);
        event.register(inventory_container.get(), safeFactory);
    }
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static ScreenIndustrialUpgrade<ContainerMenuBase<? extends CustomWorldContainer>> createSafeScreen(
            ContainerMenuBase<? extends CustomWorldContainer> menu,
            net.minecraft.world.entity.player.Inventory inventory,
            Component title
    ) {
        if (menu == null || menu.base == null) {
            closeBrokenMenuClient();
            return null;
        }

        if (!(menu.base.getGui(inventory.player, menu) instanceof ScreenIndustrialUpgrade<?> screen)) {
            closeBrokenMenuClient();
            return null;
        }

        return (ScreenIndustrialUpgrade<ContainerMenuBase<? extends CustomWorldContainer>>) screen;
    }

    private static void closeBrokenMenuClient() {
        Minecraft minecraft = Minecraft.getInstance();

        minecraft.execute(() -> {
            if (minecraft.player != null) {
                minecraft.player.closeContainer();
            }

            minecraft.setScreen(null);
        });
    }
    public Level getWorld(ResourceKey<Level> dim) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server != null && dim != null ? server.getLevel(dim) : (Minecraft.getInstance() == null ? null : Minecraft.getInstance().level);
    }

    public void registerKeys(RegisterKeyMappingsEvent event) {
        com.denfop.client.vein.VeinMaskDebugClientEvents.registerKeyMapping(event);
        com.denfop.client.intro.IntroClientEvents.registerKeys(event);
        ((KeyboardClient) IUCore.keyboard).register(event);
    }

    @Override
    public void preInit() {
        super.preInit();

        NeoForge.EVENT_BUS.register(new EventSpectralSuitEffect());
        new TickHandler();
    }

    @Override
    public void initializeStackContent() {
        super.initializeStackContent();
        EnumMultiMachine.write();
    }


    public void messagePlayer(Player player, String message) {
        if (player != null) {
            player.sendSystemMessage(Component.translatable(message));
        }
    }

    public void onClientSetup(FMLClientSetupEvent event) {
        new ElectricItemTooltipHandler();
    }

    public List<IProperties> getPropertiesList() {
        return propertiesList;
    }

    public void addProperties(IProperties properties) {
        if (!propertiesList.contains(properties))
            propertiesList.add(properties);
    }

    public Player getPlayerInstance() {
        Minecraft mc = Minecraft.getInstance();
        return mc == null ? null : mc.player;
    }
    @SubscribeEvent
    public void onRecipesReceived(RecipesReceivedEvent event) {
        Minecraft mc = Minecraft.getInstance();
        var level = mc.level;
        if (level != null && mc.getSingleplayerServer() == null
                && event.getRecipeTypes().contains(Register.BODY_RECIPE.get())) {
            IUCore.instance.reloadRecipe(event.getRecipeMap(), level.registryAccess());
        }
    }

    @Override
    public void resetArmorWalkDistance(Player player) {
        if (player instanceof net.minecraft.client.player.AbstractClientPlayer clientPlayer) {
            var state = clientPlayer.avatarState();
            state.addWalkDistance(-state.getInterpolatedWalkDistance(1F));
        }
    }

    @Override
    public void acceptMachineHud(net.minecraft.nbt.CompoundTag snapshot) {
        com.denfop.client.machinehud.MachineHud.accept(snapshot);
    }

    @Override
    public void updateMachineHeat(BlockEntityBase tile, float heat) {
        com.denfop.render.heat.MachineHeatOverlay.tick(tile, heat);
    }
    @Override
    public void startRocketFlight(Level level, net.minecraft.core.BlockPos pos, int tier, long start, long id) {
        com.denfop.render.rocketpad.RocketLaunchHigh.start(level, pos, tier, start, id);
    }
}
