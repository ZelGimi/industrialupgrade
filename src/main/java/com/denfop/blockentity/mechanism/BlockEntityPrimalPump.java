package com.denfop.blockentity.mechanism;



import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.config.ModConfig;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.blockentity.base.BlockEntityElectricLiquidTankInventory;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockPrimalPumpEntity;
import com.denfop.componets.ComponentProgress;
import com.denfop.inventory.Inventory;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.PacketUpdateFieldTile;
import com.denfop.sound.EnumSound;
import com.denfop.utils.FluidHandlerFix;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

import java.io.IOException;
import java.util.List;

public class BlockEntityPrimalPump extends BlockEntityElectricLiquidTankInventory {


    public ComponentProgress componentProgress;
    private int prevAmount;

    public BlockEntityPrimalPump(BlockPos pos, BlockState state) {
        super(ModConfig.mechanismDouble("primal_pump_energy_storage", 0.0D), 1, ModConfig.mechanismInt("primal_pump_tank_capacity", 4), BlockPrimalPumpEntity.primal_pump, pos, state);
        componentProgress = this.addComponent(new ComponentProgress(this, 1, (short) 16));
        this.fluidTank.setTypeItemSlot(Inventory.TypeItemSlot.OUTPUT);
    }


    @Override
    public MultiBlockEntity getTeBlock() {
        return BlockPrimalPumpEntity.primal_pump;
    }

    @Override
    public BlockTileEntity getBlock() {
        return IUItem.primal_pump.getBlock();
    }

    @Override
    public void readContainerPacket(final CustomPacketBuffer customPacketBuffer) {
        super.readContainerPacket(customPacketBuffer);


    }

    @Override
    public void readPacket(final CustomPacketBuffer customPacketBuffer) {
        super.readPacket(customPacketBuffer);
        try {
            MachineFluidTank fluidTank1 = (MachineFluidTank) DecoderHandler.decode(customPacketBuffer);
            if (fluidTank1 != null) {
                this.fluidTank.setFluid(fluidTank1.getFluid().copy());
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void updateField(final String name, final CustomPacketBuffer is) {
        super.updateField(name, is);
        if (name.equals("fluidtank")) {
            try {
                MachineFluidTank fluidTank1 = (MachineFluidTank) DecoderHandler.decode(is);
                if (fluidTank1 != null) {
                    this.fluidTank.setFluid(fluidTank1.getFluid().copy());
                }
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

    }

    @Override
    public boolean onSneakingActivated(Player player, InteractionHand hand, Direction side, Vec3 vec3) {
        if (!this.getWorld().isClientSide() && this.fluidTank.getFluidAmount() + 1000 <= this.fluidTank.getCapacity()) {
            if (componentProgress.getProgress() < componentProgress.getMaxValue()) {
                componentProgress.addProgress(0, (short) 4);
            } else {
                if (this.operate(false)) {
                    componentProgress.setProgress((short) 0);
                }
            }
            this.setActive(true);
        } else {
            this.setActive(false);
        }
        return super.onSneakingActivated(player, hand, side, vec3);
    }

    @Override
    public boolean onActivated(Player player, InteractionHand hand, Direction side, Vec3 vec3) {
        if (!this.getWorld().isClientSide() && FluidHandlerFix.hasFluidHandler(player.getItemInHand(hand))) {

            return ModUtils.interactWithFluidHandler(player, hand,
                    fluids.getCapability(Capabilities.Fluid.BLOCK, side)
            );
        } else {

            return super.onActivated(player, hand, side, vec3);
        }
    }


    @Override
    public CustomPacketBuffer writeContainerPacket() {
        final CustomPacketBuffer packet = super.writeContainerPacket();

        return packet;
    }

    @Override
    public void addInformation(final ItemStack stack, final List<String> tooltip) {
        for (int i = 1; i < 6; i++) {
            tooltip.add(Localization.translate("primitive_pump.info" + i));
        }
    }


    public CustomPacketBuffer writePacket() {
        CustomPacketBuffer customPacketBuffer = super.writePacket();
        try {
            EncoderHandler.encode(customPacketBuffer, fluidTank);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return customPacketBuffer;
    }

    @Override
    public void updateEntityServer() {
        super.updateEntityServer();
        if (this.prevAmount != this.fluidTank.getFluidAmount()) {
            this.prevAmount = this.fluidTank.getFluidAmount();
            new PacketUpdateFieldTile(this, "fluidtank", this.fluidTank);
        }
    }

    public boolean canoperate() {
        return this.operate(true);
    }

    public boolean operate(boolean simulate) {
        boolean pumped = false;
        int y = this.pos.getY() - 1;
        for (int x = this.pos.getX() - 1; x <= this.pos.getX() + 1; x++) {
            for (int z = this.pos.getZ() - 1; z <= this.pos.getZ() + 1; z++) {
                if (this.fluidTank.getCapacity() - this.fluidTank.getFluidAmount() < FluidType.BUCKET_VOLUME) {
                    return pumped;
                }
                if (!pump(new BlockPos(x, y, z), simulate).isEmpty()) {
                    if (simulate) {
                        return true;
                    }
                    pumped = true;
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

    public void readFromNBT(CompoundTag nbttagcompound) {
        super.readFromNBT(nbttagcompound);
    }

    public CompoundTag writeToNBT(CompoundTag nbttagcompound) {
        super.writeToNBT(nbttagcompound);
        return nbttagcompound;
    }


    @Override
    public SoundEvent getSound() {
        return EnumSound.PumpOp.getSoundEvent();
    }

}
