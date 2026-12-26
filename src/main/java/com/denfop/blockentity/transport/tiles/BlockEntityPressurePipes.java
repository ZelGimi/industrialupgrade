package com.denfop.blockentity.transport.tiles;

import com.denfop.IUItem;
import com.denfop.api.blockentity.MultiBlockEntity;
import com.denfop.api.energy.networking.ConductorInfo;
import com.denfop.api.otherenergies.common.InfoTile;
import com.denfop.api.otherenergies.pressure.*;
import com.denfop.api.otherenergies.pressure.event.*;
import com.denfop.blockentity.transport.types.PressureType;
import com.denfop.blockentity.transport.types.ICableItem;
import com.denfop.blocks.BlockTileEntity;
import com.denfop.blocks.mechanism.BlockHeatColdPipeEntity;
import com.denfop.blocks.mechanism.BlockPressurePipeEntity;
import com.denfop.network.DecoderHandler;
import com.denfop.network.EncoderHandler;
import com.denfop.network.packet.CustomPacketBuffer;
import com.denfop.utils.Localization;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;

import java.io.IOException;
import java.util.*;


public class BlockEntityPressurePipes extends BlockEntityMultiCable implements IPressureConductor {


    private final ConductorInfo conductorHeat;
    public boolean addedToEnergyNet;
    protected PressureType cableType;
    int hashCodeSource;
    Map<Direction, IPressureTile> energyHeatConductorMap = new HashMap<>();
    boolean updateConnect = false;
    List<InfoTile<IPressureTile>> validHeatReceivers = new LinkedList<>();
    private boolean needUpdate;
    private long id;
    private InfoCable typeColdCable;

    public BlockEntityPressurePipes(BlockPos pos, BlockState state) {
        super(PressureType.pressure, BlockPressurePipeEntity.pressure, pos, state);
        this.cableType = PressureType.pressure;
        this.addedToEnergyNet = false;
        this.conductorHeat = new ConductorInfo(pos, this);
    }
    @Override
    public MultiBlockEntity getTeBlock() {
        return BlockPressurePipeEntity.pressure;
    }

    @Override
    public BlockTileEntity getBlock() {
        return IUItem.pressure_pipes.getBlock(getTeBlock().getId());
    }
    @Override
    public ConductorInfo getConductor() {
        return conductorHeat;
    }

    @Override
    public void addInformation(ItemStack stack, List<String> info) {
        info.add(Localization.translate("iu.pressure.pipe.info"));
        info.add(Localization.translate("iu.pressure.pipe.loss"));
        info.add(Localization.translate("iu.pressure.pipe.match"));
    }

    @Override
    public Identifier getTexture() {
        return this.cableType.getRecourse();
    }

    public ICableItem getCableItem() {
        return cableType;
    }

    public long getIdNetwork() {
        return this.id;
    }

    @Override
    public int getHashCodeSource() {
        return hashCodeSource;
    }

    @Override
    public void setHashCodeSource(final int hashCode) {
        hashCodeSource = hashCode;
    }

    public void setId(final long id) {
        this.id = id;
    }

    @Override
    public void AddTile(final IPressureTile tile, final Direction dir) {
        if (!this.getWorld().isClientSide()) {
            if (!this.energyHeatConductorMap.containsKey(dir)) {
                this.energyHeatConductorMap.put(dir, tile);
                validHeatReceivers.add(new InfoTile<>(tile, dir.getOpposite()));
            }
            updateConnect = true;
        }
    }

    @Override
    public InfoCable getCable() {
        return typeColdCable;
    }

    @Override
    public void setCable(final InfoCable cable) {
        typeColdCable = cable;
    }

    @Override
    public void RemoveTile(final IPressureTile tile, final Direction dir) {
        if (!this.getWorld().isClientSide()) {
            this.energyHeatConductorMap.remove(dir);
            final Iterator<InfoTile<IPressureTile>> iter = validHeatReceivers.iterator();
            while (iter.hasNext()) {
                InfoTile<IPressureTile> tileInfoTile = iter.next();
                if (tileInfoTile.tileEntity == tile) {
                    iter.remove();
                    break;
                }
            }
            updateConnect = true;
        }
    }

    @Override
    public Map<Direction, IPressureTile> getTiles() {
        return energyHeatConductorMap;
    }

    @Override
    public List<InfoTile<IPressureTile>> getValidReceivers() {
        return validHeatReceivers;
    }


    @Override
    public BlockPos getBlockPos() {
        return this.pos;
    }

    public void readFromNBT(CompoundTag nbt) {
        super.readFromNBT(nbt);
        this.cableType = PressureType.values[nbt.getByteOr("cableType", (byte) 0) & 255];
    }

    public CompoundTag writeToNBT(CompoundTag nbt) {
        super.writeToNBT(nbt);
        nbt.putByte("cableType", (byte) this.cableType.ordinal());
        return nbt;
    }

    public void onLoaded() {
        super.onLoaded();
        if (!this.getWorld().isClientSide() && !addedToEnergyNet) {
            this.energyHeatConductorMap.clear();
            this.validHeatReceivers.clear();
            NeoForge.EVENT_BUS.post(new PressureTileLoadEvent(this, this.getWorld()));
            this.addedToEnergyNet = true;
            this.updateConnectivity();

        }

    }

    @Override
    public void updateTileServer(final Player var1, final double var2) {
        super.updateTileServer(var1, var2);
        NeoForge.EVENT_BUS.post(new PressureTileUnloadEvent(this, this.getWorld()));
        this.needUpdate = true;
    }

    @Override
    public void updateEntityServer() {
        super.updateEntityServer();
        if (this.needUpdate) {
            this.energyHeatConductorMap.clear();
            this.validHeatReceivers.clear();
            NeoForge.EVENT_BUS.post(new PressureTileLoadEvent(this, this.getWorld()));
            this.needUpdate = false;
            this.updateConnectivity();
        }
        if (updateConnect) {
            updateConnect = false;
            this.updateConnectivity();
        }
    }

    public void onUnloaded() {
        if (!getLevel().isClientSide() && this.addedToEnergyNet) {
            NeoForge.EVENT_BUS.post(new PressureTileUnloadEvent(this, this.getWorld()));
            this.addedToEnergyNet = false;
        }


        super.onUnloaded();
    }


    public void updateConnectivity() {
        byte newConnectivity = 0;
        Direction[] var4 = Direction.values();

        for (Direction dir : var4) {
            newConnectivity = (byte) (newConnectivity << 1);
            IPressureTile tile = getTiles().get(dir);
            if (!getBlackList().contains(dir)) {
                if ((tile instanceof IPressureAcceptor && ((IPressureAcceptor) tile).acceptsPressureFrom(
                        this,
                        dir.getOpposite()
                ) || tile instanceof IPressureEmitter && ((IPressureEmitter) tile).emitsPressureTo(
                        this,
                        dir.getOpposite()
                ))) {
                    newConnectivity = (byte) (newConnectivity + 1);
                }
            }
        }

        setConnectivity(newConnectivity);
        this.cableItem = cableType;
    }


    public boolean wrenchCanRemove(Player player) {
        return false;
    }

    public boolean acceptsPressureFrom(IPressureEmitter emitter, Direction direction) {
        return !getBlackList().contains(direction);
    }

    public boolean emitsPressureTo(IPressureAcceptor receiver, Direction direction) {
        return !getBlackList().contains(direction);
    }




    @Override
    public void update_render() {
        this.updateConnectivity();
    }


    public CustomPacketBuffer writePacket() {
        final CustomPacketBuffer packet = super.writePacket();
        try {
            EncoderHandler.encode(packet, cableType);
            EncoderHandler.encode(packet, connectivity);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return packet;
    }

    public void readPacket(CustomPacketBuffer customPacketBuffer) {
        super.readPacket(customPacketBuffer);
        try {
            cableType = PressureType.values()[(int) DecoderHandler.decode(customPacketBuffer)];
            connectivity = (byte) DecoderHandler.decode(customPacketBuffer);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }


    @Override
    public BlockEntity getTile() {
        return this;
    }


}
