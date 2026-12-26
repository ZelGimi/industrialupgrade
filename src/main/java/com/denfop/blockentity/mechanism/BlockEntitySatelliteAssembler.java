package com.denfop.blockentity.mechanism;

import com.denfop.config.ModConfig;
import com.denfop.IUItem;
import com.denfop.api.Recipes;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.api.recipe.*;
import com.denfop.api.upgrades.BlockEntityUpgrade;
import com.denfop.api.upgrades.EnumBlockEntityUpgrade;
import com.denfop.blockentity.base.BlockEntityElectricMachine;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.componets.*;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMenuSatelliteAssembler;
import com.denfop.inventory.InventoryUpgrade;
import com.denfop.network.IUpdatableTileEvent;
import com.denfop.recipe.IInputHandler;
import com.denfop.screen.ScreenIndustrialUpgrade;
import com.denfop.screen.ScreenSatelliteAssembler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class BlockEntitySatelliteAssembler extends BlockEntityElectricMachine implements
        BlockEntityUpgrade, IUpdateTick, IUpdatableTileEvent, IHasRecipe {
    @Override
    @OnlyIn(Dist.CLIENT)
    public AABB getRenderBoundingBox() {
        return new AABB(getBlockPos()).inflate(1.25);
    }

    public final com.denfop.render.animation.EnergyMatterVisual aerospaceVisual = new com.denfop.render.animation.EnergyMatterVisual();

    @Override
    public void updateField(String name, com.denfop.network.packet.CustomPacketBuffer buffer) {
        if (com.denfop.render.animation.EnergyMatterVisual.FIELD.equals(name)) {
            aerospaceVisual.receive(this, buffer);
            return;
        }
        super.updateField(name, buffer);
    }

    private static final List<AABB> aabbs = Collections.singletonList(new AABB(-0.5, 0.0D, -0.5, 1.5, 2.0D,
            1.5
    ));
    public final InventoryUpgrade upgradeSlot;
    public final ComponentUpgradeSlots componentUpgrade;
    public final ComponentProgress componentProgress;
    public final ComponentProcess componentProcess;
    public final InventoryRecipes inputSlotA;
    public final ComponentUpgrade componentUpgrades;
    private final SoilPollutionComponent pollutionSoil;
    private final AirPollutionComponent pollutionAir;
    public MachineRecipe output;

    public BlockEntitySatelliteAssembler(BlockPos pos, BlockState state) {
        super(ModConfig.mechanismDouble("satellite_assembler_energy_storage", 800.0D), 1, 1, BlockBaseMachine3Entity.satellite_assembler,
                pos, state);
        Recipes.recipes.addInitRecipes(this);
        this.upgradeSlot = new InventoryUpgrade(this, 4);
        this.componentUpgrade = this.addComponent(new ComponentUpgradeSlots(this, upgradeSlot));
        this.componentProgress = this.addComponent(new ComponentProgress(this, 1,
                (short) 800
        ));
        this.inputSlotA = new InventoryRecipes(this, "satelliteassembler", this) {
            @Override
            public int getStackSizeLimit() {
                return 1;
            }
        };
        this.componentProcess = this.addComponent(new ComponentProcess(this, 800, 1));
        this.componentProcess.setHasAudio(false);
        this.componentProcess.setSlotOutput(outputSlot);
        this.componentProcess.setInvSlotRecipes(this.inputSlotA);

        this.componentUpgrades = this.addComponent(new ComponentUpgrade(this, TypeUpgrade.INSTANT, TypeUpgrade.STACK));
        this.pollutionSoil = this.addComponent(new SoilPollutionComponent(this, ModConfig.mechanismDouble("satellite_assembler_soil_pollution_amount",
                0.1D)));
        this.pollutionAir = this.addComponent(new AirPollutionComponent(this, ModConfig.mechanismDouble("satellite_assembler_air_pollution_amount",
                0.1D)));
    }

    public static void addRecipe(ItemStack container, ItemStack fill1, ItemStack fill2, ItemStack fill3, ItemStack output) {
        final IInputHandler input = com.denfop.api.Recipes.inputFactory;
        Recipes.recipes.addRecipe(
                "satelliteassembler",
                new BaseMachineRecipe(
                        new Input(
                                input.getInput(container),
                                input.getInput(container),
                                input.getInput(container),
                                input.getInput(fill1),
                                input.getInput(container),
                                input.getInput(new ItemStack(IUItem.crafting_elements.getStack(752), 1)),
                                input.getInput(new ItemStack(IUItem.crafting_elements.getStack(766), 1)),
                                input.getInput(fill2),
                                input.getInput(container),
                                input.getInput(container),
                                input.getInput(fill3),
                                input.getInput(new ItemStack(IUItem.crafting_elements.getStack(739), 1)),
                                input.getInput(fill2),
                                input.getInput(new ItemStack(IUItem.crafting_elements.getStack(734), 1)),
                                input.getInput(container),
                                input.getInput(container),
                                input.getInput(fill3),
                                input.getInput(fill3),
                                input.getInput(fill2),
                                input.getInput(new ItemStack(IUItem.crafting_elements.getStack(738), 1)),
                                input.getInput(new ItemStack(IUItem.crafting_elements.getStack(768), 1)),
                                input.getInput(container),
                                input.getInput(container),
                                input.getInput(fill3),
                                input.getInput(new ItemStack(IUItem.crafting_elements.getStack(731), 1)),
                                input.getInput(fill3),
                                input.getInput(fill3),
                                input.getInput(container),
                                input.getInput(fill1),
                                input.getInput(container),
                                input.getInput(fill3),
                                input.getInput(fill3),
                                input.getInput(container),
                                input.getInput(fill1),
                                input.getInput(container),
                                input.getInput(container)
                        ),
                        new RecipeOutput(null, output)
                )
        );
    }

    @Override
    public void onUpdate() {
    }

    public void onLoaded() {
        super.onLoaded();
        if (!level.isClientSide) {
            inputSlotA.load();
            this.getOutput();
        }
    }

    @Override
    public MachineRecipe getRecipeOutput() {
        return this.output;
    }

    @Override
    public void setRecipeOutput(final MachineRecipe output) {
        this.output = output;
    }

    public MachineRecipe getOutput() {
        this.output = this.inputSlotA.process();
        return this.output;
    }

    @Override
    public ContainerMenuSatelliteAssembler getGuiContainer(final Player var1) {
        return new ContainerMenuSatelliteAssembler(this, var1);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ScreenIndustrialUpgrade<ContainerMenuBase<? extends CustomWorldContainer>> getGui(Player var1, ContainerMenuBase<
            ? extends CustomWorldContainer> menu) {
        return new ScreenSatelliteAssembler((ContainerMenuSatelliteAssembler) menu);
    }

    @Override
    public Set<EnumBlockEntityUpgrade> getUpgradableProperties() {
        return EnumSet.of(
                EnumBlockEntityUpgrade.Processing,
                EnumBlockEntityUpgrade.Transformer,
                EnumBlockEntityUpgrade.EnergyStorage,
                EnumBlockEntityUpgrade.ItemExtract,
                EnumBlockEntityUpgrade.ItemInput
        );
    }

    public MultiBlockEntity getTeBlock() {
        return BlockBaseMachine3Entity.satellite_assembler;
    }

    public BlockTileEntity getBlock() {
        return IUItem.basemachine2.getBlock(getTeBlock());
    }

    public List<AABB> getAabbs(boolean forCollision) {
        return aabbs;
    }

    @Override
    public void init() {
        addRecipe(new ItemStack(IUItem.crafting_elements.getStack(726)), new ItemStack(IUItem.crafting_elements.getStack(729)),
                new ItemStack(IUItem.crafting_elements.getStack(746)), new ItemStack(IUItem.crafting_elements.getStack(740)),
                new ItemStack(IUItem.satellite.getItem())
        );
        addRecipe(new ItemStack(IUItem.crafting_elements.getStack(707)), new ItemStack(IUItem.crafting_elements.getStack(735)),
                new ItemStack(IUItem.crafting_elements.getStack(730)), new ItemStack(IUItem.crafting_elements.getStack(767)),
                new ItemStack(IUItem.adv_satellite.getItem())
        );
        addRecipe(new ItemStack(IUItem.crafting_elements.getStack(727)), new ItemStack(IUItem.crafting_elements.getStack(728)),
                new ItemStack(IUItem.crafting_elements.getStack(737)), new ItemStack(IUItem.crafting_elements.getStack(736)),
                new ItemStack(IUItem.imp_satellite.getItem())
        );
        addRecipe(new ItemStack(IUItem.crafting_elements.getStack(711)), new ItemStack(IUItem.crafting_elements.getStack(760)),
                new ItemStack(IUItem.crafting_elements.getStack(759)), new ItemStack(IUItem.crafting_elements.getStack(741)),
                new ItemStack(IUItem.per_satellite.getItem())
        );
    }
}
