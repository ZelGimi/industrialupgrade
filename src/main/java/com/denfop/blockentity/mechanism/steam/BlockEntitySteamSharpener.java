package com.denfop.blockentity.mechanism.steam;

import com.denfop.config.ModConfig;
import com.denfop.IUItem;
import com.denfop.api.Recipes;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.api.recipe.*;
import com.denfop.blockentity.base.BlockEntityElectricMachine;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.FluidName;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.componets.ComponentSteamEnergy;
import com.denfop.componets.Fluids;
import com.denfop.componets.PressureComponent;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMenuSteamSharpener;
import com.denfop.inventory.Inventory;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.IUpdatableTileEvent;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.recipe.IInputHandler;
import com.denfop.screen.ScreenIndustrialUpgrade;
import com.denfop.screen.ScreenSteamSharpener;
import com.denfop.sound.EnumSound;
import com.denfop.utils.Keyboard;
import com.denfop.utils.Localization;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.io.IOException;
import java.util.List;

public class BlockEntitySteamSharpener extends BlockEntityElectricMachine implements
        IUpdateTick, IUpdatableTileEvent, IHasRecipe {
    public final InventoryRecipes inputSlotA;
    public final PressureComponent pressure;
    public final ComponentSteamEnergy steam;
    public final double defaultEnergyConsume;
    public final int defaultOperationLength;
    public final int defaultTier;
    public final double defaultEnergyStorage;
    private final Fluids fluids;
    private final Fluids.InternalFluidTank fluidTank;
    public MachineRecipe output;
    public double energyConsume;
    public int operationLength;
    public int operationsPerTick;
    public double guiProgress;
    protected short progress;

    public BlockEntitySteamSharpener(BlockPos pos, BlockState state) {
        super(ModConfig.mechanismDouble("steam_sharpener_energy_storage", 0.0D), 1, 1, BlockBaseMachine3Entity.steam_sharpener,
                pos, state);
        Recipes.recipes.addInitRecipes(this);

        this.progress = 0;
        this.defaultEnergyConsume = this.energyConsume = ModConfig.mechanismInt("steam_sharpener_energy_use",
                1);
        this.defaultOperationLength = this.operationLength = 200;
        this.defaultTier = 1;
        this.defaultEnergyStorage = 100;
        fluids = this.addComponent(new Fluids(this));
        this.inputSlotA = new InventoryRecipes(this, "sharpener", this);

        this.pressure = this.addComponent(PressureComponent.asBasicSink(this, 1));
        this.fluidTank = fluids.addTank("fluidTank6", 4000, Inventory.TypeItemSlot.INPUT, Fluids.fluidPredicate(
                FluidName.fluidsteam.getInstance().get()
        ));
        this.steam = this.addComponent(ComponentSteamEnergy.asBasicSink(this, 4000));
        this.steam.setFluidTank(fluidTank);
    }

    public static void addRecipe(ItemStack container, ItemStack output) {
        final IInputHandler input = com.denfop.api.Recipes.inputFactory;
        Recipes.recipes.addRecipe(
                "sharpener",
                new BaseMachineRecipe(
                        new Input(input.getInput(container)),
                        new RecipeOutput(null, output)
                )
        );
    }

    @Override
    public SoundEvent getSound() {
        return EnumSound.steam.getSoundEvent();
    }

    public void addInformation(ItemStack stack, List<String> tooltip) {
        if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
            tooltip.add(Localization.translate("press.lshift"));
        }
        if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
        }
        super.addInformation(stack, tooltip);
    }

    public ContainerMenuSteamSharpener getGuiContainer(final Player var1) {
        return new ContainerMenuSteamSharpener(var1, this);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ScreenIndustrialUpgrade<ContainerMenuBase<? extends CustomWorldContainer>> getGui(Player var1, ContainerMenuBase<
            ? extends CustomWorldContainer> menu) {
        return new ScreenSteamSharpener((ContainerMenuSteamSharpener) menu);
    }

    @Override
    public void init() {
        addRecipe(new ItemStack(IUItem.crafting_elements.getStack(502)), new ItemStack(IUItem.iuingot.getStack(23)));
        addRecipe(new ItemStack(IUItem.crafting_elements.getStack(503)), new ItemStack(IUItem.crafting_elements.getStack(504)));
        addRecipe(IUItem.sulfurDust, new ItemStack(IUItem.crafting_elements.getStack(476)));
        final IInputHandler input = com.denfop.api.Recipes.inputFactory;
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(0)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(0)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(1)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(1)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(2)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(2)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(3)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(3)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(4)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(6)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(5)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(7)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(6)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(8)))
        ));

        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(7)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(9)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(8)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(10)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(9)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(11)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(10)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(12)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(10)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(12)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(11)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(14)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(12)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(15)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(13)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(16)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(14)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(17)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(15)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(18)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(16)))),
                new RecipeOutput(null, new ItemStack(Items.COPPER_INGOT))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(17)))),
                new RecipeOutput(null, new ItemStack(Items.GOLD_INGOT, 1))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(18)))),
                new RecipeOutput(null, new ItemStack(Items.IRON_INGOT, 1))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(19)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(22)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(20)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(24)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(22)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(25)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(23)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(26)))
        ));
        Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(24)))),
                new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(27)))
        ));
        for (int i = 25; i < 40; i++) {
            Recipes.recipes.addRecipe("sharpener", new BaseMachineRecipe(
                    new Input(input.getInput(new ItemStack(IUItem.rawIngot.getStack(i)))),
                    new RecipeOutput(null, new ItemStack(IUItem.iuingot.getStack(i + 3)))
            ));
        }
    }

    @Override
    public BlockTileEntity getBlock() {
        return IUItem.basemachine2.getBlock(getTeBlock());
    }

    @Override
    public MultiBlockEntity getTeBlock() {
        return BlockBaseMachine3Entity.steam_sharpener;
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

        if (this.output != null && !this.inputSlotA.isEmpty() && this.outputSlot.canAdd(this.output
                .getRecipe()
                .getOutput().items) && this.inputSlotA.continue_process(this.output) && this.steam.canUseEnergy(energyConsume)
                && this.pressure.getEnergy() == 1) {
            if (!this.getActive()) {
                setActive(true);
            }
            if (this.progress == 0) {
                initiate(0);
            }
            this.progress = (short)(this.progress + 1);
            this.steam.useEnergy(energyConsume);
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
        this.outputSlot.addAll(this.output.getRecipe().getOutput().items);
    }

    public double getProgress() {
        return this.guiProgress;
    }
}
