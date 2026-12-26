package com.denfop.client.ability;

import com.denfop.Constants;
import com.denfop.IUCore;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

@EventBusSubscriber(modid = IUCore.MODID, value = Dist.CLIENT)
public final class AbilityClientModEvents {

    private AbilityClientModEvents() {
    }

    @SubscribeEvent
    public static void registerOverlays(final RegisterGuiLayersEvent event) {
        event.registerAboveAll(Identifier.tryBuild(Constants.MOD_ID, "ability_hud"), new AbilityHudOverlay());
    }
}
