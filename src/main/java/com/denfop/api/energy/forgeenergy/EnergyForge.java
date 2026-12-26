package com.denfop.api.energy.forgeenergy;

import com.denfop.api.energy.interfaces.EnergyTile;
import com.denfop.api.otherenergies.common.InfoTile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class EnergyForge implements EnergyTile {
    private final BlockEntity blockEntity;
    private final Map<Direction, BlockCapabilityCache<EnergyHandler, @Nullable Direction>> storageCaches =
            new EnumMap<>(Direction.class);
    private final int registeredSides;
    private final BlockPos pos;
    private final boolean isClientSide;
    List<InfoTile<EnergyTile>> validReceivers = new ArrayList<>();
    Map<Direction, EnergyTile> energyConductorMap = new HashMap<>();
    private long id;

    public EnergyForge(BlockEntity blockEntity) {
        this.blockEntity = blockEntity;
        this.pos = blockEntity.getBlockPos();
        this.isClientSide = blockEntity.getLevel() == null || blockEntity.getLevel().isClientSide();
        if (blockEntity.getLevel() instanceof ServerLevel level) {
            for (Direction side : Direction.values()) {
                storageCaches.put(side, BlockCapabilityCache.create(Capabilities.Energy.BLOCK,
                        level, pos, side, () -> !blockEntity.isRemoved(), () -> {}));
            }
        }
        this.registeredSides = currentSides();
    }

    @Nullable
    public EnergyHandler getStorage(Direction side) {
        var cache = storageCaches.get(side);
        return cache == null || blockEntity.isRemoved() ? null : cache.getCapability();
    }

    public Map<Direction, EnergyHandler> getStorages() {
        Map<Direction, EnergyHandler> storages = new EnumMap<>(Direction.class);
        for (Direction side : Direction.values()) {
            storages.put(side, getStorage(side));
        }
        return storages;
    }

    public boolean isFor(BlockEntity candidate) {
        return blockEntity == candidate;
    }

    public int currentSides() {
        int sides = 0;
        for (Direction side : Direction.values()) {
            if (getStorage(side) != null) sides |= 1 << side.ordinal();
        }
        return sides;
    }

    public int registeredSides() {
        return registeredSides;
    }

    protected double previewInsert(Direction side) {
        return ForgeEnergyTransfer.preview(getStorage(side), true);
    }

    protected double previewExtract(Direction side) {
        return ForgeEnergyTransfer.preview(getStorage(side), false);
    }

    protected double totalOffered() {
        double total = 0;
        for (Direction side : Direction.values()) total += previewExtract(side);
        return total;
    }

    @Override
    public List<InfoTile<EnergyTile>> getValidReceivers() {
        return validReceivers;
    }

    @Override
    public BlockPos getPos() {
        return pos;
    }

    @Override
    public long getIdNetwork() {
        return this.id;
    }

    @Override
    public void setId(long id) {
        this.id = id;
    }

    public void RemoveTile(EnergyTile tile, final Direction facing1) {
        if (!isClientSide) {
            this.energyConductorMap.remove(facing1);
            final Iterator<InfoTile<EnergyTile>> iter = validReceivers.iterator();
            while (iter.hasNext()) {
                InfoTile<EnergyTile> tileInfoTile = iter.next();
                if (tileInfoTile.tileEntity == tile) {
                    iter.remove();
                    break;
                }
            }
        }
    }

    public void AddTile(EnergyTile tile, final Direction facing1) {
        if (!isClientSide) {
            if (!this.energyConductorMap.containsKey(facing1)) {
                this.energyConductorMap.put(facing1, tile);
                validReceivers.add(new InfoTile<>(tile, facing1.getOpposite()));
            }
        }
    }

    @Override
    public Map<Direction, EnergyTile> getTiles() {
        return energyConductorMap;
    }

    @Override
    public int getHashCodeSource() {
        return 0;
    }

    @Override
    public void setHashCodeSource(int hashCode) {

    }
}
