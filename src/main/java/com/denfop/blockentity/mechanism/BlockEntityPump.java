package com.denfop.blockentity.mechanism;


import com.denfop.config.ModConfig;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.api.recipe.InventoryOutput;
import com.denfop.api.upgrades.IUpgradableBlock;
import com.denfop.api.upgrades.UpgradableProperty;
import com.denfop.api.widget.IType;
import com.denfop.blockentity.base.BlockEntityElectricLiquidTankInventory;
import com.denfop.componets.ComponentProgress;
import com.denfop.componets.EnumTypeStyle;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMenuPump;
import com.denfop.inventory.Inventory;
import com.denfop.inventory.InventoryFluid;
import com.denfop.inventory.InventoryUpgrade;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.screen.ScreenPump;
import com.denfop.sound.EnumSound;
import com.denfop.utils.Keyboard;
import com.denfop.utils.Localization;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class BlockEntityPump extends BlockEntityElectricLiquidTankInventory implements IUpgradableBlock, IType {

    public final int defaultTier;
    public final double defaultEnergyStorage;
    public final double defaultEnergyConsume;
    public final int defaultOperationLength;
    public final InventoryFluid containerSlot;
    public final InventoryOutput outputSlot;
    public final InventoryUpgrade upgradeSlot;
    public double energyConsume;
    public int operationsPerTick;
    public int operationLength;
    public ComponentProgress componentProgress;

    public BlockEntityPump(int size, int operationLength, MultiBlockEntity block, BlockPos pos, BlockState state) {
        super(ModConfig.mechanismDouble("pump_energy_storage", 20.0D), 1, size, block, pos, state);
        this.containerSlot = new InventoryFluid(
                this,
                Inventory.TypeItemSlot.INPUT,
                1,
                InventoryFluid.TypeFluidSlot.OUTPUT
        );
        this.outputSlot = new InventoryOutput(this, 1);
        this.upgradeSlot = new InventoryUpgrade(this, 4);
        this.defaultEnergyConsume = this.energyConsume = ModConfig.mechanismInt("pump_energy_use", 1);
        this.defaultOperationLength = this.operationLength = operationLength;
        this.defaultTier = 1;
        this.defaultEnergyStorage = this.operationLength;
        componentProgress = this.addComponent(new ComponentProgress(this, 1, (short) operationLength));

        this.fluidTank.setTypeItemSlot(Inventory.TypeItemSlot.OUTPUT);
    }

    private static int applyModifier(int base, int extra, double multiplier) {
        double ret = (double) Math.round(((double) base + (double) extra) * multiplier);
        return ret > 2.147483647E9D ? 2147483647 : (int) ret;
    }

    private static double applyModifier(double base, double extra, double multiplier) {
        return (double) Math.round((base + extra) * multiplier);
    }

    @Override
    public void readContainerPacket(final CustomPacketBuffer customPacketBuffer) {
        super.readContainerPacket(customPacketBuffer);


    }

    @Override
    public CustomPacketBuffer writeContainerPacket() {
        final CustomPacketBuffer packet = super.writeContainerPacket();

        return packet;
    }

    public void addInformation(ItemStack stack, List<String> tooltip) {
        if (!Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
            tooltip.add(Localization.translate("press.lshift"));
        }
        if (Keyboard.isKeyDown(Keyboard.KEY_LSHIFT)) {
            tooltip.add(Localization.translate("iu.machines_work_energy") + this.defaultEnergyConsume + Localization.translate(
                    "iu.machines_work_energy_type_eu"));
            tooltip.add(Localization.translate("iu.machines_work_length") + this.defaultOperationLength);
        }
        super.addInformation(stack, tooltip);

    }


    public void updateEntityServer() {
        super.updateEntityServer();
        if (this.energy.canUseEnergy((this.energyConsume))) {

            if (componentProgress.getProgress() < componentProgress.getMaxValue()) {
                componentProgress.addProgress(0);
                this.energy.useEnergy(energyConsume);
            } else {
                if (this.operate(false)) {
                    componentProgress.setProgress((short) 0);
                }
            }
        }

        this.containerSlot.processFromTank(this.fluidTank, this.outputSlot);


        if (this.upgradeSlot.tickNoMark()) {
            setUpgradestat();
        }


    }


    public boolean canoperate() {
        return this.operate(true);
    }

    public boolean operate(boolean simulate) {
        boolean pumped = false;
        for (int x = this.pos.getX() - 5; x <= this.pos.getX() + 5; x++) {
            for (int z = this.pos.getZ() - 5; z <= this.pos.getZ() + 5; z++) {
                for (int y = this.pos.getY() - 5; y <= this.pos.getY() + 5; y++) {
                    for (Direction direction : Direction.values()) {
                        if (this.fluidTank.getCapacity() - this.fluidTank.getFluidAmount() < FluidType.BUCKET_VOLUME) {
                            return pumped;
                        }
                        BlockPos source = new BlockPos(x + direction.getStepX(), y + direction.getStepY(),
                                z + direction.getStepZ());
                        if (!pump(source, simulate).isEmpty()) {
                            if (simulate) {
                                return true;
                            }
                            pumped = true;
                        }
                    }
                }
            }
        }
        return pumped;
    }

    public FluidStack pump(BlockPos pos, boolean simulate) {
        return pumpSource(pos, simulate);
    }


    public void onLoaded() {
        super.onLoaded();
        if (!getWorld().isClientSide()) {
            this.setUpgradestat();
        }

    }


    public void setUpgradestat() {
        double previousProgress = componentProgress.getBar();
        double stackOpLen = ((double) this.defaultOperationLength + (double) this.upgradeSlot.extraProcessTime) * 64.0D * this.upgradeSlot.processTimeMultiplier;
        this.operationsPerTick = (int) Math.min(Math.ceil(64.0D / stackOpLen), 2.147483647E9D);
        this.operationLength = (int) Math.round(stackOpLen * (double) this.operationsPerTick / 64.0D);
        this.energyConsume = applyModifier(this.defaultEnergyConsume, this.upgradeSlot.extraEnergyDemand, 1);
        this.energy.setSinkTier(applyModifier(this.defaultTier, this.upgradeSlot.extraTier, 1.0D));
        this.energy.setCapacity(applyModifier(
                this.defaultEnergyStorage,
                this.upgradeSlot.extraEnergyStorage + this.operationLength * this.energyConsume,
                this.upgradeSlot.energyStorageMultiplier
        ));
        if (this.operationLength < 1) {
            this.operationLength = 1;
        }
        componentProgress.setMaxValue((short) operationLength);
        componentProgress.setProgress((short) ((int) Math.floor(previousProgress * (double) this.operationLength + 0.1D)));

    }

    public double getEnergy() {
        return this.energy.getEnergy();
    }

    public boolean useEnergy(double amount) {
        if (this.energy.canUseEnergy(amount)) {
            this.energy.useEnergy(amount);
            return true;
        } else {
            return false;
        }
    }


    public ContainerMenuPump getGuiContainer(Player entityPlayer) {
        return new ContainerMenuPump(entityPlayer, this);
    }

    public CustomWorldContainer.MenuScreen getGui(Player entityPlayer, ContainerMenuBase<? extends CustomWorldContainer> isAdmin) {
        return new ScreenPump((ContainerMenuPump) isAdmin);
    }


    public Set<UpgradableProperty> getUpgradableProperties() {
        return EnumSet.of(
                UpgradableProperty.Processing,
                UpgradableProperty.Transformer,
                UpgradableProperty.EnergyStorage,
                UpgradableProperty.FluidExtract
        );
    }


    @Override
    public EnumTypeStyle getStyle() {
        return null;
    }

    @Override
    public SoundEvent getSound() {
        return EnumSound.PumpOp.getSoundEvent();
    }

}
