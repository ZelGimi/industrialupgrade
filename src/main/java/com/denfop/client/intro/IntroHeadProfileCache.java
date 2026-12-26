package com.denfop.client.intro;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

public class IntroHeadProfileCache {

    private final Map<String, HeadEntry> cache = new ConcurrentHashMap<>();

    private IntroHeadProfileCache() {
    }

    public static IntroHeadProfileCache getInstance() {
        return Holder.INSTANCE;
    }

    public void renderHead(GuiGraphicsExtractor guiGraphics, String nickname, int x, int y, int size) {
        HeadEntry entry = cache.computeIfAbsent(nickname, HeadEntry::new);
        startResolveIfNeeded(entry);

        if (entry.skin == null) {
            return;
        }

        PlayerFaceExtractor.extractRenderState(guiGraphics, entry.skin.get(), x, y, size);
    }

    public boolean hasResolvedHead(String nickname) {
        HeadEntry entry = cache.get(nickname);
        return entry != null && entry.skin != null;
    }

    private void startResolveIfNeeded(HeadEntry entry) {
        if (!entry.started.compareAndSet(false, true)) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        ResolvableProfile profile = ResolvableProfile.createUnresolved(entry.nickname);
        profile.resolveProfile(minecraft.services().profileResolver()).handle((resolved, failure) ->
                failure == null ? resolved : profile.partialProfile()
        ).thenAcceptAsync(resolved ->
                entry.skin = minecraft.getSkinManager().createLookup(resolved, false), minecraft);
    }

    private static class Holder {
        private static final IntroHeadProfileCache INSTANCE = new IntroHeadProfileCache();
    }

    private static final class HeadEntry {
        private final String nickname;
        private final AtomicBoolean started = new AtomicBoolean(false);

        @Nullable
        private volatile Supplier<PlayerSkin> skin;

        private HeadEntry(String nickname) {
            this.nickname = nickname;
        }
    }
}