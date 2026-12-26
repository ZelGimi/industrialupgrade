package com.denfop.client.vein;

import com.denfop.Constants;
import com.denfop.network.packet.PacketVeinSurveyRequest;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.TickEvent;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class VeinMaskDebugClientEvents {
    private VeinMaskDebugClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END)
            return;
        Minecraft minecraft = Minecraft.getInstance();
        while (VeinMaskDebugKey.OPEN_SCREEN.consumeClick()) {
            if (minecraft.screen instanceof VeinMaskDebugScreen) {
                minecraft.setScreen(null);
            } else if (minecraft.level != null && minecraft.player != null) {
                minecraft.setScreen(new VeinMaskDebugScreen());
                PacketVeinSurveyRequest.requestMaskSeed(minecraft.player);
            }
        }
    }

    public static void acceptWorldSeed(long seed) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof VeinMaskDebugScreen screen) {
            screen.acceptWorldSeed(seed);
        }
    }
}
