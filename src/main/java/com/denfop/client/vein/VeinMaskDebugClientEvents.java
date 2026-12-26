package com.denfop.client.vein;

import com.denfop.Constants;
import com.denfop.network.packet.PacketVeinSurveyRequest;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = Constants.MOD_ID, value = Dist.CLIENT)
public final class VeinMaskDebugClientEvents {
    private VeinMaskDebugClientEvents() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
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
