package com.denfop.events.client;
import com.denfop.api.guidebook.*;
import com.denfop.toast.GuideToast;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.*;

public class EventAutoQuests {
    private Player lastPlayer;
    private Map<String, List<String>> previous;

    @SubscribeEvent
    @OnlyIn(Dist.CLIENT)
    public void onWorldTick(net.minecraftforge.event.TickEvent.PlayerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END)
            return;
        Player player = event.player;
        if (player != Minecraft.getInstance().player)
            return;
        if (player != lastPlayer) {
            lastPlayer = player;
            previous = null;
        }
        var data = QuestProgress.clientData(player.getUUID());
        if (data == null || data == previous)
            return;
        if (previous != null) {
            for (var entry : GuideBookCore.instance.getGuideTabListMap().entrySet()) {
                List<String> before = previous.get(entry.getKey().unLocalized),
                        after = data.get(entry.getKey().unLocalized);
                if (before == null || after == null)
                    continue;
                for (Quest q : entry.getValue())
                    if (before.contains(q.unLocalizedName) && !after.contains(q.unLocalizedName))
                        Minecraft.getInstance().getToasts().addToast(new GuideToast(q));
            }
        }
        previous = data;
    }
}
