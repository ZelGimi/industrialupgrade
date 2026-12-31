package com.denfop.events.client;

import com.denfop.IUCore;
import com.denfop.IUItem;
import com.denfop.blockentity.transport.tiles.BlockEntityMultiCable;
import com.denfop.blockentity.transport.tiles.CableFaceTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = IUCore.MODID, value = Dist.CLIENT)
public final class CableSelectionHighlight {
    private CableSelectionHighlight() {
    }

    @SubscribeEvent
    public static void onBlockHighlight(RenderHighlightEvent.Block event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.screen != null
                || !player.getMainHandItem().is(IUItem.connect_item.getItem())
                || !(minecraft.hitResult instanceof BlockHitResult hit)
                || !(minecraft.level.getBlockEntity(hit.getBlockPos()) instanceof BlockEntityMultiCable cable)) {
            return;
        }

        if (CableFaceTarget.select(cable, player).isPresent()) {
            event.setCanceled(true);
        }
    }
}
