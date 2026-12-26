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
import com.denfop.componets.AirPollutionComponent;
import com.denfop.componets.SoilPollutionComponent;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMenuTripleSolidMixer;
import com.denfop.inventory.InventoryUpgrade;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.IUpdatableTileEvent;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.recipe.IInputHandler;
import com.denfop.recipe.IInputItemStack;
import com.denfop.screen.ScreenIndustrialUpgrade;
import com.denfop.screen.ScreenTripleSolidMixer;
import com.denfop.sound.EnumSound;
import com.denfop.utils.Keyboard;
import com.denfop.utils.Localization;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.io.IOException;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class BlockEntityTripleSolidMixer extends BlockEntityElectricMachine implements
        BlockEntityUpgrade, IUpdateTick, IUpdatableTileEvent, IHasRecipe {
    public final InventoryUpgrade upgradeSlot;
    public final InventoryRecipes inputSlotA;
    public final double defaultEnergyConsume;
    public final int defaultOperationLength;
    public final int defaultTier;
    public final double defaultEnergyStorage;
    public MachineRecipe output;
    public double energyConsume;
    public int operationLength;
    public int operationsPerTick;
    public double guiProgress;
    protected short progress;
    private List<BaseMachineRecipe> loadedItemRecipes;

    public BlockEntityTripleSolidMixer(BlockPos pos, BlockState state) {
        super(ModConfig.mechanismDouble("triple_solid_mixer_energy_storage", 200.0D), 1, 2, BlockBaseMachine3Entity.triple_solid_mixer,
                pos, state);
        Recipes.recipes.addInitRecipes(this);

        this.progress = 0;
        this.defaultEnergyConsume = this.energyConsume = ModConfig.mechanismInt("triple_solid_mixer_energy_use",
                1);
        this.defaultOperationLength = this.operationLength = 200;
        this.defaultTier = 1;
        this.defaultEnergyStorage = ModConfig.mechanismDouble("triple_solid_mixer_energy_storage", 200.0D);
        this.inputSlotA = new InventoryRecipes(this, "triple_solid_mixer", this);
        this.upgradeSlot = new InventoryUpgrade(this, 4);
        this.addComponent(new SoilPollutionComponent(this, ModConfig.mechanismDouble("triple_solid_mixer_soil_pollution_amount",
                0.1D)));
        this.addComponent(new AirPollutionComponent(this, ModConfig.mechanismDouble("triple_solid_mixer_air_pollution_amount",
                0.1D)));
    }

    public static void addRecipe(
            ItemStack container, ItemStack container1, ItemStack container2, ItemStack output,
            ItemStack output1
    ) {
        final IInputHandler input = com.denfop.api.Recipes.inputFactory;
        Recipes.recipes.addRecipe(
                "triple_solid_mixer",
                new BaseMachineRecipe(
                        new Input(input.getInput(container), input.getInput(container1), input.getInput(container2)),
                        new RecipeOutput(null, output, output1)
                )
        );
    }

    public static void addRecipe(
            ItemStack container, ItemStack container1, IInputItemStack container2, ItemStack output,
            ItemStack output1
    ) {
        final IInputHandler input = com.denfop.api.Recipes.inputFactory;
        Recipes.recipes.addRecipe(
                "triple_solid_mixer",
                new BaseMachineRecipe(
                        new Input(input.getInput(container), input.getInput(container1), input.getInput(container2)),
                        new RecipeOutput(null, output, output1)
                )
        );
    }

    public void addInformation(ItemStack stack, List<String> tooltip) {
        if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
            tooltip.add(Localization.translate("press.lshift"));
        }
        if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
            tooltip.add(Localization.translate("iu.machines_work_energy") + 1 + Localization.translate(
                    "iu.machines_work_energy_type_eu"));
            tooltip.add(Localization.translate("iu.machines_work_length") + 100);
        }
        super.addInformation(stack, tooltip);
    }

    @Override
    public SoundEvent getSound() {
        return EnumSound.solid_mixer.getSoundEvent();
    }

    public ContainerMenuTripleSolidMixer getGuiContainer(final Player var1) {
        return new ContainerMenuTripleSolidMixer(var1, this);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ScreenIndustrialUpgrade<ContainerMenuBase<? extends CustomWorldContainer>> getGui(Player var1, ContainerMenuBase<
            ? extends CustomWorldContainer> menu) {
        return new ScreenTripleSolidMixer((ContainerMenuTripleSolidMixer) menu);
    }

    @Override
    public void init() {
        addRecipe(new ItemStack(IUItem.iudust.getStack(66), 2), new ItemStack(IUItem.iudust.getStack(60), 6),
                Recipes.inputFactory.getInput("forge:dusts/coal", 10),
                new ItemStack(IUItem.iudust.getStack(71), 6),
                new ItemStack(IUItem.white_phosphorus.getItem())
        );

        addRecipe(
                new ItemStack(IUItem.nuclear_res.getStack(21), 1),
                new ItemStack(IUItem.iudust.getStack(55), 3),
                new ItemStack(IUItem.iudust.getStack(62), 1),
                new ItemStack(IUItem.crushed.getStack(24), 1),
                IUItem.stoneDust
        );
        addRecipe(
                new ItemStack(IUItem.iudust.getStack(33), 2),
                new ItemStack(IUItem.iudust.getStack(58), 1),
                new ItemStack(IUItem.crafting_elements.getStack(499), 3),
                new ItemStack(IUItem.graphene.getItem()),
                new ItemStack(IUItem.iudust.getStack(31), 1)
        );
    }

    @Override
    public BlockTileEntity getBlock() {
        return IUItem.basemachine2.getBlock(getTeBlock());
    }

    @Override
    public MultiBlockEntity getTeBlock() {
        return BlockBaseMachine3Entity.triple_solid_mixer;
    }

    @Override
    public void onUpdate() {
    }

    public void onLoaded() {
        super.onLoaded();
        if (!level.isClientSide) {
            setOverclockRates();
            inputSlotA.load();
            this.loadedItemRecipes = this.inputSlotA.getRecipe_list();
            this.getOutput();
        }
    }

    public void readFromNBT(CompoundTag nbttagcompound) {
        super.readFromNBT(nbttagcompound);
        this.progress = nbttagcompound.getShort("progress");
    }

    public CompoundTag writeToNBT(CompoundTag nbttagcompound) {
        super.writeToNBT(nbttagcompound);
        nbttagcompound.putShort("progress", this.progress);
        return nbttagcompound;
    }

    @Override
    public void readContainerPacket(final CustomPacketBuffer customPacketBuffer) {
        super.readContainerPacket(customPacketBuffer);
        try {
            guiProgress = (double) DecoderHandler.decode(customPacketBuffer);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public CustomPacketBuffer writeContainerPacket() {
        final CustomPacketBuffer packet = super.writeContainerPacket();
        try {
            EncoderHandler.encode(packet, guiProgress);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return packet;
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

    public void updateEntityServer() {
        super.updateEntityServer();
        var currentItemRecipes = this.inputSlotA.getRecipe_list();
        if (this.loadedItemRecipes != currentItemRecipes) {
            this.loadedItemRecipes = currentItemRecipes;
            this.progress = 0;
            this.guiProgress = 0;
            this.getOutput();
        }
        if (this.output != null && !this.inputSlotA.isEmpty() && this.inputSlotA.continue_process(this.output)
                && this.outputSlot.canAdd(
                this.output.getRecipe().getOutput().items) && this.energy.canUseEnergy(energyConsume)) {
            if (!this.getActive()) {
                setActive(true);
            }
            if (this.progress == 0) {
                initiate(0);
            }
            this.progress = (short)(this.progress + 1);
            this.energy.useEnergy(energyConsume);
            double k = this.progress;

            this.guiProgress = (k / this.operationLength);
            if (this.progress >= this.operationLength) {
                this.guiProgress = 0;
                operate();
                this.progress = 0;
                initiate(2);
            }
        } else {
            if (this.progress != 0 && getActive()) {
                initiate(0);
            }
            if (this.output == null) {
                this.progress = 0;
                guiProgress = 0;
            }
            if (this.getActive()) {
                setActive(false);
            }
        }
        if (this.upgradeSlot.tickNoMark()) {
            setOverclockRates();
        }
    }

    public void setOverclockRates() {
        this.operationsPerTick = this.upgradeSlot.getOperationsPerTick(this.defaultOperationLength);
        this.operationLength = this.upgradeSlot.getOperationLength(this.defaultOperationLength);
        this.energyConsume = this.upgradeSlot.getEnergyDemand(this.defaultEnergyConsume);
        int tier = this.upgradeSlot.getTier(this.defaultTier);
        this.energy.setSinkTier(tier);
        this.energy.setCapacity(this.upgradeSlot.getEnergyStorage(
                this.defaultEnergyStorage
        ));
        if (this.operationLength < 1) {
            this.operationLength = 1;
        }
    }

    public void operate() {
        for (int i = 0; i < 1; i++) {
            operateOnce();

            this.getOutput();
            if (this.output == null) {
                break;
            }
        }
    }

    public void operateOnce() {
        this.inputSlotA.consume();
        this.outputSlot.addWithoutIgnoring(this.output.getRecipe().getOutput().items, false);
    }

    @Override
    public Set<EnumBlockEntityUpgrade> getUpgradableProperties() {
        return EnumSet.of(
                EnumBlockEntityUpgrade.Processing,
                EnumBlockEntityUpgrade.Transformer,
                EnumBlockEntityUpgrade.EnergyStorage,
                EnumBlockEntityUpgrade.ItemInput,
                EnumBlockEntityUpgrade.ItemExtract
        );
    }

    public double getProgress() {
        return this.guiProgress;
    }
}
