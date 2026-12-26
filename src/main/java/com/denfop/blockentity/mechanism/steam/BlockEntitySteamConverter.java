package com.denfop.blockentity.mechanism.steam;



import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.config.ModConfig;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.container.CustomWorldContainer;
import com.denfop.blockentity.base.BlockEntityElectricMachine;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.FluidName;
import com.denfop.blocks.mechanism.BlockBaseMachine3Entity;
import com.denfop.componets.ComponentSteamEnergy;
import com.denfop.componets.Fluids;
import com.denfop.containermenu.ContainerMenuBase;
import com.denfop.containermenu.ContainerMenuSteamConverter;
import com.denfop.inventory.Inventory;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.IUpdatableTileEvent;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.screen.ScreenSteamConverter;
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
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;

import java.io.IOException;
import java.util.List;

public class BlockEntitySteamConverter extends BlockEntityElectricMachine implements IUpdatableTileEvent {


    public final Fluids.InternalFluidTank fluidTank1;
    private final ComponentSteamEnergy steam;
    public MachineFluidTank fluidTank;
    public Fluids fluids;
    public boolean work = true;

    public BlockEntitySteamConverter(BlockPos pos, BlockState state) {
        super(ModConfig.mechanismDouble("steam_converter_energy_storage", 0.0D), 0, 1, BlockBaseMachine3Entity.steam_converter, pos, state);


        this.fluids = this.addComponent(new Fluids(this));
        this.fluidTank = this.fluids.addTank("fluidTank", 4000, Inventory.TypeItemSlot.INPUT, Fluids.fluidPredicate(
                Fluids.WATER
        ));
        this.fluidTank1 = this.fluids.addTank("fluidTank1", 4000, Inventory.TypeItemSlot.OUTPUT, Fluids.fluidPredicate(
                FluidName.fluidsteam.getInstance().get()
        ));
        this.steam = this.addComponent(ComponentSteamEnergy.asBasicSource(this, 4000));
        this.steam.setFluidTank(fluidTank1);

    }

    @Override
    public void addInformation(final ItemStack stack, final List<String> tooltip) {
        tooltip.add(Localization.translate("iu.steam_info"));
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
    public void onNeighborChange(final BlockState neighbor, final BlockPos neighborPos) {
        super.onNeighborChange(neighbor, neighborPos);
        if (work) {
            if (this.pos.below().distSqr(neighborPos) == 0) {
                FluidState blockState = level.getFluidState(this.pos.below());
                if (blockState.getType() != net.minecraft.world.level.material.Fluids.EMPTY) {
                    this.work = blockState.getType().isSame(Fluids.LAVA);
                } else {
                    work = false;
                }
            }
        } else {
            if (this.pos.below().distSqr(neighborPos) == 0) {
                FluidState blockState = level.getFluidState(this.pos.below());
                if (blockState.getType() != net.minecraft.world.level.material.Fluids.EMPTY) {
                    this.work = blockState.getType().isSame(Fluids.LAVA);
                } else {
                    work = false;
                }
            }
        }
    }

    @Override
    public void readContainerPacket(final CustomPacketBuffer customPacketBuffer) {
        super.readContainerPacket(customPacketBuffer);

        try {
            MachineFluidTank fluidTank1 = (MachineFluidTank) DecoderHandler.decode(customPacketBuffer);
            if (fluidTank1 != null) {
                this.fluidTank.setFluid(fluidTank1.getFluid().copy());
            }
            MachineFluidTank fluidTank2 = (MachineFluidTank) DecoderHandler.decode(customPacketBuffer);
            if (fluidTank2 != null) {
                this.fluidTank1.setFluid(fluidTank2.getFluid().copy());
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }


    }

    @Override
    public MultiBlockEntity getTeBlock() {
        return BlockBaseMachine3Entity.steam_converter;
    }

    @Override
    public BlockTileEntity getBlock() {
        return IUItem.basemachine2.getBlock(getTeBlock());
    }

    @Override
    public CustomPacketBuffer writeContainerPacket() {
        final CustomPacketBuffer packet = super.writeContainerPacket();
        try {
            EncoderHandler.encode(packet, fluidTank);
            EncoderHandler.encode(packet, fluidTank1);
            ;

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return packet;
    }

    @Override
    public void onLoaded() {
        super.onLoaded();
        if (!this.getWorld().isClientSide()) {

            FluidState blockState = level.getFluidState(this.pos.below());
            if (blockState.getType() != net.minecraft.world.level.material.Fluids.EMPTY) {
                this.work = blockState.getType().isSame(Fluids.LAVA);
            } else {
                work = false;
            }

        }
    }

    @Override
    public void updateTileServer(final Player entityPlayer, final double i) {

    }


    public void readFromNBT(CompoundTag nbttagcompound) {
        super.readFromNBT(nbttagcompound);
    }

    public CompoundTag writeToNBT(CompoundTag nbttagcompound) {
        super.writeToNBT(nbttagcompound);
        return nbttagcompound;

    }


    public void updateEntityServer() {
        super.updateEntityServer();
        if (this.work) {
            for (int i = 0; i < ComponentSteamEnergy.speedGeneration; i++)
                if (this.getWorld().getGameTime() % 1 == 0) {
                    if (!this.fluidTank.getFluid().isEmpty() && this.fluidTank.getFluid().getAmount() >= 2 && this.steam.getEnergy() + 2 <= this.steam.getCapacity()) {
                        this.steam.addEnergy(2);
                        this.fluidTank.extract(2);
                        this.setActive(true);
                    } else {
                        setActive(false);
                    }
                }
        } else {
            setActive(false);
        }
    }


    public MachineFluidTank getFluidTank() {
        return this.fluidTank;
    }


    @Override
    public ContainerMenuSteamConverter getGuiContainer(final Player entityPlayer) {
        return new ContainerMenuSteamConverter(entityPlayer, this);
    }

    @Override
    public CustomWorldContainer.MenuScreen getGui(Player var1, ContainerMenuBase<? extends CustomWorldContainer> menu) {
        return new ScreenSteamConverter((ContainerMenuSteamConverter) menu);
    }


    @Override
    public SoundEvent getSound() {
        return null;
    }

}
