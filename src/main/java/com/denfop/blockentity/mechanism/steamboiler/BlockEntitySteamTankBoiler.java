package com.denfop.blockentity.mechanism.steamboiler;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.multiblock.IMainMultiBlock;
import com.denfop.blockentity.mechanism.multiblocks.base.BlockEntityMultiBlockElement;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.FluidName;
import com.denfop.blocks.mechanism.BlockSteamBoilerEntity;
import com.denfop.componets.ComponentSteamEnergy;
import com.denfop.componets.Fluids;
import com.denfop.inventory.Inventory;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.network.packet.PacketUpdateFieldTile;
import com.denfop.utils.FluidHandlerFix;
import com.denfop.utils.ModUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;

import java.io.IOException;

public class BlockEntitySteamTankBoiler extends BlockEntityMultiBlockElement implements ITank {

    private final Fluids fluids;
    private final Fluids.InternalFluidTank tank;
    private final ComponentSteamEnergy steam;
    private int amount;

    public BlockEntitySteamTankBoiler(BlockPos pos, BlockState state) {
        super(BlockSteamBoilerEntity.steam_boiler_tank, pos, state);
        this.fluids = this.addComponent(new Fluids(this));
        this.tank = this.fluids.addTank("tank", 4000);
        this.steam = this.addComponent(ComponentSteamEnergy.asBasicSource(this, 4000));
        this.steam.setFluidTank(tank);
        this.steam.setBoilerManaged();
    }

    public void updateField(String name, CustomPacketBuffer is) {

        if (name.equals("fluidTank")) {
            try {
                this.tank.setFluid(((MachineFluidTank) DecoderHandler.decode(is)).getFluid());
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        super.updateField(name, is);
    }

    @Override
    public void readPacket(final CustomPacketBuffer customPacketBuffer) {
        super.readPacket(customPacketBuffer);
        try {
            this.tank.setFluid(((MachineFluidTank) DecoderHandler.decode(customPacketBuffer)).getFluid());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public CustomPacketBuffer writePacket() {

        CustomPacketBuffer customPacketBuffer = super.writePacket();
        try {
            EncoderHandler.encode(customPacketBuffer, tank);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return customPacketBuffer;
    }

    @Override
    public void onLoaded() {
        super.onLoaded();
        if (!this.getWorld().isClientSide()) {
            new PacketUpdateFieldTile(this, "fluidTank", tank);

        }
    }

    @Override
    public CompoundTag writeToNBT(CompoundTag nbt) {
        if (level != null && !level.isClientSide()) {
            steam.syncBoilerTank();
        }
        return super.writeToNBT(nbt);
    }

    @Override
    public void updateEntityServer() {
        super.updateEntityServer();
        if (amount != tank.getFluidAmount()) {
            amount = tank.getFluidAmount();
            setChanged();
            new PacketUpdateFieldTile(this, "fluidTank", tank);
        }

    }

    @Override
    public boolean onActivated(Player player, InteractionHand hand, Direction side, Vec3 vec3) {
        if (!this.getWorld().isClientSide() && FluidHandlerFix.hasFluidHandler(player.getItemInHand(hand))) {

            return ModUtils.interactWithFluidHandler(player, hand,
                    this.getComp(Fluids.class).getCapability(Capabilities.Fluid.BLOCK, side)
            );
        }
        return super.onActivated(player, hand, side, vec3);
    }


    @Override
    public Fluids.InternalFluidTank getTank() {
        return this.tank;
    }

    @Override
    public void setSteam() {
        if (!tank.getFluid().isEmpty() && tank.getFluid().getFluid() != FluidName.fluidsteam.getInstance().get()) {
            if (steam.loaded) {
                steam.onUnloaded();
            }
            if (!tank.isOutput() || tank.isInput()) {
                tank.setTypeItemSlot(Inventory.TypeItemSlot.OUTPUT);
            }
            return;
        }
        tank.setTypeItemSlot(Inventory.TypeItemSlot.NONE);
        steam.activateBoilerOutput();
    }

    @Override
    public MultiBlockEntity getTeBlock() {
        return BlockSteamBoilerEntity.steam_boiler_tank;
    }

    @Override
    public BlockTileEntity getBlock() {
        return IUItem.steam_boiler.getBlock(getTeBlock());
    }

    @Override
    public ComponentSteamEnergy getSteam() {
        return steam;
    }

    @Override
    public void setUnloaded() {
        this.steam.onUnloaded();
    }

    @Override
    public void setMainMultiElement(final IMainMultiBlock main) {
        super.setMainMultiElement(main);
        if (main == null && steam != null) {
            steam.onUnloaded();

        }
    }

}
