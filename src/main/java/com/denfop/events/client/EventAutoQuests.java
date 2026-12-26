package com.denfop.events.client;

import com.denfop.api.guidebook.GuideBookCore;
import com.denfop.toast.GuideToast;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class EventAutoQuests {

    private static UUID playerId;
    private static Map<String, List<String>> progress;

    public static Map<String, List<String>> progress(UUID uuid) {
        return uuid.equals(playerId) ? progress : null;
    }

    public static void accept(UUID uuid, Map<String, List<String>> snapshot) {
        var previous = progress(uuid);
        var next = new HashMap<String, List<String>>();
        snapshot.forEach((tab, quests) -> next.put(tab, List.copyOf(quests)));
        playerId = uuid;
        progress = Map.copyOf(next);
        if (previous == null) return;

        var toasts = Minecraft.getInstance().getToastManager();
        for (var entry : GuideBookCore.instance.getGuideTabListMap().entrySet()) {
            String tab = entry.getKey().unLocalized;
            var before = previous.get(tab);
            var after = progress.get(tab);
            if (before == null || after == null) continue;
            for (var quest : entry.getValue()) {
                if (before.contains(quest.unLocalizedName) && !after.contains(quest.unLocalizedName)) {
                    toasts.addToast(new GuideToast(quest));
                }
            }
        }
    }

    @SubscribeEvent
    public void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        playerId = null;
        progress = null;
    }
}
