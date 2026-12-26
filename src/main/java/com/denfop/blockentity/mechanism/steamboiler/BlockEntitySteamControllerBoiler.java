package com.denfop.blockentity.mechanism.steamboiler;

import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.blockentity.mechanism.multiblocks.base.BlockEntityMultiBlockBase;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.FluidName;
import com.denfop.blocks.mechanism.BlockSteamBoilerEntity;
import com.denfop.componets.Fluids;
import com.denfop.inventory.Inventory;
import com.denfop.register.InitMultiBlockSystem;
import com.denfop.utils.Localization;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;

public class BlockEntitySteamControllerBoiler extends BlockEntityMultiBlockBase implements IController {

    ITank waterTank;
    ITank steamTank;

    IHeater heater;

    IExchanger exchanger;

    public BlockEntitySteamControllerBoiler(BlockPos pos, BlockState state) {
        super(InitMultiBlockSystem.SteamBoilerMultiBlock, BlockSteamBoilerEntity.steam_boiler_controller, pos, state);
    }

    @Override
    public void addInformation(ItemStack stack, List<String> tooltip) {
        super.addInformation(stack, tooltip);
        tooltip.add(Localization.translate("iu.steam_boiler.info"));
    }

    @Override
    public void updateEntityServer() {
        super.updateEntityServer();
        if (!isFull() || heater == null || exchanger == null || waterTank == steamTank
                || !isCurrentTank(waterTank) || !isCurrentTank(steamTank)) {
            setActive(false);
            return;
        }

        updateWaterAccess();
        var steam = steamTank.getTank().getFluid();
        if (!steamTank.getSteam().loaded || !steam.isEmpty() && steam.getFluid() != FluidName.fluidsteam.getInstance().get()) {
            steamTank.setSteam();
        }
        setActive(heater.isWork() && exchanger.isWork() && steamTank.getSteam().boilWater(waterTank.getTank()));
    }

    private boolean isCurrentTank(ITank tank) {
        return tank instanceof BlockEntity block && !block.isRemoved()
                && isChunkLoaded(level, block.getBlockPos())
                && level.getBlockEntity(block.getBlockPos()) == block;
    }

    private void updateWaterAccess() {
        var tank = waterTank.getTank();
        boolean incompatible = !tank.getFluid().isEmpty() && tank.getFluid().getFluid() != Fluids.WATER;
        if (tank.isOutput() != incompatible || tank.isInput() == incompatible) {
            tank.setTypeItemSlot(incompatible ? Inventory.TypeItemSlot.OUTPUT : Inventory.TypeItemSlot.INPUT);
        }
    }

    @Override
    public MultiBlockEntity getTeBlock() {
        return BlockSteamBoilerEntity.steam_boiler_controller;
    }

    @Override
    public BlockTileEntity getBlock() {
        return IUItem.steam_boiler.getBlock(getTeBlock());
    }

    @Override
    public void updateTileServer(final Player var1, final double var2) {

    }

    @Override
    public void setFull(final boolean full) {
        super.setFull(full);
        if (!full) {
            if (steamTank != null) {
                this.steamTank.setMainMultiElement(null);
                this.steamTank.getTank().setAcceptedFluids(Fluids.fluidPredicate());
                this.steamTank.getTank().setTypeItemSlot(Inventory.TypeItemSlot.NONE);
                this.steamTank = null;
            }
            if (waterTank != null) {
                this.waterTank.setMainMultiElement(null);
                this.waterTank.setUnloaded();
                this.waterTank.getTank().setAcceptedFluids(Fluids.fluidPredicate());
                this.waterTank.getTank().setTypeItemSlot(Inventory.TypeItemSlot.NONE);
                this.waterTank = null;
            }
            this.exchanger = null;
            this.heater = null;
        }


    }

    @Override
    public void updateAfterAssembly() {
        List<BlockPos> pos1 = this
                .getMultiBlockStucture()
                .getPosFromClass(this.getFacing(), this.getBlockPos(),
                        IExchanger.class
                );
        this.exchanger = (IExchanger) this.getWorld().getBlockEntity(pos1.get(0));


        pos1 = this
                .getMultiBlockStucture()
                .getPosFromClass(this.getFacing(), this.getBlockPos(),
                        IHeater.class
                );
        this.heater = (IHeater) this.getWorld().getBlockEntity(pos1.get(0));

        pos1 = this
                .getMultiBlockStucture()
                .getPosFromClass(this.getFacing(), this.getBlockPos(),
                        ITank.class
                );
        this.waterTank = (ITank) this.getWorld().getBlockEntity(pos1.get(0));
        this.steamTank = (ITank) this.getWorld().getBlockEntity(pos1.get(1));
        if (waterTank == steamTank || !isCurrentTank(waterTank) || !isCurrentTank(steamTank)) {
            return;
        }
        waterTank.setUnloaded();
        waterTank.getTank().setAcceptedFluids(Fluids.fluidPredicate(Fluids.WATER));
        updateWaterAccess();
        steamTank.getTank().setAcceptedFluids(Fluids.fluidPredicate(FluidName.fluidsteam.getInstance().get()));
        steamTank.setSteam();
    }

    @Override
    public void usingBeforeGUI() {

    }

}
