package com.denfop.mixin;

import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.componets.CoolComponent;
import com.denfop.network.NetworkManager;
import com.denfop.render.heat.MachineHeatOverlay;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;

@Mixin(value = BlockEntityBase.class, remap = false)
public abstract class MixinMachineHeatOverlay {
    @Unique
    private boolean iu$heatComponentResolved;
    @Unique
    private CoolComponent iu$heatComponent;
    @Unique
    private float iu$lastSyncedHeat = -1.0F;
    @Unique
    private long iu$lastHeatSync = Long.MIN_VALUE;

    @Inject(method = "tick", at = @At("TAIL"), remap = false)
    private void iu$updateHeatOverlay(CallbackInfo ci) {
        BlockEntityBase tile = (BlockEntityBase)(Object) this;
        Level level = tile.getLevel();
        if (level == null || tile.isRemoved())
            return;

        if (!iu$heatComponentResolved) {
            iu$heatComponent = tile.getComp(CoolComponent.class);
            iu$heatComponentResolved = true;
        }
        CoolComponent component = iu$heatComponent;
        if (component == null)
            return;

        boolean sink = !component.sinkDirections.isEmpty();
        double capacity = component.getCapacity();
        double storage = component.getEnergy();
        float heat = sink && !component.upgrade && capacity > 0.0
                && Double.isFinite(capacity) && Double.isFinite(storage)
                ? (float) Math.max(0.0, Math.min(1.0, storage / capacity)) : 0.0F;

        if (level.isClientSide()) {
            MachineHeatOverlay.tick(tile, heat);
            return;
        }

        if (!sink && iu$lastSyncedHeat <= 0)
            return;
        long now = level.getGameTime();
        if (Math.floorMod(now + tile.getBlockPos().asLong(), 5L) != 0L)
            return;

        boolean reachedZero = heat == 0.0F && iu$lastSyncedHeat > 0.0F;
        boolean changed = Float.compare(heat, iu$lastSyncedHeat) != 0;
        boolean refresh = heat > 0.0F && (iu$lastHeatSync == Long.MIN_VALUE || now - iu$lastHeatSync >= 40);
        if (iu$lastSyncedHeat >= 0 && !reachedZero && !changed && !refresh)
            return;

        for (ServerPlayer player : NetworkManager.getPlayersInRange(level, tile.getBlockPos(), new ArrayList<ServerPlayer>())) {
            component.onContainerUpdate(player);
        }
        iu$lastSyncedHeat = heat;
        iu$lastHeatSync = now;
    }
}
