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
import com.denfop.containermenu.ContainerMenuRocketAssembler;
import com.denfop.inventory.InventoryUpgrade;
import com.denfop.network.IUpdatableTileEvent;
import com.denfop.recipe.IInputHandler;
import com.denfop.screen.ScreenIndustrialUpgrade;
import com.denfop.screen.ScreenRocketAssembler;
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

public class BlockEntityRocketAssembler extends BlockEntityElectricMachine implements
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

    public BlockEntityRocketAssembler(BlockPos pos, BlockState state) {
        super(ModConfig.mechanismDouble("rocket_assembler_energy_storage", 800.0D), 1, 1, BlockBaseMachine3Entity.rocket_assembler,
                pos, state);
        Recipes.recipes.addInitRecipes(this);
        this.upgradeSlot = new InventoryUpgrade(this, 4);
        this.componentUpgrade = this.addComponent(new ComponentUpgradeSlots(this, upgradeSlot));
        this.componentProgress = this.addComponent(new ComponentProgress(this, 1,
                (short) 800
        ));
        this.inputSlotA = new InventoryRecipes(this, "rocketassembler", this) {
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
        this.pollutionSoil = this.addComponent(new SoilPollutionComponent(this, ModConfig.mechanismDouble("rocket_assembler_soil_pollution_amount",
                0.1D)));
        this.pollutionAir = this.addComponent(new AirPollutionComponent(this, ModConfig.mechanismDouble("rocket_assembler_air_pollution_amount",
                0.1D)));
    }

    public static void addRecipe(
            ItemStack container, ItemStack fill1, ItemStack fill2, ItemStack fill3, ItemStack fill4,
            ItemStack fill5, ItemStack output
    ) {
        final IInputHandler input = com.denfop.api.Recipes.inputFactory;
        Recipes.recipes.addRecipe(
                "rocketassembler",
                new BaseMachineRecipe(
                        new Input(
                                input.getInput(container),
                                input.getInput(container),
                                input.getInput(new ItemStack(IUItem.crafting_elements.getStack(753), 1)),
                                input.getInput(container),
                                input.getInput(container),
                                input.getInput(new ItemStack(IUItem.crafting_elements.getStack(758), 1)),
                                input.getInput(new ItemStack(IUItem.crafting_elements.getStack(747), 1)),
                                input.getInput(new ItemStack(IUItem.crafting_elements.getStack(732), 1)),
                                input.getInput(container),
                                input.getInput(container),
                                input.getInput(new ItemStack(IUItem.crafting_elements.getStack(698), 1)),
                                input.getInput(new ItemStack(IUItem.crafting_elements.getStack(733), 1)),
                                input.getInput(new ItemStack(IUItem.crafting_elements.getStack(765), 1)),
                                input.getInput(container),
                                input.getInput(container),
                                input.getInput(fill1),
                                input.getInput(fill2),
                                input.getInput(fill1),
                                input.getInput(container),
                                input.getInput(container),
                                input.getInput(fill3),
                                input.getInput(fill3),
                                input.getInput(fill3),
                                input.getInput(container),
                                input.getInput(container),
                                input.getInput(fill4),
                                input.getInput(fill4),
                                input.getInput(fill4),
                                input.getInput(container),
                                input.getInput(container),
                                input.getInput(fill5),
                                input.getInput(fill5),
                                input.getInput(fill5),
                                input.getInput(container),
                                input.getInput(fill5),
                                input.getInput(fill5),
                                input.getInput(fill5)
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
    public ContainerMenuRocketAssembler getGuiContainer(final Player var1) {
        return new ContainerMenuRocketAssembler(this, var1);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ScreenIndustrialUpgrade<ContainerMenuBase<? extends CustomWorldContainer>> getGui(Player var1, ContainerMenuBase<
            ? extends CustomWorldContainer> menu) {
        return new ScreenRocketAssembler((ContainerMenuRocketAssembler) menu);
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
        return BlockBaseMachine3Entity.rocket_assembler;
    }

    public BlockTileEntity getBlock() {
        return IUItem.basemachine2.getBlock(getTeBlock());
    }

    public List<AABB> getAabbs(boolean forCollision) {
        return aabbs;
    }

    @Override
    public void init() {
        addRecipe(new ItemStack(IUItem.crafting_elements.getStack(726)), new ItemStack(IUItem.crafting_elements.getStack(745)),
                new ItemStack(IUItem.crafting_elements.getStack(742)), new ItemStack(IUItem.crafting_elements.getStack(744)),
                new ItemStack(IUItem.crafting_elements.getStack(743)), new ItemStack(IUItem.crafting_elements.getStack(695)),
                new ItemStack(IUItem.rocket.getItem())
        );
        addRecipe(new ItemStack(IUItem.crafting_elements.getStack(707)), new ItemStack(IUItem.crafting_elements.getStack(763)),
                new ItemStack(IUItem.crafting_elements.getStack(761)), new ItemStack(IUItem.crafting_elements.getStack(764))
                , new ItemStack(IUItem.crafting_elements.getStack(762)), new ItemStack(IUItem.crafting_elements.getStack(702)),
                new ItemStack(IUItem.adv_rocket.getItem())
        );
        addRecipe(new ItemStack(IUItem.crafting_elements.getStack(727)), new ItemStack(IUItem.crafting_elements.getStack(751)),
                new ItemStack(IUItem.crafting_elements.getStack(748)), new ItemStack(IUItem.crafting_elements.getStack(750)),
                new ItemStack(IUItem.crafting_elements.getStack(749)), new ItemStack(IUItem.crafting_elements.getStack(692)),
                new ItemStack(IUItem.imp_rocket.getItem())
        );
        addRecipe(new ItemStack(IUItem.crafting_elements.getStack(711)), new ItemStack(IUItem.crafting_elements.getStack(757)),
                new ItemStack(IUItem.crafting_elements.getStack(754)), new ItemStack(IUItem.crafting_elements.getStack(756)),
                new ItemStack(IUItem.crafting_elements.getStack(755)), new ItemStack(IUItem.crafting_elements.getStack(699)),
                new ItemStack(IUItem.per_rocket.getItem())
        );
    }
}
