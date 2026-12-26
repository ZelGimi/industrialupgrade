package com.denfop.integration.jei;

import com.denfop.screen.ScreenMain;
import com.denfop.screen.ScreenAutoCraftMonitor;
import com.denfop.screen.ScreenPatternMonitor;
import com.denfop.screen.ScreenFluidMonitor;
import com.denfop.screen.ScreenMonitor;
import com.denfop.screen.ScreenCraftMonitor;
import java.util.function.Predicate;
import mezz.jei.api.gui.handlers.IGuiProperties;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.Screen;
import mezz.jei.api.recipe.RecipeType;

import com.denfop.api.widget.JeiProcessBridge;

import com.denfop.Constants;
import com.denfop.IUCore;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.multiblock.MultiBlockStructure;
import com.denfop.api.multiblock.MultiBlockSystem;
import com.denfop.blocks.BlockAnvilEntity;
import com.denfop.blocks.BlockStrongAnvilEntity;
import com.denfop.blocks.TileBlockCreator;
import com.denfop.blocks.mechanism.*;
import com.denfop.integration.jei.advalloysmelter.AdvAlloySmelterCategory;
import com.denfop.integration.jei.advalloysmelter.AdvAlloySmelterHandler;
import com.denfop.integration.jei.advrefiner.AdvRefinerCategory;
import com.denfop.integration.jei.advrefiner.AdvRefinerHandler;
import com.denfop.integration.jei.aircollector.AirColCategory;
import com.denfop.integration.jei.aircollector.AirColHandler;
import com.denfop.integration.jei.alkalineearthquarry.AlkalineEarthQuarryCategory;
import com.denfop.integration.jei.alkalineearthquarry.AlkalineEarthQuarryHandler;
import com.denfop.integration.jei.alloysmelter.AlloySmelterCategory;
import com.denfop.integration.jei.alloysmelter.AlloySmelterHandler;
import com.denfop.integration.jei.analyzer.AnalyzerCategory;
import com.denfop.integration.jei.analyzer.AnalyzerHandler;
import com.denfop.integration.jei.antiupgradeblock.AntiUpgradeBlockCategory;
import com.denfop.integration.jei.antiupgradeblock.AntiUpgradeBlockHandler;
import com.denfop.integration.jei.anvil.AnvilCategory;
import com.denfop.integration.jei.anvil.AnvilHandler;
import com.denfop.integration.jei.apiary.ApiaryCategory;
import com.denfop.integration.jei.apiary.ApiaryHandler;
import com.denfop.integration.jei.battery_factory.BatteryCategory;
import com.denfop.integration.jei.battery_factory.BatteryHandler;
import com.denfop.integration.jei.bee.BeeCategory;
import com.denfop.integration.jei.bee.BeeHandler;
import com.denfop.integration.jei.bee_centrifuge.CentrifugeCategory;
import com.denfop.integration.jei.bee_centrifuge.CentrifugeHandler;
import com.denfop.integration.jei.bf.BlastFCategory;
import com.denfop.integration.jei.bf.BlastFHandler;
import com.denfop.integration.jei.biomass.BiomassCategory;
import com.denfop.integration.jei.biomass.BiomassHandler;
import com.denfop.integration.jei.brewing.BrewingCategory;
import com.denfop.integration.jei.brewing.BrewingHandler;
import com.denfop.integration.jei.charged_redstone.ChargedRedstoneCategory;
import com.denfop.integration.jei.charged_redstone.ChargedRedstoneHandler;
import com.denfop.integration.jei.chemicalplant.ChemicalPlantCategory;
import com.denfop.integration.jei.chemicalplant.ChemicalPlantHandler;
import com.denfop.integration.jei.cokeoven.CokeOvenCategory;
import com.denfop.integration.jei.cokeoven.CokeOvenHandler;
import com.denfop.integration.jei.colonial_resource.SpaceColonyCategory;
import com.denfop.integration.jei.colonial_resource.SpaceColonyHandler;
import com.denfop.integration.jei.combmac.CombMacCategory;
import com.denfop.integration.jei.combmac.CombMacHandler;
import com.denfop.integration.jei.compressor.CompressorCategory;
import com.denfop.integration.jei.compressor.CompressorHandler;
import com.denfop.integration.jei.crops.CropCategory;
import com.denfop.integration.jei.crops.CropCrossoverCategory;
import com.denfop.integration.jei.crops.CropCrossoverHandler;
import com.denfop.integration.jei.crops.CropHandler;
import com.denfop.integration.jei.crystal_charge.CrystalChargerCategory;
import com.denfop.integration.jei.crystal_charge.CrystalChargerHandler;
import com.denfop.integration.jei.cutting.CuttingCategory;
import com.denfop.integration.jei.cutting.CuttingHandler;
import com.denfop.integration.jei.cyclotron.CyclotronCategory;
import com.denfop.integration.jei.cyclotron.CyclotronHandler;
import com.denfop.integration.jei.deposits.DepositsCategory;
import com.denfop.integration.jei.deposits.DepositsHandler;
import com.denfop.integration.jei.deposits_molot.DepositsMolotCategory;
import com.denfop.integration.jei.deposits_molot.DepositsMolotHandler;
import com.denfop.integration.jei.distiller.DistillerCategory;
import com.denfop.integration.jei.distiller.DistillerHandler;
import com.denfop.integration.jei.doublemolecular.DoubleMolecularTransformerCategory;
import com.denfop.integration.jei.doublemolecular.DoubleMolecularTransformerHandler;
import com.denfop.integration.jei.dryer.DryerCategory;
import com.denfop.integration.jei.dryer.DryerHandler;
import com.denfop.integration.jei.earthquarry.EarthQuarryCategory;
import com.denfop.integration.jei.earthquarry.EarthQuarryHandler;
import com.denfop.integration.jei.electrolyzer.ElectrolyzerCategory;
import com.denfop.integration.jei.electrolyzer.ElectrolyzerHandler;
import com.denfop.integration.jei.electronics.ElectronicsCategory;
import com.denfop.integration.jei.electronics.ElectronicsHandler;
import com.denfop.integration.jei.enchanter.EnchantCategory;
import com.denfop.integration.jei.enchanter.EnchantHandler;
import com.denfop.integration.jei.enrichment.EnrichCategory;
import com.denfop.integration.jei.enrichment.EnrichHandler;
import com.denfop.integration.jei.environment.EnvironmentalTransformationCategory;
import com.denfop.integration.jei.environment.EnvironmentalTransformationHandler;
import com.denfop.integration.jei.extractor.ExtractorCategory;
import com.denfop.integration.jei.extractor.ExtractorHandler;
import com.denfop.integration.jei.extruder.ExtruderCategory;
import com.denfop.integration.jei.extruder.ExtruderHandler;
import com.denfop.integration.jei.farmer.FarmerCategory;
import com.denfop.integration.jei.farmer.FarmerHandler;
import com.denfop.integration.jei.fluidadapter.FluidAdapterCategory;
import com.denfop.integration.jei.fluidadapter.FluidAdapterHandler;
import com.denfop.integration.jei.fluidheater.HeaterFluidsCategory;
import com.denfop.integration.jei.fluidheater.HeaterFluidsHandler;
import com.denfop.integration.jei.fluidintegrator.FluidIntegratorCategory;
import com.denfop.integration.jei.fluidintegrator.FluidIntegratorHandler;
import com.denfop.integration.jei.fluidmixer.FluidMixerCategory;
import com.denfop.integration.jei.fluidmixer.FluidMixerHandler;
import com.denfop.integration.jei.fluidseparator.FluidSeparatorCategory;
import com.denfop.integration.jei.fluidseparator.FluidSeparatorHandler;
import com.denfop.integration.jei.fluidsolidmixer.FluidSolidMixerCategory;
import com.denfop.integration.jei.fluidsolidmixer.FluidSolidMixerHandler;
import com.denfop.integration.jei.fquarry.FQuarryCategory;
import com.denfop.integration.jei.fquarry.FQuarryHandler;
import com.denfop.integration.jei.gas_chamber.GasChamberCategory;
import com.denfop.integration.jei.gas_chamber.GasChamberHandler;
import com.denfop.integration.jei.gas_turbine.GasTurbineCategory;
import com.denfop.integration.jei.gas_turbine.GasTurbineHandler;
import com.denfop.integration.jei.gas_well.GasWellCategory;
import com.denfop.integration.jei.gas_well.GasWellHandler;
import com.denfop.integration.jei.gascombiner.GasCombinerCategory;
import com.denfop.integration.jei.gascombiner.GasCombinerHandler;
import com.denfop.integration.jei.gasgenerator.GasGeneratorCategory;
import com.denfop.integration.jei.gasgenerator.GasGeneratorHandler;
import com.denfop.integration.jei.gassensor.GasSensorCategory;
import com.denfop.integration.jei.gassensor.GasSensorHandler;
import com.denfop.integration.jei.gaswell.GasPumpCategory;
import com.denfop.integration.jei.gaswell.GasPumpHandler;
import com.denfop.integration.jei.gearing.GearingCategory;
import com.denfop.integration.jei.gearing.GearingHandler;
import com.denfop.integration.jei.genaddstone.GenAddStoneCategory;
import com.denfop.integration.jei.genaddstone.GenAddStoneHandler;
import com.denfop.integration.jei.genbio.GenBioCategory;
import com.denfop.integration.jei.genbio.GenBioHandler;
import com.denfop.integration.jei.gendiesel.GenDieselCategory;
import com.denfop.integration.jei.gendiesel.GenDieselHandler;
import com.denfop.integration.jei.generator.GeneratorCategory;
import com.denfop.integration.jei.generator.GeneratorHandler;
import com.denfop.integration.jei.genetic_polymizer.GeneticPolymizerCategory;
import com.denfop.integration.jei.genetic_polymizer.GeneticPolymizerHandler;
import com.denfop.integration.jei.genetic_replicator.GeneticReplicatorCategory;
import com.denfop.integration.jei.genetic_replicator.GeneticReplicatorHandler;
import com.denfop.integration.jei.genetic_transposer.GeneticTransposerCategory;
import com.denfop.integration.jei.genetic_transposer.GeneticTransposerHandler;
import com.denfop.integration.jei.geneticstabilizer.GeneticStabilizerCategory;
import com.denfop.integration.jei.geneticstabilizer.GeneticStabilizerHandler;
import com.denfop.integration.jei.genhelium.GenHeliumCategory;
import com.denfop.integration.jei.genhelium.GenHeliumHandler;
import com.denfop.integration.jei.genhydrogen.GenHydCategory;
import com.denfop.integration.jei.genhydrogen.GenHydHandler;
import com.denfop.integration.jei.genlava.GenLavaCategory;
import com.denfop.integration.jei.genlava.GenLavaHandler;
import com.denfop.integration.jei.genmatter.GenMatterCategory;
import com.denfop.integration.jei.genmatter.GenMatterHandler;
import com.denfop.integration.jei.genneutronium.GenNeuCategory;
import com.denfop.integration.jei.genneutronium.GenNeuHandler;
import com.denfop.integration.jei.genobs.GenObsCategory;
import com.denfop.integration.jei.genobs.GenObsHandler;
import com.denfop.integration.jei.genpetrol.GenPetrolCategory;
import com.denfop.integration.jei.genpetrol.GenPetrolHandler;
import com.denfop.integration.jei.genrad1.GenRad1Category;
import com.denfop.integration.jei.genrad1.GenRad1Handler;
import com.denfop.integration.jei.genradiation.GenRadCategory;
import com.denfop.integration.jei.genradiation.GenRadHandler;
import com.denfop.integration.jei.genred.GenRedCategory;
import com.denfop.integration.jei.genred.GenRedHandler;
import com.denfop.integration.jei.gense.GenSECategory;
import com.denfop.integration.jei.gense.GenSEHandler;
import com.denfop.integration.jei.genstar.GenStarCategory;
import com.denfop.integration.jei.genstar.GenStarHandler;
import com.denfop.integration.jei.genstone.GenStoneCategory;
import com.denfop.integration.jei.genstone.GenStoneHandler;
import com.denfop.integration.jei.geothermal.GeoThermalCategory;
import com.denfop.integration.jei.geothermal.GeoThermalHandler;
import com.denfop.integration.jei.graphite_handler.GraphiteCategory;
import com.denfop.integration.jei.graphite_handler.GraphiteHandler;
import com.denfop.integration.jei.handlerho.HandlerHOCategory;
import com.denfop.integration.jei.handlerho.HandlerHOHandler;
import com.denfop.integration.jei.heavyanvil.HeavyAnvilCategory;
import com.denfop.integration.jei.heavyanvil.HeavyAnvilHandler;
import com.denfop.integration.jei.impalloysmelter.ImpAlloySmelterCategory;
import com.denfop.integration.jei.impalloysmelter.ImpAlloySmelterHandler;
import com.denfop.integration.jei.imprefiner.ImpRefinerCategory;
import com.denfop.integration.jei.imprefiner.ImpRefinerHandler;
import com.denfop.integration.jei.incubator.IncubatorCategory;
import com.denfop.integration.jei.incubator.IncubatorHandler;
import com.denfop.integration.jei.industrialorepurifier.IndustrialOrePurifierCategory;
import com.denfop.integration.jei.industrialorepurifier.IndustrialOrePurifierHandler;
import com.denfop.integration.jei.inoculator.InoculatorCategory;
import com.denfop.integration.jei.inoculator.InoculatorHandler;
import com.denfop.integration.jei.insulator.InsulatorCategory;
import com.denfop.integration.jei.insulator.InsulatorHandler;
import com.denfop.integration.jei.itemdivider.ItemDividerCategory;
import com.denfop.integration.jei.itemdivider.ItemDividerHandler;
import com.denfop.integration.jei.itemdividerfluid.ItemDividerFluidCategory;
import com.denfop.integration.jei.itemdividerfluid.ItemDividerFluidHandler;
import com.denfop.integration.jei.laser.LaserCategory;
import com.denfop.integration.jei.laser.LaserHandler;
import com.denfop.integration.jei.macerator.MaceratorCategory;
import com.denfop.integration.jei.macerator.MaceratorHandler;
import com.denfop.integration.jei.mattery_factory.MatteryCategory;
import com.denfop.integration.jei.mattery_factory.MatteryHandler;
import com.denfop.integration.jei.microchip.MicrochipCategory;
import com.denfop.integration.jei.microchip.MicrochipHandler;
import com.denfop.integration.jei.mini_smeltery.MiniSmelteryCategory;
import com.denfop.integration.jei.mini_smeltery.MiniSmelteryHandler;
import com.denfop.integration.jei.modularator.ModulatorCategory;
import com.denfop.integration.jei.modularator.ModulatorCategory1;
import com.denfop.integration.jei.modularator.ModulatorHandler;
import com.denfop.integration.jei.molecular.MolecularTransformerCategory;
import com.denfop.integration.jei.molecular.MolecularTransformerHandler;
import com.denfop.integration.jei.moon_spotter.MoonSpooterCategory;
import com.denfop.integration.jei.moon_spotter.MoonSpooterHandler;
import com.denfop.integration.jei.multiblock.MultiBlockCategory;
import com.denfop.integration.jei.multiblock.MultiBlockHandler;
import com.denfop.integration.jei.mutatron.MutatronCategory;
import com.denfop.integration.jei.mutatron.MutatronHandler;
import com.denfop.integration.jei.neutronseparator.NeutronSeparatorCategory;
import com.denfop.integration.jei.neutronseparator.NeutronSeparatorHandler;
import com.denfop.integration.jei.oilpump.OilPumpCategory;
import com.denfop.integration.jei.oilpump.OilPumpHandler;
import com.denfop.integration.jei.oilpurifier.OilPurifierCategory;
import com.denfop.integration.jei.oilpurifier.OilPurifierHandler;
import com.denfop.integration.jei.orewashing.OreWashingCategory;
import com.denfop.integration.jei.orewashing.OreWashingHandler;
import com.denfop.integration.jei.painting.PaintingCategory;
import com.denfop.integration.jei.painting.PaintingHandler;
import com.denfop.integration.jei.pellets.PelletsCategory;
import com.denfop.integration.jei.pellets.PelletsHandler;
import com.denfop.integration.jei.peralloysmelter.PerAlloySmelterCategory;
import com.denfop.integration.jei.peralloysmelter.PerAlloySmelterHandler;
import com.denfop.integration.jei.plasticcratorplate.PlasticCreatorPlateCategory;
import com.denfop.integration.jei.plasticcratorplate.PlasticCreatorPlateHandler;
import com.denfop.integration.jei.plasticcreator.PlasticCreatorCategory;
import com.denfop.integration.jei.plasticcreator.PlasticCreatorHandler;
import com.denfop.integration.jei.polymerizer.PolymerizerCategory;
import com.denfop.integration.jei.polymerizer.PolymerizerHandler;
import com.denfop.integration.jei.positronconverter.PositronConverterCategory;
import com.denfop.integration.jei.positronconverter.PositronConverterHandler;
import com.denfop.integration.jei.primal_laser.PrimalLaserCategory;
import com.denfop.integration.jei.primal_laser.PrimalLaserHandler;
import com.denfop.integration.jei.primalfluidintergrator.PrimalFluidIntegratorCategory;
import com.denfop.integration.jei.primalfluidintergrator.PrimalFluidIntegratorHandler;
import com.denfop.integration.jei.primalrolling.PrimalRollingCategory;
import com.denfop.integration.jei.primalrolling.PrimalRollingHandler;
import com.denfop.integration.jei.privatizer.PrivatizerCategory;
import com.denfop.integration.jei.privatizer.PrivatizerHandler;
import com.denfop.integration.jei.probeassembler.ProbeAssemblerCategory;
import com.denfop.integration.jei.probeassembler.ProbeAssemblerHandler;
import com.denfop.integration.jei.programming_table.ProgrammingTableCategory;
import com.denfop.integration.jei.programming_table.ProgrammingTableHandler;
import com.denfop.integration.jei.quantumminer.QuantumMinerCategory;
import com.denfop.integration.jei.quantumminer.QuantumMinerHandler;
import com.denfop.integration.jei.quantummolecular.QuantumMolecularCategory;
import com.denfop.integration.jei.quantummolecular.QuantumMolecularHandler;
import com.denfop.integration.jei.quarry.QuarryCategory;
import com.denfop.integration.jei.quarry.QuarryHandler;
import com.denfop.integration.jei.quarry_comb.CMQuarryCategory;
import com.denfop.integration.jei.quarry_comb.СMQuarryHandler;
import com.denfop.integration.jei.quarry_mac.MQuarryCategory;
import com.denfop.integration.jei.quarry_mac.MQuarryHandler;
import com.denfop.integration.jei.radioactiveorehandler.RadioactiveOreHandlerCategory;
import com.denfop.integration.jei.radioactiveorehandler.RadioactiveOreHandlerHandler;
import com.denfop.integration.jei.recycler.RecyclerCategory;
import com.denfop.integration.jei.recycler.RecyclerHandler;
import com.denfop.integration.jei.refiner.RefinerCategory;
import com.denfop.integration.jei.refiner.RefinerHandler;
import com.denfop.integration.jei.refractory_furnace.RefractoryFurnaceCategory;
import com.denfop.integration.jei.refractory_furnace.RefractoryFurnaceHandler;
import com.denfop.integration.jei.refrigeratorfluids.RefrigeratorFluidsCategory;
import com.denfop.integration.jei.refrigeratorfluids.RefrigeratorFluidsHandler;
import com.denfop.integration.jei.replicator.ReplicatorCategory;
import com.denfop.integration.jei.replicator.ReplicatorHandler;
import com.denfop.integration.jei.reversetransriptor.ReverseTransriptorCategory;
import com.denfop.integration.jei.reversetransriptor.ReverseTransriptorHandler;
import com.denfop.integration.jei.rna_collector.RNACollectorCategory;
import com.denfop.integration.jei.rna_collector.RNACollectorHandler;
import com.denfop.integration.jei.rocketassembler.RocketAssemblerCategory;
import com.denfop.integration.jei.rocketassembler.RocketAssemblerHandler;
import com.denfop.integration.jei.rods_factory.RodFactoryCategory;
import com.denfop.integration.jei.rods_factory.RodFactoryHandler;
import com.denfop.integration.jei.rolling.RollingCategory;
import com.denfop.integration.jei.rolling.RollingHandler;
import com.denfop.integration.jei.rotorrods.RotorsRodCategory;
import com.denfop.integration.jei.rotorrods.RotorsRodHandler;
import com.denfop.integration.jei.rotors.RotorsCategory;
import com.denfop.integration.jei.rotors.RotorsHandler;
import com.denfop.integration.jei.rotorsupgrade.RotorUpgradeCategory;
import com.denfop.integration.jei.rotorsupgrade.RotorUpgradeHandler;
import com.denfop.integration.jei.roverassembler.RoverAssemblerCategory;
import com.denfop.integration.jei.roverassembler.RoverAssemblerHandler;
import com.denfop.integration.jei.satelliteassembler.SatelliteAssemblerCategory;
import com.denfop.integration.jei.satelliteassembler.SatelliteAssemblerHandler;
import com.denfop.integration.jei.sawmill.SawmillCategory;
import com.denfop.integration.jei.sawmill.SawmillHandler;
import com.denfop.integration.jei.scrap.ScrapCategory;
import com.denfop.integration.jei.scrap.ScrapHandler;
import com.denfop.integration.jei.sharpener.SharpenerCategory;
import com.denfop.integration.jei.sharpener.SharpenerHandler;
import com.denfop.integration.jei.siliconhandler.SiliconCategory;
import com.denfop.integration.jei.siliconhandler.SiliconHandler;
import com.denfop.integration.jei.singlefluidadapter.SingleFluidAdapterCategory;
import com.denfop.integration.jei.singlefluidadapter.SingleFluidAdapterHandler;
import com.denfop.integration.jei.smeltery_controller.SmelteryControllerCategory;
import com.denfop.integration.jei.smeltery_controller.SmelteryControllerHandler;
import com.denfop.integration.jei.smelterycasting.SmelteryCastingCategory;
import com.denfop.integration.jei.smelterycasting.SmelteryCastingHandler;
import com.denfop.integration.jei.smelteryfurnace.SmelteryFurnaceCategory;
import com.denfop.integration.jei.smelteryfurnace.SmelteryFurnaceHandler;
import com.denfop.integration.jei.socket_factory.SocketCategory;
import com.denfop.integration.jei.socket_factory.SocketHandler;
import com.denfop.integration.jei.solidelectrolyzer.SolidElectrolyzerCategory;
import com.denfop.integration.jei.solidelectrolyzer.SolidElectrolyzerHandler;
import com.denfop.integration.jei.solidfluidintegrator.SolidFluidIntegratorCategory;
import com.denfop.integration.jei.solidfluidintegrator.SolidFluidIntegratorHandler;
import com.denfop.integration.jei.convertermatter.ConverterCategory;
import com.denfop.integration.jei.convertermatter.ConverterHandler;
import com.denfop.integration.jei.solidmatters.MatterCategory;
import com.denfop.integration.jei.solidmatters.MatterHandler;
import com.denfop.integration.jei.solidmixer.SolidMixerCategory;
import com.denfop.integration.jei.solidmixer.SolidMixerHandler;
import com.denfop.integration.jei.spacebody.SpaceBodyCategory;
import com.denfop.integration.jei.spacebody.SpaceBodyHandler;
import com.denfop.integration.jei.squeezer.SqueezerCategory;
import com.denfop.integration.jei.squeezer.SqueezerHandler;
import com.denfop.integration.jei.stamp.StampCategory;
import com.denfop.integration.jei.stamp.StampHandler;
import com.denfop.integration.jei.sunnarium.SunnariumCategory;
import com.denfop.integration.jei.sunnarium.SunnariumHandler;
import com.denfop.integration.jei.sunnariumpanel.SannariumPanelCategory;
import com.denfop.integration.jei.sunnariumpanel.SannariumPanelHandler;
import com.denfop.integration.jei.synthesis.SynthesisCategory;
import com.denfop.integration.jei.synthesis.SynthesisHandler;
import com.denfop.integration.jei.triplesolidmixer.TripleSolidMixerCategory;
import com.denfop.integration.jei.triplesolidmixer.TripleSolidMixerHandler;
import com.denfop.integration.jei.tuner.TunerCategory;
import com.denfop.integration.jei.tuner.TunerHandler;
import com.denfop.integration.jei.upgradeblock.UpgradeBlockCategory;
import com.denfop.integration.jei.upgradeblock.UpgradeBlockHandler;
import com.denfop.integration.jei.upgrademachine.UpgradeMachineCategory;
import com.denfop.integration.jei.upgrademachine.UpgradeMachineHandler;
import com.denfop.integration.jei.upgraderover.UpgradeRoverCategory;
import com.denfop.integration.jei.upgraderover.UpgradeRoverHandler;
import com.denfop.integration.jei.vein.VeinCategory;
import com.denfop.integration.jei.vein.VeinHandler;
import com.denfop.integration.jei.watergenerator.GenWaterCategory;
import com.denfop.integration.jei.watergenerator.GenWaterHandler;
import com.denfop.integration.jei.waterrotorrods.WaterRotorsCategory;
import com.denfop.integration.jei.waterrotorrods.WaterRotorsHandler;
import com.denfop.integration.jei.waterrotorsupgrade.WaterRotorUpgradeCategory;
import com.denfop.integration.jei.waterrotorsupgrade.WaterRotorUpgradeHandler;
import com.denfop.integration.jei.welding.WeldingCategory;
import com.denfop.integration.jei.welding.WeldingHandler;
import com.denfop.integration.jei.wire_insulator.WireInsulatorCategory;
import com.denfop.integration.jei.wire_insulator.WireInsulatorHandler;
import com.denfop.integration.jei.worldcollector.aer.AerCategory;
import com.denfop.integration.jei.worldcollector.aer.AerHandler;
import com.denfop.integration.jei.worldcollector.aqua.AquaCategory;
import com.denfop.integration.jei.worldcollector.aqua.AquaHandler;
import com.denfop.integration.jei.worldcollector.crystallize.CrystallizeCategory;
import com.denfop.integration.jei.worldcollector.crystallize.CrystallizeHandler;
import com.denfop.integration.jei.worldcollector.earth.EarthCategory;
import com.denfop.integration.jei.worldcollector.earth.EarthHandler;
import com.denfop.integration.jei.worldcollector.end.EndCategory;
import com.denfop.integration.jei.worldcollector.end.EndHandler;
import com.denfop.integration.jei.worldcollector.nether.NetherCategory;
import com.denfop.integration.jei.worldcollector.nether.NetherHandler;
import com.denfop.recipes.ItemStackHelper;
import com.mojang.blaze3d.platform.InputConstants;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.IFocusFactory;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.registration.*;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@JeiPlugin
public class JEICompat implements IModPlugin {
    private static final ResourceLocation UID = ResourceLocation.tryBuild(Constants.MOD_ID, "jei");
    public static List<JeiInform> informList = new ArrayList<>();
    public static JeiInform macerator = new JeiInform("macerator", MaceratorCategory.class, MaceratorHandler.class);
    public static JeiInform adv_alloy = new JeiInform("adv_alloy", AdvAlloySmelterCategory.class, AdvAlloySmelterHandler
            .class);
    public static JeiInform adv_refiner = new JeiInform("adv_refiner", AdvRefinerCategory.class, AdvRefinerHandler.class);
    public static JeiInform air_collector = new JeiInform("air_collector", AirColCategory.class, AirColHandler.class);
    public static JeiInform alkailine = new JeiInform("alkailine", AlkalineEarthQuarryCategory.class, AlkalineEarthQuarryHandler
            .class);
    public static JeiInform alloy = new JeiInform("alloy", AlloySmelterCategory.class, AlloySmelterHandler.class);
    public static JeiInform analyzer = new JeiInform("analyzer", AnalyzerCategory.class, AnalyzerHandler.class);
    public static JeiInform anti_upgrade = new JeiInform("anti_upgrade", AntiUpgradeBlockCategory.class, AntiUpgradeBlockHandler
            .class);
    public static JeiInform anvil = new JeiInform("anvil", AnvilCategory.class, AnvilHandler.class);
    public static JeiInform apiary = new JeiInform("apiary", ApiaryCategory.class, ApiaryHandler.class);
    public static JeiInform battery = new JeiInform("battery", BatteryCategory.class, BatteryHandler.class);
    public static JeiInform bee = new JeiInform("bee", BeeCategory.class, BeeHandler.class);
    public static JeiInform bee_centrifuge = new JeiInform("bee_centrifuge", CentrifugeCategory.class, CentrifugeHandler
            .class);
    public static JeiInform blastFurnace = new JeiInform("blast_furnace", BlastFCategory.class, BlastFHandler.class);
    public static JeiInform biomass = new JeiInform("biomass", BiomassCategory.class, BiomassHandler.class);
    public static JeiInform brewing = new JeiInform("brewing", BrewingCategory.class, BrewingHandler.class);
    public static JeiInform centrifuge = new JeiInform("centrifuge", com.denfop.integration.jei.centrifuge.CentrifugeCategory
            .class, com.denfop.integration.jei.centrifuge.CentrifugeHandler.class);
    public static JeiInform charged_redstone = new JeiInform("charged_redstone", ChargedRedstoneCategory.class,
            ChargedRedstoneHandler.class);
    public static JeiInform chemical_plant = new JeiInform("chemical_plant", ChemicalPlantCategory.class, ChemicalPlantHandler
            .class);
    public static JeiInform coke_oven = new JeiInform("coke_oven", CokeOvenCategory.class, CokeOvenHandler.class);
    public static JeiInform space_colony = new JeiInform("space_colony", SpaceColonyCategory.class, SpaceColonyHandler.class);
    public static JeiInform comb_mac = new JeiInform("comb_mac", CombMacCategory.class, CombMacHandler.class);
    public static JeiInform compressor = new JeiInform("compressor", CompressorCategory.class, CompressorHandler.class);
    public static JeiInform cross_crop = new JeiInform("cross_crop", CropCrossoverCategory.class, CropCrossoverHandler.class);
    public static JeiInform crop = new JeiInform("crop", CropCategory.class, CropHandler.class);
    public static JeiInform crystal_charge = new JeiInform("crystal_charge", CrystalChargerCategory.class,
            CrystalChargerHandler.class);
    public static JeiInform cutting = new JeiInform("cutting", CuttingCategory.class, CuttingHandler.class);
    public static JeiInform cyclotron = new JeiInform("cyclotron", CyclotronCategory.class, CyclotronHandler.class);
    public static JeiInform deposits = new JeiInform("deposits", DepositsCategory.class, DepositsHandler.class);
    public static JeiInform deposits_molot = new JeiInform("deposits_molot", DepositsMolotCategory.class, DepositsMolotHandler
            .class);
    public static JeiInform distiller = new JeiInform("distiller", DistillerCategory.class, DistillerHandler.class);
    public static JeiInform double_molecular = new JeiInform("double_molecular", DoubleMolecularTransformerCategory.class,
            DoubleMolecularTransformerHandler.class);
    public static JeiInform dryer = new JeiInform("dryer", DryerCategory.class, DryerHandler.class);
    public static JeiInform earth_quarry = new JeiInform("earth_quarry", EarthQuarryCategory.class, EarthQuarryHandler.class);
    public static JeiInform electrolyzer = new JeiInform("electrolyzer", ElectrolyzerCategory.class, ElectrolyzerHandler
            .class);
    public static JeiInform electronics = new JeiInform("electronics", ElectronicsCategory.class, ElectronicsHandler.class);
    public static JeiInform enchant = new JeiInform("enchant", EnchantCategory.class, EnchantHandler.class);
    public static JeiInform enrich = new JeiInform("enrich", EnrichCategory.class, EnrichHandler.class);
    public static JeiInform extruder = new JeiInform("extruder", ExtruderCategory.class, ExtruderHandler.class);
    public static JeiInform extractor = new JeiInform("extractor", ExtractorCategory.class, ExtractorHandler.class);
    public static JeiInform farmer = new JeiInform("farmer", FarmerCategory.class, FarmerHandler.class);
    public static JeiInform fluid_adapter = new JeiInform("fluid_adapter", FluidAdapterCategory.class, FluidAdapterHandler
            .class);
    public static JeiInform fluid_heater = new JeiInform("fluid_heater", HeaterFluidsCategory.class, HeaterFluidsHandler
            .class);
    public static JeiInform fluid_integrator = new JeiInform("fluid_integrator", FluidIntegratorCategory.class,
            FluidIntegratorHandler.class);
    public static JeiInform fluid_mixer = new JeiInform("fluid_mixer", FluidMixerCategory.class, FluidMixerHandler.class);
    public static JeiInform fluid_separator = new JeiInform("fluid_separator", FluidSeparatorCategory.class,
            FluidSeparatorHandler.class);
    public static JeiInform fluid_solid_mixed = new JeiInform("fluid_solid_mixed", FluidSolidMixerCategory.class,
            FluidSolidMixerHandler.class);
    public static JeiInform fquarry = new JeiInform("fquarry", FQuarryCategory.class, FQuarryHandler.class);
    public static JeiInform gas_chamber = new JeiInform("gas_chamber", GasChamberCategory.class, GasChamberHandler.class);
    public static JeiInform gas_turbine = new JeiInform("gas_turbine", GasTurbineCategory.class, GasTurbineHandler.class);
    public static JeiInform gas_well = new JeiInform("gas_well", GasWellCategory.class, GasWellHandler.class);
    public static JeiInform gas_combiner = new JeiInform("gas_combiner", GasCombinerCategory.class, GasCombinerHandler.class);
    public static JeiInform gas_gen = new JeiInform("gas_gen", GasGeneratorCategory.class, GasGeneratorHandler.class);
    public static JeiInform gas_sensor = new JeiInform("gas_sensor", GasSensorCategory.class, GasSensorHandler.class);
    public static JeiInform gas_pump = new JeiInform("gas_pump", GasPumpCategory.class, GasPumpHandler.class);
    public static JeiInform gearing = new JeiInform("gearing", GearingCategory.class, GearingHandler.class);
    public static JeiInform gen_addstone = new JeiInform("gen_addstone", GenAddStoneCategory.class, GenAddStoneHandler.class);
    public static JeiInform gen_bio = new JeiInform("gen_bio", GenBioCategory.class, GenBioHandler.class);
    public static JeiInform gen_diesel = new JeiInform("gen_diesel", GenDieselCategory.class, GenDieselHandler.class);
    public static JeiInform generator = new JeiInform("generator", GeneratorCategory.class, GeneratorHandler.class);
    public static JeiInform genetic_polymizer = new JeiInform("genetic_polymizer", GeneticPolymizerCategory.class,
            GeneticPolymizerHandler.class);
    public static JeiInform genetic_replicator = new JeiInform("genetic_replicator", GeneticReplicatorCategory.class,
            GeneticReplicatorHandler.class);
    public static JeiInform genetic_transposer = new JeiInform("genetic_transposer", GeneticTransposerCategory.class,
            GeneticTransposerHandler.class);
    public static JeiInform genetic_stabilizer = new JeiInform("genetic_stabilizer", GeneticStabilizerCategory.class,
            GeneticStabilizerHandler.class);
    public static JeiInform gen_helium = new JeiInform("gen_helium", GenHeliumCategory.class, GenHeliumHandler.class);
    public static JeiInform gen_hyd = new JeiInform("gen_hyd", GenHydCategory.class, GenHydHandler.class);
    public static JeiInform gen_lava = new JeiInform("gen_lava", GenLavaCategory.class, GenLavaHandler.class);
    public static JeiInform gen_matter = new JeiInform("gen_matter", GenMatterCategory.class, GenMatterHandler.class);
    public static JeiInform gen_neu = new JeiInform("gen_neu", GenNeuCategory.class, GenNeuHandler.class);
    public static JeiInform gen_obs = new JeiInform("gen_obs", GenObsCategory.class, GenObsHandler.class);
    public static JeiInform gen_petrol = new JeiInform("gen_petrol", GenPetrolCategory.class, GenPetrolHandler.class);
    public static JeiInform gen_rad1 = new JeiInform("gen_rad1", GenRad1Category.class, GenRad1Handler.class);
    public static JeiInform gen_rad = new JeiInform("gen_rad", GenRadCategory.class, GenRadHandler.class);
    public static JeiInform gen_red = new JeiInform("gen_red", GenRedCategory.class, GenRedHandler.class);
    public static JeiInform gen_se = new JeiInform("gen_se", GenSECategory.class, GenSEHandler.class);
    public static JeiInform gen_star = new JeiInform("gen_star", GenStarCategory.class, GenStarHandler.class);
    public static JeiInform gen_stone = new JeiInform("gen_stone", GenStoneCategory.class, GenStoneHandler.class);
    public static JeiInform geothermal = new JeiInform("geothermal", GeoThermalCategory.class, GeoThermalHandler.class);
    public static JeiInform graphite = new JeiInform("graphite", GraphiteCategory.class, GraphiteHandler.class);
    public static JeiInform handlerHO = new JeiInform("handlerho", HandlerHOCategory.class, HandlerHOHandler.class);
    public static JeiInform strong_anvil = new JeiInform("strong_anvil", HeavyAnvilCategory.class, HeavyAnvilHandler.class);
    public static JeiInform imp_alloy_smelter = new JeiInform("imp_alloy_smelter", ImpAlloySmelterCategory.class,
            ImpAlloySmelterHandler.class);
    public static JeiInform imp_refiner = new JeiInform("imp_refiner", ImpRefinerCategory.class, ImpRefinerHandler.class);
    public static JeiInform incubator = new JeiInform("incubator", IncubatorCategory.class, IncubatorHandler.class);
    public static JeiInform industrial_ore_purifier = new JeiInform("industrial_ore_purifier", IndustrialOrePurifierCategory
            .class, IndustrialOrePurifierHandler.class);
    public static JeiInform inoculator = new JeiInform("inoculator", InoculatorCategory.class, InoculatorHandler.class);
    public static JeiInform insulator = new JeiInform("insulator", InsulatorCategory.class, InsulatorHandler.class);
    public static JeiInform item_divider = new JeiInform("item_divider", ItemDividerCategory.class, ItemDividerHandler.class);
    public static JeiInform item_divider_fluid = new JeiInform("item_divider_fluid", ItemDividerFluidCategory.class,
            ItemDividerFluidHandler.class);
    public static JeiInform laser = new JeiInform("laser", LaserCategory.class, LaserHandler.class);
    public static JeiInform matter = new JeiInform("matter", MatteryCategory.class, MatteryHandler.class);
    public static JeiInform microchip = new JeiInform("microchip", MicrochipCategory.class, MicrochipHandler.class);
    public static JeiInform mini_smeltery = new JeiInform("mini_smeltery", MiniSmelteryCategory.class, MiniSmelteryHandler
            .class);
    public static JeiInform modulator = new JeiInform("modulator", ModulatorCategory.class, ModulatorHandler.class);
    public static JeiInform modulator1 = new JeiInform("modulator1", ModulatorCategory1.class, ModulatorHandler.class);
    public static JeiInform molecular = new JeiInform("molecular", MolecularTransformerCategory.class, MolecularTransformerHandler
            .class);
    public static JeiInform moon_spooter = new JeiInform("moon_spooter", MoonSpooterCategory.class, MoonSpooterHandler.class);
    public static JeiInform multiblock = new JeiInform("multiblock", MultiBlockCategory.class, MultiBlockHandler.class);
    public static JeiInform mutatron = new JeiInform("mutatron", MutatronCategory.class, MutatronHandler.class);
    public static JeiInform neutron_separator = new JeiInform("neutron_separator", NeutronSeparatorCategory.class,
            NeutronSeparatorHandler.class);
    public static JeiInform oil_pump = new JeiInform("oil_pump", OilPumpCategory.class, OilPumpHandler.class);
    public static JeiInform oil_purifier = new JeiInform("oil_purifier", OilPurifierCategory.class, OilPurifierHandler.class);
    public static JeiInform ore_washing = new JeiInform("ore_washing", OreWashingCategory.class, OreWashingHandler.class);
    public static JeiInform painting = new JeiInform("painting", PaintingCategory.class, PaintingHandler.class);
    public static JeiInform pelletes = new JeiInform("pelletes", PelletsCategory.class, PelletsHandler.class);
    public static JeiInform per_alloy = new JeiInform("per_alloy", PerAlloySmelterCategory.class, PerAlloySmelterHandler
            .class);
    public static JeiInform plastic_creator_plate = new JeiInform("plastic_creator_plate", PlasticCreatorPlateCategory.class,
            PlasticCreatorPlateHandler.class);
    public static JeiInform plastic_creator = new JeiInform("plastic_creator", PlasticCreatorCategory.class,
            PlasticCreatorHandler.class);
    public static JeiInform polymizer = new JeiInform("polymizer", PolymerizerCategory.class, PolymerizerHandler.class);
    public static JeiInform positrons = new JeiInform("positrons", PositronConverterCategory.class, PositronConverterHandler
            .class);
    public static JeiInform primal_laser = new JeiInform("primal_laser", PrimalLaserCategory.class, PrimalLaserHandler.class);
    public static JeiInform primal_fluid_integrator = new JeiInform("primal_fluid_integrator", PrimalFluidIntegratorCategory
            .class, PrimalFluidIntegratorHandler.class);
    public static JeiInform primal_rolling = new JeiInform("primal_rolling", PrimalRollingCategory.class, PrimalRollingHandler
            .class);
    public static JeiInform privatizer = new JeiInform("privatizer", PrivatizerCategory.class, PrivatizerHandler.class);
    public static JeiInform probe_assembler = new JeiInform("probe_assembler", ProbeAssemblerCategory.class,
            ProbeAssemblerHandler.class);
    public static JeiInform programming = new JeiInform("programming", ProgrammingTableCategory.class, ProgrammingTableHandler
            .class);
    public static JeiInform quantum_molecular = new JeiInform("quantum_molecular", QuantumMolecularCategory.class,
            QuantumMolecularHandler.class);
    public static JeiInform quantum_miner = new JeiInform("quantum_miner", QuantumMinerCategory.class, QuantumMinerHandler
            .class);
    public static JeiInform quarry = new JeiInform("quarry", QuarryCategory.class, QuarryHandler.class);
    public static JeiInform quarry_comb = new JeiInform("quarry_comb", CMQuarryCategory.class, СMQuarryHandler.class);
    public static JeiInform quarry_macerator = new JeiInform("quarry_macerator", MQuarryCategory.class, MQuarryHandler.class);
    public static JeiInform radiation_ore_handler = new JeiInform("radiation_ore_handler", RadioactiveOreHandlerCategory
            .class, RadioactiveOreHandlerHandler.class);
    public static JeiInform recycler = new JeiInform("recycler", RecyclerCategory.class, RecyclerHandler.class);
    public static JeiInform refiner = new JeiInform("refiner", RefinerCategory.class, RefinerHandler.class);
    public static JeiInform refractory_furnace = new JeiInform("refractory_furnace", RefractoryFurnaceCategory.class,
            RefractoryFurnaceHandler.class);
    public static JeiInform refractory_furnace_primal = new JeiInform("refractory_furnace_primal", com.denfop.integration
            .jei.refractoryfurnace.RefractoryFurnaceCategory.class, com.denfop.integration.jei.refractoryfurnace.RefractoryFurnaceHandler
            .class);
    public static JeiInform refrigerator = new JeiInform("refrigerator", RefrigeratorFluidsCategory.class,
            RefrigeratorFluidsHandler.class);
    public static JeiInform replicator = new JeiInform("replicator", ReplicatorCategory.class, ReplicatorHandler.class);
    public static JeiInform reverse_transriptor = new JeiInform("reverse_transriptor", ReverseTransriptorCategory.class,
            ReverseTransriptorHandler.class);
    public static JeiInform rna_collector = new JeiInform("rna_collector", RNACollectorCategory.class, RNACollectorHandler
            .class);
    public static JeiInform rocket = new JeiInform("rocket", RocketAssemblerCategory.class, RocketAssemblerHandler.class);
    public static JeiInform rod_factory = new JeiInform("rod_factory", RodFactoryCategory.class, RodFactoryHandler.class);
    public static JeiInform rolling = new JeiInform("rolling", RollingCategory.class, RollingHandler.class);
    public static JeiInform rotors = new JeiInform("rotors", RotorsRodCategory.class, RotorsRodHandler.class);
    public static JeiInform rotors1 = new JeiInform("rotors1", RotorsCategory.class, RotorsHandler.class);
    public static JeiInform rotors_upgrade = new JeiInform("rotors_upgrade", RotorUpgradeCategory.class, RotorUpgradeHandler
            .class);
    public static JeiInform rovers = new JeiInform("rovers", RoverAssemblerCategory.class, RoverAssemblerHandler.class);
    public static JeiInform satellite_assembler = new JeiInform("satellite_assembler", SatelliteAssemblerCategory.class,
            SatelliteAssemblerHandler.class);
    public static JeiInform sawmill = new JeiInform("sawmill", SawmillCategory.class, SawmillHandler.class);
    public static JeiInform scrap = new JeiInform("scrap", ScrapCategory.class, ScrapHandler.class);
    public static JeiInform sharpener = new JeiInform("sharpener", SharpenerCategory.class, SharpenerHandler.class);
    public static JeiInform silicon = new JeiInform("silicon", SiliconCategory.class, SiliconHandler.class);
    public static JeiInform single_fluid_adapter = new JeiInform("single_fluid_adapter", SingleFluidAdapterCategory.class,
            SingleFluidAdapterHandler.class);
    public static JeiInform smeltery_controller = new JeiInform("smeltery_controller", SmelteryControllerCategory.class,
            SmelteryControllerHandler.class);
    public static JeiInform smeltery_casting = new JeiInform("smeltery_casting", SmelteryCastingCategory.class,
            SmelteryCastingHandler.class);
    public static JeiInform smeltery_furnace = new JeiInform("smeltery_furnace", SmelteryFurnaceCategory.class,
            SmelteryFurnaceHandler.class);
    public static JeiInform socket = new JeiInform("socket", SocketCategory.class, SocketHandler.class);
    public static JeiInform solid_electrolyzer = new JeiInform("solid_electrolyzer", SolidElectrolyzerCategory.class,
            SolidElectrolyzerHandler.class);

    public static JeiInform solid_fluid_integrator = new JeiInform("solid_fluid_integrator", SolidFluidIntegratorCategory
            .class, SolidFluidIntegratorHandler.class);
    public static JeiInform converter = new JeiInform("converter", ConverterCategory.class, ConverterHandler.class);
    public static JeiInform solid_matter = new JeiInform("solid_matter", MatterCategory.class, MatterHandler.class);
    public static JeiInform solid_mixer = new JeiInform("solid_mixer", SolidMixerCategory.class, SolidMixerHandler.class);
    public static JeiInform space_body = new JeiInform("space_body", SpaceBodyCategory.class, SpaceBodyHandler.class);
    public static JeiInform squeezer = new JeiInform("squeezer", SqueezerCategory.class, SqueezerHandler.class);
    public static JeiInform stamp = new JeiInform("stamp", StampCategory.class, StampHandler.class);
    public static JeiInform sunnarium = new JeiInform("sunnarium", SunnariumCategory.class, SunnariumHandler.class);
    public static JeiInform sunnarium_panel = new JeiInform("sunnarium_panel", SannariumPanelCategory.class,
            SannariumPanelHandler.class);
    public static JeiInform synthesis = new JeiInform("synthesis", SynthesisCategory.class, SynthesisHandler.class);
    public static JeiInform triple_solid_mixer = new JeiInform("triple_solid_mixer", TripleSolidMixerCategory.class,
            TripleSolidMixerHandler.class);
    public static JeiInform tuner = new JeiInform("tuner", TunerCategory.class, TunerHandler.class);
    public static JeiInform upgrade_block = new JeiInform("upgrade_block", UpgradeBlockCategory.class, UpgradeBlockHandler
            .class);
    public static JeiInform upgrade_machine = new JeiInform("upgrade_machine", UpgradeMachineCategory.class,
            UpgradeMachineHandler.class);
    public static JeiInform upgrade_rover = new JeiInform("upgrade_rover", UpgradeRoverCategory.class, UpgradeRoverHandler
            .class);
    public static JeiInform vein = new JeiInform("vein", VeinCategory.class, VeinHandler.class);
    public static JeiInform water_generator = new JeiInform("water_generator", GenWaterCategory.class, GenWaterHandler.class);
    public static JeiInform water_rotors = new JeiInform("water_rotors", WaterRotorsCategory.class, WaterRotorsHandler.class);
    public static JeiInform water_rotors_upgrade = new JeiInform("water_rotors_upgrade", WaterRotorUpgradeCategory.class,
            WaterRotorUpgradeHandler.class);
    public static JeiInform welding = new JeiInform("welding", WeldingCategory.class, WeldingHandler.class);
    public static JeiInform wire_insulator = new JeiInform("wire_insulator", WireInsulatorCategory.class, WireInsulatorHandler
            .class);
    public static JeiInform world_collector_aer = new JeiInform("world_collector_aer", AerCategory.class, AerHandler.class);
    public static JeiInform world_collector_aqua = new JeiInform("world_collector_aqua", AquaCategory.class,
            AquaHandler.class);
    public static JeiInform world_collector_crystalyzer = new JeiInform("world_collector_crystalyzer", CrystallizeCategory
            .class, CrystallizeHandler.class);
    public static JeiInform world_collector_earth = new JeiInform("world_collector_earth", EarthCategory.class,
            EarthHandler.class);
    public static JeiInform world_collector_end = new JeiInform("world_collector_end", EndCategory.class, EndHandler.class);
    public static JeiInform world_collector_nether = new JeiInform("world_collector_nether", NetherCategory.class,
            NetherHandler.class);
    public static JeiInform scrapbox = new JeiInform("scrapbox", ScrapboxRecipeCategory.class, ScrapboxRecipeHandler.class);
    public static JeiInform environmental_transformations = new JeiInform("environmental_transformations",
            EnvironmentalTransformationCategory.class, EnvironmentalTransformationHandler.class);

    public static IGuiHelper guiHelper;
    private static IJeiRuntime jeiRuntime;

    private static final Map<net.minecraft.world.item.Item, java.util.LinkedHashSet<RecipeType<?>>> processCategories
            = new java.util.HashMap<>();
    private static final Map<String, RecipeType<?>> processCategoryIds = new java.util.HashMap<>();

    private static void registerProcessCatalyst(IRecipeCatalystRegistration registry, ItemStack stack,
            RecipeType<?>... types) {
        registry.addRecipeCatalyst(stack, types);
        if (stack.isEmpty())
            return;
        var categories = processCategories.computeIfAbsent(stack.getItem(), item -> new java.util.LinkedHashSet<>());
        for (RecipeType<?> type : types) {
            categories.add(type);
            processCategoryIds.put(type.getUid().toString(), type);
        }
    }

    private static final Map<String, java.util.LinkedHashSet<RecipeType<?>>> processRecipeNames = new java.util.HashMap<>();

    private static void registerProcessRecipeName(String recipeName, String... categoryNames) {
        for (String category : categoryNames) {
            RecipeType<?> type = processCategoryIds.get(Constants.MOD_ID + ":" + category);
            if (type != null)
                processRecipeNames.computeIfAbsent(recipeName, key -> new java.util.LinkedHashSet<>()).add(type);
        }
    }

    private static void indexProcessRecipeNames() {
        processRecipeNames.clear();
        registerProcessRecipeName("active_matter_factory", "matter");
        registerProcessRecipeName("adv_oil_refiner", "adv_refiner");
        registerProcessRecipeName("advalloysmelter", "adv_alloy");
        registerProcessRecipeName("aercollector", "world_collector_aer");
        registerProcessRecipeName("alloysmelter", "alloy");
        registerProcessRecipeName("antiupgradeblock", "anti_upgrade");
        registerProcessRecipeName("anvil", "anvil");
        registerProcessRecipeName("aquacollector", "world_collector_aqua");
        registerProcessRecipeName("battery_factory", "battery");
        registerProcessRecipeName("brewing", "brewing");
        registerProcessRecipeName("centrifuge", "centrifuge");
        registerProcessRecipeName("charger", "crystal_charge");
        registerProcessRecipeName("comb_macerator", "comb_mac");
        registerProcessRecipeName("compressor", "compressor");
        registerProcessRecipeName("cutting", "cutting", "primal_rolling");
        registerProcessRecipeName("cyclotron", "cyclotron");
        registerProcessRecipeName("defaultcollector", "world_collector_crystalyzer");
        registerProcessRecipeName("doublemolecular", "double_molecular");
        registerProcessRecipeName("dryer", "dryer");
        registerProcessRecipeName("earthcollector", "world_collector_earth");
        registerProcessRecipeName("electrolyzer", "electrolyzer");
        registerProcessRecipeName("electronics", "electronics");
        registerProcessRecipeName("enchanter_books", "enchant");
        registerProcessRecipeName("endcollector", "world_collector_end");
        registerProcessRecipeName("enrichment", "enrich");
        registerProcessRecipeName("extractor", "extractor");
        registerProcessRecipeName("extruding", "extruder");
        registerProcessRecipeName("farmer", "farmer");
        registerProcessRecipeName("fluid_adapter", "fluid_adapter");
        registerProcessRecipeName("fluid_integrator", "fluid_integrator");
        registerProcessRecipeName("fluid_mixer", "fluid_mixer");
        registerProcessRecipeName("fluid_separator", "fluid_separator");
        registerProcessRecipeName("gas_chamber", "gas_chamber");
        registerProcessRecipeName("gas_combiner", "gas_combiner");
        registerProcessRecipeName("gear_casting", "smeltery_casting");
        registerProcessRecipeName("gearing", "gearing");
        registerProcessRecipeName("genadditionstone", "gen_addstone");
        registerProcessRecipeName("genetic_polymerizer", "genetic_polymizer");
        registerProcessRecipeName("genetic_replicator", "genetic_replicator");
        registerProcessRecipeName("genetic_stabilizer", "genetic_stabilizer");
        registerProcessRecipeName("genetic_transposer", "genetic_transposer");
        registerProcessRecipeName("genstone", "gen_stone");
        registerProcessRecipeName("graphite_recipe", "graphite");
        registerProcessRecipeName("handlerho", "deposits_molot", "handlerho");
        registerProcessRecipeName("heat", "fluid_heater");
        registerProcessRecipeName("imp_oil_refiner", "imp_refiner");
        registerProcessRecipeName("impalloysmelter", "imp_alloy_smelter");
        registerProcessRecipeName("incubator", "incubator");
        registerProcessRecipeName("ingot_casting", "smeltery_casting");
        registerProcessRecipeName("inoculator", "inoculator");
        registerProcessRecipeName("insulator", "insulator");
        registerProcessRecipeName("item_divider", "item_divider");
        registerProcessRecipeName("item_divider_fluid", "item_divider_fluid");
        registerProcessRecipeName("laser", "laser");
        registerProcessRecipeName("macerator", "macerator");
        registerProcessRecipeName("matter", "solid_matter");
        registerProcessRecipeName("converter", "converter");
        registerProcessRecipeName("microchip", "microchip");
        registerProcessRecipeName("mini_smeltery", "mini_smeltery");
        registerProcessRecipeName("molecular", "molecular");
        registerProcessRecipeName("mutatron", "mutatron");
        registerProcessRecipeName("nethercollector", "world_collector_nether");
        registerProcessRecipeName("neutron_separator", "neutron_separator");
        registerProcessRecipeName("obsidian", "gen_obs");
        registerProcessRecipeName("oil_purifier", "oil_purifier");
        registerProcessRecipeName("oil_refiner", "refiner");
        registerProcessRecipeName("ore_purifier", "industrial_ore_purifier");
        registerProcessRecipeName("orewashing", "ore_washing");
        registerProcessRecipeName("painter", "painting");
        registerProcessRecipeName("peralloysmelter", "per_alloy");
        registerProcessRecipeName("plastic", "plastic_creator");
        registerProcessRecipeName("plasticplate", "plastic_creator_plate");
        registerProcessRecipeName("polymerizer", "polymizer");
        registerProcessRecipeName("primal_fluid_integrator", "primal_fluid_integrator");
        registerProcessRecipeName("primal_laser_polisher", "primal_laser");
        registerProcessRecipeName("probeassembler", "probe_assembler");
        registerProcessRecipeName("programming", "programming");
        registerProcessRecipeName("quantummolecular", "quantum_molecular");
        registerProcessRecipeName("radioactive_handler", "radiation_ore_handler");
        registerProcessRecipeName("reactor_dual_rod", "rod_factory");
        registerProcessRecipeName("reactor_quad_rod", "rod_factory");
        registerProcessRecipeName("reactor_simple_rod", "rod_factory");
        registerProcessRecipeName("refractory_furnace", "refractory_furnace_primal");
        registerProcessRecipeName("refrigerator", "refrigerator");
        registerProcessRecipeName("replicator", "replicator");
        registerProcessRecipeName("reverse_transcriptor", "reverse_transriptor");
        registerProcessRecipeName("rna_collector", "rna_collector");
        registerProcessRecipeName("rocketassembler", "rocket");
        registerProcessRecipeName("rod_assembler", "rotors");
        registerProcessRecipeName("rolling", "rolling");
        registerProcessRecipeName("rotor_assembler", "rotors1");
        registerProcessRecipeName("rotor_upgrade", "rotors_upgrade");
        registerProcessRecipeName("roverassembler", "rovers");
        registerProcessRecipeName("roverupgradeblock", "upgrade_rover");
        registerProcessRecipeName("satelliteassembler", "satellite_assembler");
        registerProcessRecipeName("sawmill", "sawmill");
        registerProcessRecipeName("scrap", "scrap");
        registerProcessRecipeName("sharpener", "sharpener");
        registerProcessRecipeName("silicon_recipe", "silicon");
        registerProcessRecipeName("single_fluid_adapter", "single_fluid_adapter");
        registerProcessRecipeName("smeltery", "smeltery_furnace");
        registerProcessRecipeName("socket_factory", "socket");
        registerProcessRecipeName("solar_glass_recipe", "moon_spooter");
        registerProcessRecipeName("solid_electrolyzer", "solid_electrolyzer");
        registerProcessRecipeName("solid_fluid_integrator", "solid_fluid_integrator");
        registerProcessRecipeName("solid_fluid_mixer", "fluid_solid_mixed");
        registerProcessRecipeName("solid_mixer", "solid_mixer");
        registerProcessRecipeName("stamp_capacitor", "stamp");
        registerProcessRecipeName("stamp_coolant", "stamp");
        registerProcessRecipeName("stamp_exchanger", "stamp");
        registerProcessRecipeName("stamp_plate", "stamp");
        registerProcessRecipeName("stamp_vent", "stamp");
        registerProcessRecipeName("strong_anvil", "strong_anvil");
        registerProcessRecipeName("sunnurium", "sunnarium");
        registerProcessRecipeName("sunnuriumpanel", "sunnarium_panel");
        registerProcessRecipeName("synthesis", "synthesis");
        registerProcessRecipeName("triple_solid_mixer", "triple_solid_mixer");
        registerProcessRecipeName("upgrade_machine", "upgrade_machine");
        registerProcessRecipeName("upgradeblock", "upgrade_block");
        registerProcessRecipeName("water_rotor_assembler", "water_rotors");
        registerProcessRecipeName("water_rotor_upgrade", "water_rotors_upgrade");
        registerProcessRecipeName("welding", "welding");
        registerProcessRecipeName("wire_insulator", "wire_insulator");
        registerProcessRecipeName("wither", "gen_star");
    }

    private static List<RecipeType<?>> findProcessCategories(ItemStack machine, String category, List<String> recipeNames) {
        if (category != null) {
            String id = category.indexOf(':') >= 0 ? category : Constants.MOD_ID + ":" + category;
            RecipeType<?> type = processCategoryIds.get(id);
            return type == null ? List.of() : List.of(type);
        }
        var catalysts = machine.isEmpty() ? null : processCategories.get(machine.getItem());
        var matching = new java.util.LinkedHashSet<RecipeType<?>>();
        for (String name : recipeNames) {
            var mapped = processRecipeNames.get(name);
            if (mapped != null)
                matching.addAll(mapped);
            else {
                String id = name.indexOf(':') >= 0 ? name : Constants.MOD_ID + ":" + name;
                RecipeType<?> exact = processCategoryIds.get(id);
                if (exact != null)
                    matching.add(exact);
            }
        }

        if (catalysts != null && !matching.isEmpty()) {
            List<RecipeType<?>> intersection = matching.stream().filter(catalysts::contains).toList();
            if (!intersection.isEmpty())
                return intersection;
        }
        if (!matching.isEmpty())
            return List.copyOf(matching);
        return catalysts == null ? List.of() : List.copyOf(catalysts);
    }

    private static List<RecipeType<?>> visibleProcessCategories(IJeiRuntime runtime, ItemStack machine, String category,
            List<String> recipeNames) {
        List<RecipeType<?>> requested = findProcessCategories(machine, category, recipeNames);
        if (requested.isEmpty())
            return requested;

        java.util.Set<RecipeType<?>> visible = new java.util.HashSet<>();
        runtime.getRecipeManager().createRecipeCategoryLookup().limitTypes(requested).get()
                .forEach(value -> visible.add(value.getRecipeType()));
        return requested.stream().filter(visible::contains).toList();
    }

    public JEICompat() {
    }

    public static ItemStack getBlockStack(MultiBlockEntity block) {
        return TileBlockCreator.instance.get(block.getIDBlock()).getItemStack();
    }

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registry) {
        processCategories.clear();
        processCategoryIds.clear();
        for (JeiInform<?, ?> info : informList) {
            RecipeType<?> type = info.getRecipeType();
            processCategoryIds.put(type.getUid().toString(), type);
        }
        registerProcessCatalyst(registry, getBlockStack(BlockMoreMachineEntity.double_furnace), RecipeTypes.SMELTING);

        registerProcessCatalyst(registry, getBlockStack(BlockMoreMachineEntity.triple_furnace), RecipeTypes.SMELTING);
        registerProcessCatalyst(registry, getBlockStack(BlockMoreMachineEntity.quad_furnace), RecipeTypes.SMELTING);
        registerProcessCatalyst(registry, getBlockStack(BlockSimpleMachineEntity.furnace_iu), RecipeTypes.SMELTING);
        registerProcessCatalyst(registry, getBlockStack(BlocksPhotonicMachine.photonic_furnace), RecipeTypes.SMELTING);
        registerProcessCatalyst(registry, getBlockStack(BlockBaseMachine3Entity.bio_furnace), RecipeTypes.SMELTING);
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine2, 1, 37),
                world_collector_nether.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine2, 1, 23),
                world_collector_end.recipeType
        );

        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine2, 1, 36),
                world_collector_earth.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine2, 1, 39),
                world_collector_crystalyzer.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine2, 1, 35),
                world_collector_aqua.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine2, 1, 34),
                world_collector_aer.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.electric_wire_insulator),
                wire_insulator.recipeType
        );
        registerProcessCatalyst(registry, new ItemStack(Blocks.COMPOSTER), environmental_transformations.recipeType);
        registerProcessCatalyst(registry, new ItemStack(Blocks.MUD), environmental_transformations.recipeType);

        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.steam_wire_insulator),
                wire_insulator.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockPrimalWireInsulatorEntity.primal_wire_insulator),
                wire_insulator.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.welding),
                welding.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine2, 1, 43),
                water_rotors_upgrade.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.water_rotor_assembler),
                water_rotors.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine2, 1, 9),
                water_generator.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.oilquarry),
                vein.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.upgrade_rover),
                upgrade_rover.recipeType
        );

        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.upgrade_machine),
                upgrade_machine.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.upgradeblock, 1, 0),
                upgrade_block.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine2, 1, 3),
                tuner.recipeType
        );

        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.triple_solid_mixer),
                triple_solid_mixer.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine, 1, 11),
                synthesis.recipeType
        );

        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.sunnariumpanelmaker, 1, 0),
                sunnarium.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.sunnariummaker, 1, 0),
                sunnarium_panel.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.stamp_mechanism),
                stamp.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockSqueezerEntity.squeezer),
                squeezer.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.electric_squeezer),
                squeezer.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.steam_squeezer),
                squeezer.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.rover),
                space_body.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.adv_rover),
                space_body.recipeType
        );

        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.imp_rover),
                space_body.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.per_rover),
                space_body.recipeType
        );

        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.satellite),
                space_body.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.adv_satellite),
                space_body.recipeType
        );

        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.imp_satellite),
                space_body.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.per_satellite),
                space_body.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.probe),
                space_body.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.adv_probe),
                space_body.recipeType
        );

        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.imp_probe),
                space_body.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.per_probe),
                space_body.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.rocket),
                space_body.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.adv_rocket),
                space_body.recipeType
        );

        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.imp_rocket),
                space_body.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.per_rocket),
                space_body.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.solid_mixer),
                solid_mixer.recipeType
        );
        registerProcessCatalyst(registry, getBlockStack(BlockConverterMatterEntity.converter_matter), converter.recipeType);
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.solidmatter, 1, 0),
                solid_matter.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.solidmatter, 1, 1),
                solid_matter.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.solidmatter, 1, 2),
                solid_matter.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.solidmatter, 1, 3),
                solid_matter.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.solidmatter, 1, 4),
                solid_matter.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.solidmatter, 1, 5),
                solid_matter.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.solidmatter, 1, 6),
                solid_matter.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.solidmatter, 1, 7),
                solid_matter.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.solid_fluid_integrator),
                solid_fluid_integrator.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.solid_state_electrolyzer),
                solid_electrolyzer.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.socket_factory),
                socket.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockSmelteryEntity.smeltery_furnace),
                smeltery_furnace.recipeType
        );

        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockSmelteryEntity.smeltery_casting),
                smeltery_casting.recipeType
        );

        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockSmelteryEntity.smeltery_controller),
                smeltery_controller.recipeType
        );

        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.single_fluid_adapter),
                single_fluid_adapter.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.silicon_crystal_handler),
                silicon.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockPrimalSiliconCrystalHandlerEntity.primal_silicon_crystal_handler),
                silicon.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.steam_sharpener),
                sharpener.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base3, 1, 4),
                scrap.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base3, 1, 5),
                scrap.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base3, 1, 6),
                scrap.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base3, 1, 7),
                scrap.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_assembler),
                scrap.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.sawmill),
                sawmill.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.satellite_assembler),
                satellite_assembler.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.rover_assembler),
                rovers.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine2, 1, 18),
                rotors_upgrade.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine2, 1, 17),
                rotors1.recipeType
        );

        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine2, 1, 21),
                rotors.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base2, 1, 0),
                rolling.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base2, 1, 1),
                rolling.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_rolling),
                rolling.recipeType
        );

        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.steam_rolling),
                rolling.recipeType
        );

        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base2, 1, 2),
                rolling.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base2, 1, 3),
                rolling.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.reactor_rod_factory),
                rod_factory.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.rocket_assembler),
                rocket.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.rna_collector),
                rna_collector.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.reverse_transcriptor),
                reverse_transriptor.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.replicator_iu),
                replicator.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.adv_replicator),
                replicator.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.imp_replicator),
                replicator.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.per_replicator),
                replicator.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_replicator),
                replicator.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.refrigerator_fluids),
                refrigerator.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockRefractoryFurnaceEntity.refractory_furnace),
                refractory_furnace_primal.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.electric_refractory_furnace),
                refractory_furnace.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.oilrefiner, 1, 0),
                refiner.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.simplemachine, 1, 5),
                recycler.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base1, 1, 0),
                recycler.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base1, 1, 1),
                recycler.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base1, 1, 2),
                recycler.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base1, 1, 3),
                recycler.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base1, 1, 4),
                recycler.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base1, 1, 5),
                recycler.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_comb_recycler),
                recycler.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.radioactive_handler_ore),
                radiation_ore_handler.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 8),
                quarry_macerator.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 13),
                quarry_macerator.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 14),
                quarry_macerator.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 15),
                quarry_macerator.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 8),
                quarry_comb.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 13),
                quarry_comb.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 14),
                quarry_comb.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 15),
                quarry_comb.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 8),
                quarry.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 13),
                quarry.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 14),
                quarry.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 15),
                quarry.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.quantum_miner),
                quantum_miner.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.quantum_transformer),
                quantum_molecular.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.programming_table),
                programming.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockPrimalProgrammingTableEntity.primal_programming_table),
                programming.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.probe_assembler),
                probe_assembler.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine2, 1, 2),
                privatizer.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.rolling_machine),
                primal_rolling.recipeType
        );

        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockPrimalFluidIntegratorEntity.primal_fluid_integrator),
                primal_fluid_integrator.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockPrimalLaserPolisherEntity.primal_laser_polisher),
                primal_laser.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.positronconverter),
                positrons.recipeType
        );

        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.polymerizer),
                polymizer.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine1, 1, 11),
                plastic_creator.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine1, 1, 13),
                plastic_creator_plate.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.per_alloy_smelter),
                per_alloy.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.pallet_generator),
                pelletes.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine1, 1, 3),
                painting.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base3, 1, 8),
                ore_washing.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base3, 1, 9),
                ore_washing.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base3, 1, 10),
                ore_washing.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base3, 1, 11),
                ore_washing.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_orewashing),
                ore_washing.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.bio_orewashing),
                ore_washing.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.oil_purifier),
                oil_purifier.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.oilgetter, 1),
                oil_pump.recipeType
        );

        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.wireless_oil_pump),
                oil_pump.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.neutronseparator),
                neutron_separator.recipeType
        );

        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.mutatron),
                mutatron.recipeType
        );
        for (Map.Entry<String, MultiBlockStructure> entry : MultiBlockSystem.getInstance().mapMultiBlocks.entrySet()) {
            registerProcessCatalyst(registry,
                    entry.getValue().itemStackList.get(0),
                    multiblock.recipeType
            );
        }
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.moon_spotter),
                moon_spooter.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.night_converter),
                moon_spooter.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.blockmolecular),
                molecular.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 9),
                modulator.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 9),
                modulator1.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockMiniSmelteryEntity.mini_smeltery),
                mini_smeltery.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 6),
                microchip.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockSolderingMechanismEntity.primal_soldering_mechanism),
                microchip.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.matter_factory),
                matter.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.laser_polisher),
                laser.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.item_divider_to_fluid),
                item_divider_fluid.recipeType
        );

        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.item_divider),
                item_divider.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.insulator),
                insulator.recipeType
        );

        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.inoculator),
                inoculator.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.industrial_ore_purifier),
                industrial_ore_purifier.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.incubator),
                incubator.recipeType
        );

        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.imp_refiner),
                imp_refiner.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.imp_alloy_smelter),
                imp_alloy_smelter.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockStrongAnvilEntity.block_strong_anvil),
                strong_anvil.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine, 1, 12),
                handlerHO.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.double_handlerho),
                handlerHO.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.triple_handlerho),
                handlerHO.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.quad_handlerho),
                handlerHO.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_handlerho),
                handlerHO.recipeType
        );

        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.steam_handler_ore),
                handlerHO.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.graphite_handler),
                graphite.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockGeothermalPumpEntity.geothermal_controller),
                geothermal.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 7),
                gen_stone.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine, 1, 13),
                gen_star.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.imp_se_generator, 1, 0),
                gen_se.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.blockSE, 1, 0),
                gen_se.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.adv_se_generator, 1, 0),
                gen_se.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.redstone_generator),
                gen_red.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.adv_redstone_generator),
                gen_red.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.imp_redstone_generator),
                gen_red.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.per_redstone_generator),
                gen_red.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_redstone_generator),
                gen_red.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.nuclear_waste_recycler),
                gen_rad.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.radiation_purifier),
                gen_rad1.recipeType
        );

        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine1, 1, 5),
                gen_petrol.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine1, 1, 10),
                gen_obs.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 5),
                gen_neu.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockSimpleMachineEntity.generator_matter),
                gen_matter.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachineEntity.per_matter),
                gen_matter.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachineEntity.imp_matter),
                gen_matter.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachineEntity.adv_matter),
                gen_matter.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_gen_matter),
                gen_matter.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine1, 1, 12),
                gen_lava.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine1, 1, 9),
                gen_hyd.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine1, 1, 14),
                gen_helium.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.genetic_stabilizer),
                genetic_stabilizer.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.genetic_transposer),
                genetic_transposer.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.genetic_replicator),
                genetic_replicator.recipeType
        );

        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.genetic_polymerizer),
                genetic_polymizer.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.geogenerator_iu),
                generator.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine1Entity.adv_geo),
                generator.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine1Entity.imp_geo),
                generator.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine1Entity.per_geo),
                generator.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_geogenerator),
                generator.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine1, 1, 4),
                gen_diesel.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.gen_bio),
                gen_bio.recipeType
        );

        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.gen_addition_stone),
                gen_addstone.recipeType
        );

        registerProcessCatalyst(registry,
                getBlockStack(BlockMoreMachine3Entity.gearing),
                gearing.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockMoreMachine3Entity.doublegearing),
                gearing.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockMoreMachine3Entity.triplegearing),
                gearing.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockMoreMachine3Entity.quadgearing),
                gearing.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_gearing),
                gearing.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.bio_gearing),
                gearing.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.gas_pump),
                gas_pump.recipeType
        );

        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.wireless_gas_pump),
                gas_pump.recipeType
        );
        registerProcessCatalyst(registry,
                new ItemStack(IUItem.gasSensor.getItem()),
                gas_sensor.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.gas_generator),
                gas_gen.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.gas_combiner),
                gas_combiner.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockGasWellEntity.gas_well_controller),
                gas_well.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockGasTurbineEntity.gas_turbine_controller),
                gas_turbine.recipeType
        );

        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockGasChamberEntity.primal_gas_chamber),
                gas_chamber.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 8),
                fquarry.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 13),
                fquarry.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 14),
                fquarry.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 15),
                fquarry.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.solid_fluid_mixer),
                fluid_solid_mixed.recipeType
        );

        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.steam_solid_fluid_mixer),
                fluid_solid_mixed.recipeType
        );

        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.fluid_separator),
                fluid_separator.recipeType
        );

        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.fluid_mixer),
                fluid_mixer.recipeType
        );

        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.fluid_integrator),
                fluid_integrator.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.fluid_heater),
                fluid_heater.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockPrimalFluidHeaterEntity.primal_fluid_heater),
                fluid_heater.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.fluid_adapter),
                fluid_adapter.recipeType
        );

        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base3, 1, 0),
                farmer.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base3, 1, 1),
                farmer.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base3, 1, 2),
                farmer.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base3, 1, 3),
                farmer.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_fermer),
                farmer.recipeType
        );

        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.simplemachine, 1, 3),
                extractor.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base, 1, 9),
                extractor.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base, 1, 10),
                extractor.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base, 1, 11),
                extractor.recipeType
        );

        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_extractor),
                extractor.recipeType
        );

        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.bio_extractor),
                extractor.recipeType
        );

        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.steam_extractor),
                extractor.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base2, 1, 4),
                extruder.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base2, 1, 5),
                extruder.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base2, 1, 6),
                extruder.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base2, 1, 7),
                extruder.recipeType
        );

        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_extruding),
                extruder.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.bio_extruder),
                extruder.recipeType
        );

        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.steam_extruder),
                extruder.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine, 1, 10),
                enrich.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.enchanter_books),
                enchant.recipeType
        );

        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.electronic_assembler),
                electronics.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockElectronicsAssemblerEntity.electronics_assembler),
                electronics.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine1, 1, 15),
                electrolyzer.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.steam_electrolyzer),
                electrolyzer.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockEarthQuarryEntity.earth_controller),
                earth_quarry.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockDryerEntity.dryer),
                dryer.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.electric_dryer),
                dryer.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.steamdryer),
                dryer.recipeType
        );
        registerProcessCatalyst(registry,
                new ItemStack(IUItem.blockdoublemolecular.getItem()),
                double_molecular.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.solardestiller),
                distiller.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.adv_solar_destiller),
                distiller.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.imp_solar_destiller),
                distiller.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.per_solar_destiller),
                distiller.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_destiller),
                distiller.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.crystal_charge),
                crystal_charge.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockCyclotronEntity.cyclotron_controller),
                cyclotron.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base2, 1, 8),
                cutting.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base2, 1, 9),
                cutting.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base2, 1, 10),
                cutting.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base2, 1, 11),
                cutting.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_cutting),
                cutting.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.bio_cutting),
                cutting.recipeType
        );

        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.steam_cutting),
                cutting.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.steam_crystal_charge),
                crystal_charge.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.simplemachine, 1, 1),
                compressor.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base, 1, 3),
                compressor.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base, 1, 4),
                compressor.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_compressor),
                compressor.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.bio_compressor),
                compressor.recipeType
        );

        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base, 1, 5),
                compressor.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.steam_compressor),
                compressor.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockCompressorEntity.compressor),
                compressor.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base1, 1, 6),
                comb_mac.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base1, 1, 7),
                comb_mac.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base1, 1, 8),
                comb_mac.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base1, 1, 9),
                comb_mac.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_comb_mac),
                comb_mac.recipeType
        );
        for (int i = 7; i < 13; i++) {
            registerProcessCatalyst(registry,
                    ItemStackHelper.fromData(IUItem.colonial_building, 1, i),
                    space_colony.recipeType
            );
        }
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.cokeoven, 1, 0),
                coke_oven.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.adv_cokeoven, 1, 0),
                coke_oven.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockChemicalPlantEntity.chemical_plant_controller),
                chemical_plant.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base3, 1, 12),
                centrifuge.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base3, 1, 13),
                centrifuge.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base3, 1, 14),
                centrifuge.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base3, 1, 15),
                centrifuge.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_centrifuge),
                centrifuge.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.bio_centrifuge),
                centrifuge.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.battery_factory),
                battery.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.electric_brewing),
                brewing.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.steam_bio_generator),
                biomass.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.blastfurnace, 1, 0),
                blastFurnace.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.centrifuge),
                bee_centrifuge.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockHiveEntity.forest_hive),
                bee.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockHiveEntity.winter_hive),
                bee.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockHiveEntity.tropical_hive),
                bee.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockHiveEntity.plains_hive),
                bee.recipeType
        );

        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockHiveEntity.swamp_hive),
                bee.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockApiaryEntity.apiary),
                apiary.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockAnvilEntity.block_anvil),
                anvil.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine2, 1, 8),
                anti_upgrade.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine2Entity.analyzer),
                analyzer.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.wireless_mineral_quarry),
                analyzer.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachineEntity.quantum_quarry),
                analyzer.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachineEntity.imp_quantum_quarry),
                analyzer.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachineEntity.adv_quantum_quarry),
                analyzer.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachineEntity.per_quantum_quarry),
                analyzer.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines, 1, 4),
                alloy.recipeType
        );
        registerProcessCatalyst(registry,
                JEICompat.getBlockStack(BlockBaseMachine3Entity.alkalineearthquarry),
                alkailine.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.oiladvrefiner, 1, 0),
                adv_refiner.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine2, 1, 11),
                air_collector.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.basemachine, 1, 3),
                adv_alloy.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.simplemachine, 1, 0),
                macerator.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockMaceratorEntity.macerator),
                macerator.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base, 1, 0),
                macerator.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base, 1, 1),
                macerator.recipeType
        );
        registerProcessCatalyst(registry,
                ItemStackHelper.fromData(IUItem.machines_base, 1, 2),
                macerator.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlocksPhotonicMachine.photonic_macerator),
                macerator.recipeType
        );
        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.bio_macerator),
                macerator.recipeType
        );

        registerProcessCatalyst(registry,
                getBlockStack(BlockBaseMachine3Entity.steam_macerator),
                macerator.recipeType
        );

        indexProcessRecipeNames();
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IJeiHelpers jeiHelpers = registration.getJeiHelpers();
        guiHelper = jeiHelpers.getGuiHelper();
        informList.forEach(jeiInform -> jeiInform.initCategory(registration, guiHelper));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        IUCore.LOGGER.debug("Start Jei Integration with IU ");
        informList.forEach(jeiInform -> jeiInform.InitHandler(registration));
        IUCore.LOGGER.debug("End Jei Integration with IU ");
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registerGraphScreen(registration, ScreenCraftMonitor.class, ScreenCraftMonitor::isCraftGraphOpen);
        registerGraphScreen(registration, ScreenMonitor.class, ScreenMonitor::isCraftGraphOpen);
        registerGraphScreen(registration, ScreenFluidMonitor.class, ScreenFluidMonitor::isCraftGraphOpen);
        registerGraphScreen(registration, ScreenPatternMonitor.class, ScreenPatternMonitor::isCraftGraphOpen);
        registerGraphScreen(registration, ScreenAutoCraftMonitor.class, ScreenAutoCraftMonitor::isCraftGraphOpen);
        registration.addGuiScreenHandler(ScreenMain.class, screen -> graphGuiProperties(screen, isGraphOpen(screen)));
        registration.addGenericGuiContainerHandler(ScreenMain.class, new IGuiContainerHandler<ScreenMain<?>>()

                {
            @Override
            public List<Rect2i> getGuiExtraAreas(ScreenMain<?> screen) {
                Rect2i area = screen.recipeBookReservedArea();
                return area == null ? List.of() : List.of(area);
            }
        });
    }

    private static<T extends AbstractContainerScreen<?>> void registerGraphScreen(
            IGuiHandlerRegistration reg, Class<T> type, Predicate<T> graphOpen) {
        reg.addGuiContainerHandler(type, new IGuiContainerHandler<T>()

                {
            @Override
            public List<Rect2i> getGuiExtraAreas(T screen) {
                return graphOpen.test(screen)
                        ? List.of(new Rect2i(0, 0, screen.width, screen.height)) : List.of();
            }
        });

        reg.addGuiScreenHandler(type, screen -> graphOpen.test(screen) ? null : graphGuiProperties(screen,
                false));
    }

    private static boolean isGraphOpen(AbstractContainerScreen<?> screen) {
        if (screen instanceof ScreenCraftMonitor<?> monitor)
            return monitor.isCraftGraphOpen();
        if (screen instanceof ScreenMonitor<?> monitor)
            return monitor.isCraftGraphOpen();
        if (screen instanceof ScreenFluidMonitor<?> monitor)
            return monitor.isCraftGraphOpen();
        if (screen instanceof ScreenPatternMonitor<?> monitor)
            return monitor.isCraftGraphOpen();
        if (screen instanceof ScreenAutoCraftMonitor<?> monitor)
            return monitor.isCraftGraphOpen();
        return false;
    }

    private static IGuiProperties graphGuiProperties(AbstractContainerScreen<?> screen, boolean graph) {
        int extra = 0;
        if (screen instanceof ScreenMain<?> bookScreen && bookScreen.isRecipeBookModal())
            graph = true;
        if (!graph && screen instanceof ScreenMain<?> machineScreen) {
            Rect2i area = machineScreen.recipeBookReservedArea();
            if (area != null)
                extra = Math.max(0, area.getX() + area.getWidth() - screen.getGuiLeft() - screen.getXSize());
        }
        return new GraphGuiProperties(screen.getClass(), graph ? 0 : screen.getGuiLeft(),
                graph ? 0 : screen.getGuiTop(), graph ? screen.width : screen.getXSize() + extra,
                graph ? screen.height : screen.getYSize(), screen.width, screen.height);
    }

    private record GraphGuiProperties(Class<? extends Screen> getScreenClass,
            int getGuiLeft, int getGuiTop,
            int getGuiXSize, int getGuiYSize,
            int getScreenWidth, int getScreenHeight) implements IGuiProperties {
        @Override
        public Class<? extends Screen> screenClass() {
            return getScreenClass;
        }

        @Override
        public int guiLeft() {
            return getGuiLeft;
        }

        @Override
        public int guiTop() {
            return getGuiTop;
        }

        @Override
        public int guiXSize() {
            return getGuiXSize;
        }

        @Override
        public int guiYSize() {
            return getGuiYSize;
        }

        @Override
        public int screenWidth() {
            return getScreenWidth;
        }

        @Override
        public int screenHeight() {
            return getScreenHeight;
        }
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration reg) {
        reg.addUniversalRecipeTransferHandler(new StoragePatternMonitorRecipeTransfer(reg.getTransferHelper()));
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        jeiRuntime = runtime;
        com.denfop.api.widget.QuestJeiBridge.setAccess(new com.denfop.api.widget.QuestJeiBridge.Access()

                {
            public boolean item(ItemStack stack, boolean process) {
                if (process && com.denfop.api.widget.JeiProcessBridge.open(stack, "", java.util.List.of()))
                    return true;
                return showRecipes(stack, process ? RecipeIngredientRole.INPUT : RecipeIngredientRole.OUTPUT);
            }

            public boolean fluid(FluidStack stack, boolean uses) {
                return showFluidRecipes(stack, uses ? RecipeIngredientRole.INPUT : RecipeIngredientRole.OUTPUT);
            }
        });
        JeiProcessBridge.setAccess(new JeiProcessBridge.Access()

                {
            @Override
            public boolean available(ItemStack machine, String category, List<String> recipeNames) {
                return jeiRuntime == runtime && !visibleProcessCategories(runtime, machine, category, recipeNames).isEmpty();
            }

            @Override
            public boolean open(ItemStack machine, String category, List<String> recipeNames) {
                if (jeiRuntime != runtime)
                    return false;
                List<RecipeType<?>> types = visibleProcessCategories(runtime, machine, category, recipeNames);
                if (types.isEmpty())
                    return false;
                runtime.getRecipesGui().showTypes(types);
                return true;
            }
        });
    }

    @Override
    public void onRuntimeUnavailable() {
        com.denfop.api.widget.QuestJeiBridge.setAccess(null);
        JeiProcessBridge.setAccess(null);
        jeiRuntime = null;
    }

    public static boolean handleKeyPressed(
            int keyCode,
            int scanCode,
            int modifiers,
            ItemStack hoveredStack
    ) {
        IJeiRuntime runtime = jeiRuntime;

        if (runtime == null || hoveredStack == null || hoveredStack.isEmpty()) {
            return false;
        }

        InputConstants.Key key =
                InputConstants.Type.KEYSYM.getOrCreate(keyCode);

        if (runtime.getKeyMappings()
                .getShowRecipe()
                .isActiveAndMatches(key)) {
            return showRecipes(
                    hoveredStack,
                    RecipeIngredientRole.OUTPUT
            );
        }

        if (runtime.getKeyMappings()
                .getShowUses()
                .isActiveAndMatches(key)) {
            return showRecipes(
                    hoveredStack,
                    RecipeIngredientRole.INPUT
            );
        }

        return false;
    }

    private static boolean showRecipes(
            ItemStack stack,
            RecipeIngredientRole role
    ) {
        IJeiRuntime runtime = jeiRuntime;

        if (runtime == null || stack.isEmpty()) {
            return false;
        }

        IFocusFactory focusFactory =
                runtime.getJeiHelpers().getFocusFactory();

        IFocus<ItemStack> focus =
                focusFactory.createFocus(
                role,
                VanillaTypes.ITEM_STACK,
                stack.copy()
        );

        runtime.getRecipesGui().show(focus);
        return true;
    }

    private static boolean showFluidRecipes(
            FluidStack fluid,
            RecipeIngredientRole role
    ) {
        IJeiRuntime runtime = jeiRuntime;

        if (runtime == null || fluid.isEmpty()) {
            return false;
        }

        IFocusFactory focusFactory =
                runtime.getJeiHelpers().getFocusFactory();

        IFocus<FluidStack> focus =
                focusFactory.createFocus(
                role,
                NeoForgeTypes.FLUID_STACK,
                fluid.copy()
        );

        runtime.getRecipesGui().show(focus);
        return true;
    }

    public static boolean handleFluidKeyPressed(
            int keyCode,
            int scanCode,
            int modifiers,
            FluidStack hoveredFluid
    ) {
        IJeiRuntime runtime = jeiRuntime;

        if (runtime == null || hoveredFluid == null || hoveredFluid.isEmpty()) {
            return false;
        }

        InputConstants.Key key =
                InputConstants.Type.KEYSYM.getOrCreate(keyCode);

        if (runtime.getKeyMappings()
                .getShowRecipe()
                .isActiveAndMatches(key)) {
            return showFluidRecipes(
                    hoveredFluid,
                    RecipeIngredientRole.OUTPUT
            );
        }

        if (runtime.getKeyMappings()
                .getShowUses()
                .isActiveAndMatches(key)) {
            return showFluidRecipes(
                    hoveredFluid,
                    RecipeIngredientRole.INPUT
            );
        }

        return false;
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
    }

    public static boolean openCraftGraphRecipe(com.denfop.api.storage.autocrafting.SameStack resource) {
        if (resource == null || resource.isEmpty())
            return false;
        return resource.isItem() ? showRecipes(resource.getStack(), RecipeIngredientRole.OUTPUT) : showFluidRecipes(resource
                .getFluidStack(), RecipeIngredientRole.OUTPUT);
    }
}
